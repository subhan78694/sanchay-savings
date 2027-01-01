package com.sanchay.savings.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sanchay.savings.data.remote.StoredSupabaseSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.sanchayDataStore: DataStore<Preferences> by preferencesDataStore(name = "sanchay_prefs")

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class GridViewMode {
    GRID, LIST;

    companion object {
        fun fromName(raw: String?): GridViewMode =
            entries.firstOrNull { it.name == raw } ?: GRID
    }
}

data class UserPreferences(
    val activePlanId: Long? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColors: Boolean = false,
    val soundEnabled: Boolean = false,
    val gridViewMode: GridViewMode = GridViewMode.GRID,
    val gridColumns365: Int = 5,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val celebratedMilestones: Map<Long, Int> = emptyMap(),
    val seededInitialPlans: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val pendingDeletedRemoteIds: Set<String> = emptySet(),
    val pendingUploadRemoteIds: Set<String> = emptySet(),
    val supabaseSession: StoredSupabaseSession = StoredSupabaseSession()
)

class UserPreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val ACTIVE_PLAN_ID = longPreferencesKey("active_plan_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLORS = booleanPreferencesKey("use_dynamic_colors")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val GRID_VIEW_MODE = stringPreferencesKey("grid_view_mode")
        val GRID_COLUMNS_365 = intPreferencesKey("grid_columns_365")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val CELEBRATED_MILESTONES = stringPreferencesKey("celebrated_milestones")
        val SEEDED_INITIAL_PLANS = booleanPreferencesKey("seeded_initial_plans")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PENDING_DELETED_REMOTE_IDS = stringSetPreferencesKey("pending_deleted_remote_ids")
        val PENDING_UPLOAD_REMOTE_IDS = stringSetPreferencesKey("pending_upload_remote_ids")
        val SB_ACCESS_TOKEN = stringPreferencesKey("sb_access_token")
        val SB_REFRESH_TOKEN = stringPreferencesKey("sb_refresh_token")
        val SB_EXPIRES_AT = longPreferencesKey("sb_expires_at")
        val SB_USER_ID = stringPreferencesKey("sb_user_id")
        val SB_USER_EMAIL = stringPreferencesKey("sb_user_email")
        val SB_LAST_SYNC_MS = longPreferencesKey("sb_last_sync_ms")
    }

    val preferencesFlow: Flow<UserPreferences> = context.sanchayDataStore.data.map { prefs ->
        val milestonesMap: Map<Long, Int> = prefs[Keys.CELEBRATED_MILESTONES]
            ?.let { raw ->
                runCatching {
                    json.decodeFromString<Map<String, Int>>(raw)
                        .mapNotNull { (k, v) -> k.toLongOrNull()?.let { it to v } }
                        .toMap()
                }.getOrDefault(emptyMap())
            } ?: emptyMap()

        UserPreferences(
            activePlanId = prefs[Keys.ACTIVE_PLAN_ID],
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            useDynamicColors = prefs[Keys.USE_DYNAMIC_COLORS] ?: false,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: false,
            gridViewMode = GridViewMode.fromName(prefs[Keys.GRID_VIEW_MODE]),
            gridColumns365 = (prefs[Keys.GRID_COLUMNS_365] ?: 5).let { if (it == 7) 7 else 5 },
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 20).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            celebratedMilestones = milestonesMap,
            seededInitialPlans = prefs[Keys.SEEDED_INITIAL_PLANS] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            pendingDeletedRemoteIds = prefs[Keys.PENDING_DELETED_REMOTE_IDS] ?: emptySet(),
            pendingUploadRemoteIds = prefs[Keys.PENDING_UPLOAD_REMOTE_IDS] ?: emptySet(),
            supabaseSession = StoredSupabaseSession(
                accessToken = prefs[Keys.SB_ACCESS_TOKEN] ?: "",
                refreshToken = prefs[Keys.SB_REFRESH_TOKEN] ?: "",
                expiresAtEpochSec = prefs[Keys.SB_EXPIRES_AT] ?: 0L,
                userId = prefs[Keys.SB_USER_ID] ?: "",
                userEmail = prefs[Keys.SB_USER_EMAIL] ?: "",
                lastSyncMillis = prefs[Keys.SB_LAST_SYNC_MS] ?: 0L
            )
        )
    }

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun setActivePlanId(planId: Long) {
        context.sanchayDataStore.edit { it[Keys.ACTIVE_PLAN_ID] = planId }
    }

    suspend fun clearActivePlanId() {
        context.sanchayDataStore.edit { it.remove(Keys.ACTIVE_PLAN_ID) }
    }

    suspend fun clearCelebratedMilestones() {
        context.sanchayDataStore.edit { it.remove(Keys.CELEBRATED_MILESTONES) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sanchayDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseDynamicColors(enabled: Boolean) {
        context.sanchayDataStore.edit { it[Keys.USE_DYNAMIC_COLORS] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.sanchayDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setGridViewMode(mode: GridViewMode) {
        context.sanchayDataStore.edit { it[Keys.GRID_VIEW_MODE] = mode.name }
    }

    suspend fun setGridColumns365(columns: Int) {
        context.sanchayDataStore.edit { it[Keys.GRID_COLUMNS_365] = if (columns == 7) 7 else 5 }
    }

    suspend fun setReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        context.sanchayDataStore.edit {
            it[Keys.REMINDER_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setCelebratedMilestone(planId: Long, percent: Int) {
        context.sanchayDataStore.edit { prefs ->
            val current = prefs[Keys.CELEBRATED_MILESTONES]
                ?.let { raw -> runCatching { json.decodeFromString<Map<String, Int>>(raw) }.getOrDefault(emptyMap()) }
                ?.toMutableMap() ?: mutableMapOf()
            if (percent <= 0) {
                current.remove(planId.toString())
            } else {
                current[planId.toString()] = percent
            }
            prefs[Keys.CELEBRATED_MILESTONES] = json.encodeToString(current)
        }
    }

    suspend fun markSeeded() {
        context.sanchayDataStore.edit { it[Keys.SEEDED_INITIAL_PLANS] = true }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.sanchayDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun addPendingDeletedRemoteId(remoteId: String) {
        context.sanchayDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_DELETED_REMOTE_IDS] ?: emptySet()
            prefs[Keys.PENDING_DELETED_REMOTE_IDS] = current + remoteId
            val uploads = prefs[Keys.PENDING_UPLOAD_REMOTE_IDS] ?: emptySet()
            if (remoteId in uploads) {
                prefs[Keys.PENDING_UPLOAD_REMOTE_IDS] = uploads - remoteId
            }
        }
    }

    suspend fun removePendingDeletedRemoteId(remoteId: String) {
        context.sanchayDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_DELETED_REMOTE_IDS] ?: emptySet()
            prefs[Keys.PENDING_DELETED_REMOTE_IDS] = current - remoteId
        }
    }

    suspend fun addPendingUploadRemoteId(remoteId: String) {
        context.sanchayDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_UPLOAD_REMOTE_IDS] ?: emptySet()
            prefs[Keys.PENDING_UPLOAD_REMOTE_IDS] = current + remoteId
        }
    }

    suspend fun removePendingUploadRemoteId(remoteId: String) {
        context.sanchayDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_UPLOAD_REMOTE_IDS] ?: emptySet()
            prefs[Keys.PENDING_UPLOAD_REMOTE_IDS] = current - remoteId
        }
    }

    suspend fun clearPendingSyncQueues() {
        context.sanchayDataStore.edit {
            it.remove(Keys.PENDING_DELETED_REMOTE_IDS)
            it.remove(Keys.PENDING_UPLOAD_REMOTE_IDS)
        }
    }

    suspend fun saveSupabaseSession(session: StoredSupabaseSession) {
        context.sanchayDataStore.edit {
            it[Keys.SB_ACCESS_TOKEN] = session.accessToken
            it[Keys.SB_REFRESH_TOKEN] = session.refreshToken
            it[Keys.SB_EXPIRES_AT] = session.expiresAtEpochSec
            it[Keys.SB_USER_ID] = session.userId
            it[Keys.SB_USER_EMAIL] = session.userEmail
            if (session.lastSyncMillis > 0L) {
                it[Keys.SB_LAST_SYNC_MS] = session.lastSyncMillis
            }
        }
    }

    suspend fun setSupabaseLastSync(millis: Long) {
        context.sanchayDataStore.edit { it[Keys.SB_LAST_SYNC_MS] = millis }
    }

    suspend fun clearSupabaseSession() {
        context.sanchayDataStore.edit {
            it.remove(Keys.SB_ACCESS_TOKEN)
            it.remove(Keys.SB_REFRESH_TOKEN)
            it.remove(Keys.SB_EXPIRES_AT)
            it.remove(Keys.SB_USER_ID)
            it.remove(Keys.SB_USER_EMAIL)
            it.remove(Keys.SB_LAST_SYNC_MS)
        }
    }
}
