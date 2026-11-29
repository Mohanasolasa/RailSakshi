package com.railsakshi.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.railsakshi.app.core.network.NetworkMonitor
import com.railsakshi.app.core.network.SyncScheduler
import com.railsakshi.app.data.local.preferences.UserPreferencesRepository
import com.railsakshi.app.domain.repository.PriceCatalogRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class RailSakshiApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var priceCatalogRepository: PriceCatalogRepository

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var networkMonitor: NetworkMonitor

    @Inject
    lateinit var syncScheduler: SyncScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            priceCatalogRepository.ensureSeeded()
            preferencesRepository.ensureDeviceClientId()
            networkMonitor.statusFlow.collectLatest { status ->
                if (status.isOnline) {
                    val prefs = preferencesRepository.preferences.first()
                    if (!prefs.autoSyncOnWifiOnly || status.isUnmetered) {
                        syncScheduler.enqueueSync(prefs.autoSyncOnWifiOnly)
                    }
                }
            }
        }
    }
}
