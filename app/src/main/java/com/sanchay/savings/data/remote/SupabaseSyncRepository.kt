package com.sanchay.savings.data.remote

import com.sanchay.savings.data.db.DepositEntryEntity
import com.sanchay.savings.data.db.PlanWithEntries
import com.sanchay.savings.data.db.SavingsDao
import com.sanchay.savings.data.db.SavingsPlanEntity
import com.sanchay.savings.data.prefs.UserPreferencesRepository
import com.sanchay.savings.domain.FormulaType
import com.sanchay.savings.domain.PlanStatsCalculator
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class SyncSummary(
    val pushedPlans: Int,
    val pulledPlans: Int,
    val syncedMillis: Long
)

sealed interface AuthSignUpResult {
    data class SignedIn(val session: StoredSupabaseSession) : AuthSignUpResult
    data class NeedsConfirmation(val email: String) : AuthSignUpResult
}

/**
 * Coordinates Supabase Email Auth sessions and **instant**, reliable two-way sync
 * between local Room DB and Supabase Postgres with persistent pending-delete and
 * dirty-upload queues so offline edits/deletions never resurrect or get lost.
 */
class SupabaseSyncRepository(
    private val client: SupabaseClient,
    private val dao: SavingsDao,
    private val preferences: UserPreferencesRepository,
    private val isOnline: () -> Boolean = { true }
) {
    private val syncMutex = Mutex()
    val isConfigured: Boolean get() = client.isConfigured

    suspend fun signUp(email: String, password: String): Result<AuthSignUpResult> {
        if (!client.isConfigured) {
            return Result.failure(IllegalStateException("Supabase is not configured."))
        }
        return client.signUp(email, password).map { outcome ->
            when (outcome) {
                is SignUpOutcome.SignedIn -> {
                    val stored = outcome.session.toStored(fallbackEmail = email.trim().lowercase())
                    preferences.saveSupabaseSession(stored)
                    preferences.setOnboardingCompleted(true)
                    AuthSignUpResult.SignedIn(stored)
                }
                is SignUpOutcome.ConfirmationSent -> {
                    AuthSignUpResult.NeedsConfirmation(outcome.email)
                }
            }
        }
    }

    suspend fun signIn(email: String, password: String): Result<StoredSupabaseSession> {
        if (!client.isConfigured) {
            return Result.failure(IllegalStateException("Supabase is not configured."))
        }
        return client.signIn(email, password).map { auth ->
            val stored = auth.toStored(fallbackEmail = email.trim().lowercase())
            preferences.saveSupabaseSession(stored)
            preferences.setOnboardingCompleted(true)
            stored
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        if (!client.isConfigured) {
            return Result.failure(IllegalStateException("Supabase is not configured."))
        }
        return client.sendPasswordReset(email)
    }

    suspend fun resendConfirmation(email: String): Result<Unit> {
        if (!client.isConfigured) {
            return Result.failure(IllegalStateException("Supabase is not configured."))
        }
        return client.resendConfirmationEmail(email)
    }

    sealed interface ConfirmDeepLinkOutcome {
        data class SignedIn(val session: StoredSupabaseSession) : ConfirmDeepLinkOutcome
        data class VerifiedNeedsSignIn(val message: String) : ConfirmDeepLinkOutcome
    }

    suspend fun handleConfirmationDeepLink(uriString: String): Result<ConfirmDeepLinkOutcome> {
        if (!client.isConfigured) {
            return Result.failure(IllegalStateException("Supabase is not configured."))
        }
        val uri = android.net.Uri.parse(uriString)
        val fragmentMap = uri.fragment.orEmpty()
            .split('&')
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else part.substring(0, idx) to runCatching {
                    java.net.URLDecoder.decode(part.substring(idx + 1), "UTF-8")
                }.getOrDefault(part.substring(idx + 1))
            }.toMap()

        val errorDesc = uri.getQueryParameter("error_description")
            ?: fragmentMap["error_description"]
            ?: uri.getQueryParameter("error")
            ?: fragmentMap["error"]
        if (!errorDesc.isNullOrBlank()) {
            return Result.failure(IllegalStateException(errorDesc.replace('+', ' ')))
        }

        val accessToken = fragmentMap["access_token"] ?: uri.getQueryParameter("access_token").orEmpty()
        val refreshToken = fragmentMap["refresh_token"] ?: uri.getQueryParameter("refresh_token").orEmpty()
        val expiresIn = (fragmentMap["expires_in"] ?: uri.getQueryParameter("expires_in"))?.toLongOrNull() ?: 3600L

        if (accessToken.isNotBlank()) {
            val user = client.fetchUser(accessToken).getOrElse { return Result.failure(it) }
            val stored = StoredSupabaseSession(
                accessToken = accessToken,
                refreshToken = refreshToken,
                expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + expiresIn,
                userId = user.id,
                userEmail = user.email.orEmpty()
            )
            preferences.saveSupabaseSession(stored)
            preferences.setOnboardingCompleted(true)
            return Result.success(ConfirmDeepLinkOutcome.SignedIn(stored))
        }

        return Result.success(
            ConfirmDeepLinkOutcome.VerifiedNeedsSignIn("Your email is verified! Sign in once to start auto-sync.")
        )
    }

    suspend fun signOut(): Result<Unit> {
        val current = preferences.getPreferencesOnce().supabaseSession
        if (current.accessToken.isNotBlank() && isOnline()) {
            client.signOut(current.accessToken)
        }
        preferences.clearPendingSyncQueues()
        preferences.clearSupabaseSession()
        return Result.success(Unit)
    }

    private suspend fun requireFreshSession(): Result<StoredSupabaseSession> {
        if (!client.isConfigured) {
            return Result.failure(IllegalStateException("Supabase is not configured."))
        }
        val current = preferences.getPreferencesOnce().supabaseSession
        if (!current.isSignedIn) {
            return Result.failure(IllegalStateException("Sign in to sync with Supabase."))
        }
        if (!current.isExpiringSoon) return Result.success(current)

        return client.refreshSession(current.refreshToken).mapCatching { refreshed ->
            val next = refreshed.toStored(
                fallbackEmail = current.userEmail,
                fallbackUserId = current.userId,
                lastSyncMillis = current.lastSyncMillis
            )
            preferences.saveSupabaseSession(next)
            next
        }
    }

    /**
     * Flushes any queued offline deletes & dirty plan uploads the moment internet returns.
     */
    suspend fun flushPendingChanges(): Result<Unit> = syncMutex.withLock {
        val prefs = preferences.getPreferencesOnce()
        if (!prefs.supabaseSession.isSignedIn || !isOnline()) return@withLock Result.success(Unit)
        if (prefs.pendingDeletedRemoteIds.isEmpty() && prefs.pendingUploadRemoteIds.isEmpty()) {
            return@withLock Result.success(Unit)
        }
        val session = requireFreshSession().getOrElse { return@withLock Result.failure(it) }
        return@withLock runCatching {
            flushPendingQueuesLocked(session)
            preferences.setSupabaseLastSync(System.currentTimeMillis())
        }
    }

    private suspend fun flushPendingQueuesLocked(session: StoredSupabaseSession) {
        val prefs = preferences.getPreferencesOnce()

        // 1. Always push pending deletes FIRST so deleted plans never reappear!
        for (remoteId in prefs.pendingDeletedRemoteIds) {
            client.deletePlan(session.accessToken, remoteId).getOrThrow()
            preferences.removePendingDeletedRemoteId(remoteId)
        }

        // 2. Push any dirty local plans created/edited/reset while offline
        val afterDeletesPrefs = preferences.getPreferencesOnce()
        for (remoteId in afterDeletesPrefs.pendingUploadRemoteIds) {
            val localPlan = dao.getPlanByRemoteId(remoteId)
            if (localPlan == null) {
                preferences.removePendingUploadRemoteId(remoteId)
                continue
            }
            val full = dao.getPlanWithEntriesOnce(localPlan.id) ?: continue
            client.upsertPlans(session.accessToken, listOf(full.plan.toRemoteDto(session.userId))).getOrThrow()
            val entryDtos = full.entries.map { it.toRemoteDto(full.plan.remoteId, session.userId) }
            client.upsertEntries(session.accessToken, entryDtos).getOrThrow()
            preferences.removePendingUploadRemoteId(remoteId)
        }
    }

    /**
     * Called on re-login: fetches remote Supabase plans first, clears all local sample data,
     * and restores the user's cloud plans atomically.
     */
    suspend fun replaceLocalWithSupabaseOnLogin(): Result<SyncSummary> = syncMutex.withLock {
        val session = requireFreshSession().getOrElse { return@withLock Result.failure(it) }
        return@withLock runCatching {
            preferences.clearPendingSyncQueues()
            val remotePlans = client.fetchPlans(session.accessToken).getOrThrow()
            val now = System.currentTimeMillis()
            preferences.markSeeded()

            if (remotePlans.isNotEmpty()) {
                val remoteItems = remotePlans.map { rp ->
                    val entries = client.fetchEntriesForPlan(session.accessToken, rp.id).getOrThrow()
                    val entity = SavingsPlanEntity(
                        remoteId = rp.id,
                        name = rp.name,
                        formulaType = rp.formulaType,
                        parameter = rp.parameter,
                        startDateEpochDay = rp.startDateEpochDay,
                        totalPeriods = rp.totalPeriods,
                        targetAmount = rp.targetAmount,
                        createdAtMillis = rp.createdAtMillis,
                        isArchived = rp.isArchived
                    )
                    entity to { localPlanId: Long ->
                        entries.map { re ->
                            DepositEntryEntity(
                                planId = localPlanId,
                                periodNumber = re.periodNumber,
                                amount = re.amount,
                                scheduledEpochDay = re.scheduledEpochDay,
                                isPaid = re.isPaid,
                                paidAtMillis = re.paidAtMillis,
                                note = re.note
                            )
                        }
                    }
                }

                val firstPlanId = dao.replaceAllPlansWith(remoteItems)
                preferences.clearCelebratedMilestones()

                val pulledPlans = dao.getAllPlansWithEntriesOnce()
                for (pwe in pulledPlans) {
                    val stats = PlanStatsCalculator.compute(
                        formulaType = FormulaType.fromName(pwe.plan.formulaType),
                        entries = pwe.entries.map { it.toSnapshot() },
                        targetAmount = pwe.plan.targetAmount
                    )
                    val highest = PlanStatsCalculator.milestoneThresholds
                        .filter { it <= stats.percentComplete }
                        .maxOrNull() ?: 0
                    if (highest > 0) {
                        preferences.setCelebratedMilestone(pwe.plan.id, highest)
                    }
                }

                if (firstPlanId != null) {
                    preferences.setActivePlanId(firstPlanId)
                } else {
                    preferences.clearActivePlanId()
                }
                preferences.setSupabaseLastSync(now)
                SyncSummary(pushedPlans = 0, pulledPlans = remotePlans.size, syncedMillis = now)
            } else {
                val localPlans = dao.getAllPlansWithEntriesOnce()
                val realPlans = localPlans.filter { pwe ->
                    pwe.entries.any { it.isPaid || it.note.isNotBlank() } || !isDefaultSamplePlan(pwe.plan)
                }
                if (realPlans.isEmpty()) {
                    dao.deleteAllPlans()
                    preferences.clearActivePlanId()
                    preferences.clearCelebratedMilestones()
                    preferences.setSupabaseLastSync(now)
                    SyncSummary(pushedPlans = 0, pulledPlans = 0, syncedMillis = now)
                } else {
                    val remotePlanDtos = realPlans.map { it.plan.toRemoteDto(session.userId) }
                    client.upsertPlans(session.accessToken, remotePlanDtos).getOrThrow()
                    val allEntries = realPlans.flatMap { pwe ->
                        pwe.entries.map { it.toRemoteDto(pwe.plan.remoteId, session.userId) }
                    }
                    client.upsertEntries(session.accessToken, allEntries).getOrThrow()
                    localPlans.filter { it !in realPlans }.forEach { sample ->
                        dao.deletePlanById(sample.plan.id)
                    }
                    preferences.setSupabaseLastSync(now)
                    SyncSummary(pushedPlans = realPlans.size, pulledPlans = 0, syncedMillis = now)
                }
            }
        }
    }

    private fun isDefaultSamplePlan(plan: SavingsPlanEntity): Boolean {
        val isSample365 = plan.formulaType == FormulaType.MULTIPLIER.name &&
            plan.parameter == 2L &&
            plan.name.endsWith("2x Challenge")
        val isSample52 = plan.formulaType == FormulaType.WEEKLY_52.name &&
            plan.parameter == 100L &&
            plan.name == "52-Week Flex Goal"
        return isSample365 || isSample52
    }

    /**
     * Full two-way sync:
     * 1. Flushes any pending deletes and dirty local plans first.
     * 2. Pushes local state and pulls remote updates/deletes cleanly.
     */
    suspend fun syncAll(): Result<SyncSummary> = syncMutex.withLock {
        val session = requireFreshSession().getOrElse { return@withLock Result.failure(it) }
        return@withLock runCatching {
            flushPendingQueuesLocked(session)

            val localPlans = dao.getAllPlansWithEntriesOnce()
            val remotePlanDtos = localPlans.map { pwe -> pwe.plan.toRemoteDto(session.userId) }
            if (remotePlanDtos.isNotEmpty()) {
                client.upsertPlans(session.accessToken, remotePlanDtos).getOrThrow()
                val allLocalEntryDtos = localPlans.flatMap { pwe ->
                    pwe.entries.map { it.toRemoteDto(pwe.plan.remoteId, session.userId) }
                }
                client.upsertEntries(session.accessToken, allLocalEntryDtos).getOrThrow()
            }

            val remotePlans = client.fetchPlans(session.accessToken).getOrThrow()
            val localByRemoteId = localPlans.associateBy { it.plan.remoteId }
            var pulledCount = 0

            for (rp in remotePlans) {
                val remoteEntries = client.fetchEntriesForPlan(session.accessToken, rp.id).getOrThrow()
                val existingLocal = localByRemoteId[rp.id]

                if (existingLocal == null) {
                    val entity = SavingsPlanEntity(
                        remoteId = rp.id,
                        name = rp.name,
                        formulaType = rp.formulaType,
                        parameter = rp.parameter,
                        startDateEpochDay = rp.startDateEpochDay,
                        totalPeriods = rp.totalPeriods,
                        targetAmount = rp.targetAmount,
                        createdAtMillis = rp.createdAtMillis,
                        isArchived = rp.isArchived
                    )
                    dao.createPlanWithEntries(entity) { localPlanId ->
                        remoteEntries.map { re ->
                            DepositEntryEntity(
                                planId = localPlanId,
                                periodNumber = re.periodNumber,
                                amount = re.amount,
                                scheduledEpochDay = re.scheduledEpochDay,
                                isPaid = re.isPaid,
                                paidAtMillis = re.paidAtMillis,
                                note = re.note
                            )
                        }
                    }
                    pulledCount++
                } else {
                    val localEntryMap = existingLocal.entries.associateBy { it.periodNumber }
                    val merged = mutableListOf<DepositEntryEntity>()
                    for (re in remoteEntries) {
                        val le = localEntryMap[re.periodNumber]
                        if (le == null) {
                            merged.add(
                                DepositEntryEntity(
                                    planId = existingLocal.plan.id,
                                    periodNumber = re.periodNumber,
                                    amount = re.amount,
                                    scheduledEpochDay = re.scheduledEpochDay,
                                    isPaid = re.isPaid,
                                    paidAtMillis = re.paidAtMillis,
                                    note = re.note
                                )
                            )
                        } else {
                            val remoteTime = re.paidAtMillis ?: 0L
                            val localTime = le.paidAtMillis ?: 0L
                            val takeRemotePaid = remoteTime > localTime || (re.isPaid && !le.isPaid && localTime == 0L)
                            val mergedNote = if (le.note.isNotBlank()) le.note else re.note
                            if (takeRemotePaid || mergedNote != le.note) {
                                merged.add(
                                    le.copy(
                                        isPaid = if (takeRemotePaid) re.isPaid else le.isPaid,
                                        paidAtMillis = if (takeRemotePaid) re.paidAtMillis else le.paidAtMillis,
                                        note = mergedNote
                                    )
                                )
                            }
                        }
                    }
                    if (merged.isNotEmpty()) {
                        dao.restoreEntries(merged)
                    }
                }
            }

            val now = System.currentTimeMillis()
            preferences.setSupabaseLastSync(now)
            SyncSummary(
                pushedPlans = remotePlanDtos.size,
                pulledPlans = pulledCount,
                syncedMillis = now
            )
        }
    }

    /**
     * Immediately pushes a created/duplicated/reset/restored plan to Supabase if online;
     * otherwise queues its `remoteId` so it pushes automatically the instant internet returns.
     */
    suspend fun pushPlanInstant(planWithEntries: PlanWithEntries) {
        val prefs = preferences.getPreferencesOnce()
        if (!prefs.supabaseSession.isSignedIn) return

        val remoteId = planWithEntries.plan.remoteId
        if (!isOnline()) {
            preferences.addPendingUploadRemoteId(remoteId)
            return
        }

        val session = requireFreshSession().getOrNull()
        if (session == null) {
            preferences.addPendingUploadRemoteId(remoteId)
            return
        }

        runCatching {
            client.upsertPlans(session.accessToken, listOf(planWithEntries.plan.toRemoteDto(session.userId))).getOrThrow()
            val entryDtos = planWithEntries.entries.map {
                it.toRemoteDto(remoteId, session.userId)
            }
            client.upsertEntries(session.accessToken, entryDtos).getOrThrow()
            preferences.removePendingUploadRemoteId(remoteId)
            preferences.setSupabaseLastSync(System.currentTimeMillis())
        }.onFailure {
            preferences.addPendingUploadRemoteId(remoteId)
        }
    }

    /**
     * Immediately pushes a single paid/unpaid/note edit to Supabase if online;
     * otherwise queues the parent plan so the exact local state pushes on reconnect.
     */
    suspend fun pushEntryInstant(plan: SavingsPlanEntity, entry: DepositEntryEntity) {
        val prefs = preferences.getPreferencesOnce()
        if (!prefs.supabaseSession.isSignedIn) return

        val remoteId = plan.remoteId
        if (!isOnline()) {
            preferences.addPendingUploadRemoteId(remoteId)
            return
        }

        val session = requireFreshSession().getOrNull()
        if (session == null) {
            preferences.addPendingUploadRemoteId(remoteId)
            return
        }

        runCatching {
            client.upsertPlans(session.accessToken, listOf(plan.toRemoteDto(session.userId))).getOrThrow()
            client.upsertEntries(session.accessToken, listOf(entry.toRemoteDto(remoteId, session.userId))).getOrThrow()
            preferences.setSupabaseLastSync(System.currentTimeMillis())
        }.onFailure {
            preferences.addPendingUploadRemoteId(remoteId)
        }
    }

    /**
     * Immediately deletes a plan from Supabase if online;
     * ALWAYS records it in `pendingDeletedRemoteIds` first so it can never resurrect
     * if connectivity drops mid-request!
     */
    suspend fun deletePlanInstant(remoteId: String) {
        val prefs = preferences.getPreferencesOnce()
        if (!prefs.supabaseSession.isSignedIn) return

        preferences.addPendingDeletedRemoteId(remoteId)
        if (!isOnline()) return

        val session = requireFreshSession().getOrNull() ?: return
        runCatching {
            client.deletePlan(session.accessToken, remoteId).getOrThrow()
            preferences.removePendingDeletedRemoteId(remoteId)
            preferences.setSupabaseLastSync(System.currentTimeMillis())
        }
    }

    private fun SupabaseAuthSession.toStored(
        fallbackEmail: String = "",
        fallbackUserId: String = "",
        lastSyncMillis: Long = 0L
    ): StoredSupabaseSession = StoredSupabaseSession(
        accessToken = accessToken,
        refreshToken = refreshToken,
        expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + expiresIn,
        userId = user?.id ?: fallbackUserId,
        userEmail = user?.email ?: fallbackEmail,
        lastSyncMillis = lastSyncMillis
    )

    private fun SavingsPlanEntity.toRemoteDto(userId: String) = RemotePlanDto(
        id = remoteId,
        userId = userId,
        name = name,
        formulaType = formulaType,
        parameter = parameter,
        startDateEpochDay = startDateEpochDay,
        totalPeriods = totalPeriods,
        targetAmount = targetAmount,
        createdAtMillis = createdAtMillis,
        isArchived = isArchived
    )

    private fun DepositEntryEntity.toRemoteDto(planRemoteId: String, userId: String) = RemoteEntryDto(
        planId = planRemoteId,
        userId = userId,
        periodNumber = periodNumber,
        amount = amount,
        scheduledEpochDay = scheduledEpochDay,
        isPaid = isPaid,
        paidAtMillis = paidAtMillis,
        note = note
    )
}
