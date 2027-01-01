package com.sanchay.savings

import android.app.Application
import com.sanchay.savings.data.db.SavingsDatabase
import com.sanchay.savings.data.prefs.UserPreferencesRepository
import com.sanchay.savings.data.remote.SupabaseClient
import com.sanchay.savings.data.remote.SupabaseSyncRepository
import com.sanchay.savings.data.repository.SavingsRepository
import com.sanchay.savings.reminder.NotificationHelper
import com.sanchay.savings.sync.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SanchayApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: SavingsDatabase
        private set
    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var networkMonitor: NetworkMonitor
        private set
    lateinit var supabaseSyncRepository: SupabaseSyncRepository
        private set
    lateinit var repository: SavingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = SavingsDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        networkMonitor = NetworkMonitor(this) {
            // Immediately flush any queued offline deletes & edits the moment internet returns!
            applicationScope.launch {
                supabaseSyncRepository.flushPendingChanges()
            }
        }
        val supabaseClient = SupabaseClient(
            baseUrl = BuildConfig.SUPABASE_URL,
            publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        )
        supabaseSyncRepository = SupabaseSyncRepository(
            client = supabaseClient,
            dao = database.savingsDao(),
            preferences = preferencesRepository,
            isOnline = { networkMonitor.isOnline() }
        )
        repository = SavingsRepository(
            context = this,
            dao = database.savingsDao(),
            preferences = preferencesRepository,
            supabaseSync = supabaseSyncRepository,
            syncScope = applicationScope
        )
        networkMonitor.register()
        NotificationHelper.ensureChannel(this)
    }
}
