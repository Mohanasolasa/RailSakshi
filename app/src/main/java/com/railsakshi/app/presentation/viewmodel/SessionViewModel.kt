package com.railsakshi.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.railsakshi.app.core.network.NetworkMonitor
import com.railsakshi.app.core.network.NetworkStatus
import com.railsakshi.app.core.network.SyncScheduler
import com.railsakshi.app.core.storage.EvidenceStorageManager
import com.railsakshi.app.core.util.LocaleHelper
import com.railsakshi.app.data.local.preferences.UserPreferences
import com.railsakshi.app.data.local.preferences.UserPreferencesRepository
import com.railsakshi.app.domain.model.SupportedLanguage
import com.railsakshi.app.domain.repository.IncidentRepository
import com.railsakshi.app.domain.repository.JourneyRepository
import com.railsakshi.app.domain.repository.PriceCatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class StartupDestination {
    data object Loading : StartupDestination()
    data object LanguageSelection : StartupDestination()
    data object OnboardingConsent : StartupDestination()
    data object JourneyRegistration : StartupDestination()
    data class Dashboard(val journeyId: String) : StartupDestination()
}

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val journeyRepository: JourneyRepository,
    private val incidentRepository: IncidentRepository,
    private val priceCatalogRepository: PriceCatalogRepository,
    private val storageManager: EvidenceStorageManager,
    private val syncScheduler: SyncScheduler,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val networkStatus: StateFlow<NetworkStatus> = networkMonitor.statusFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.currentStatus())

    private val _startupDestination = MutableStateFlow<StartupDestination>(StartupDestination.Loading)
    val startupDestination: StateFlow<StartupDestination> = _startupDestination.asStateFlow()

    private val _maintenanceMessage = MutableStateFlow<String?>(null)
    val maintenanceMessage: StateFlow<String?> = _maintenanceMessage.asStateFlow()

    init {
        initializeSession()
    }

    private fun initializeSession() {
        viewModelScope.launch {
            priceCatalogRepository.ensureSeeded()
            preferencesRepository.ensureDeviceClientId()
            val prefs = preferencesRepository.preferences.first()
            if (prefs.languageSelected) {
                LocaleHelper.applyLanguage(prefs.language)
            }
            incidentRepository.cleanupExpiredDrafts(prefs.retentionDays)

            _startupDestination.value = when {
                !prefs.languageSelected -> StartupDestination.LanguageSelection
                !prefs.onboardingCompleted -> StartupDestination.OnboardingConsent
                else -> {
                    val activeJourney = prefs.activeJourneyId?.let { journeyRepository.getJourney(it) }
                        ?: journeyRepository.getMostRecentActiveJourney()
                    if (activeJourney != null) {
                        StartupDestination.Dashboard(activeJourney.id)
                    } else {
                        StartupDestination.JourneyRegistration
                    }
                }
            }
        }
    }

    fun selectLanguage(language: SupportedLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
            LocaleHelper.applyLanguage(language)
        }
    }

    fun acceptConsentAndCompleteOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun setVoiceGuidance(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setVoiceGuidanceEnabled(enabled)
        }
    }

    fun setWifiOnlySync(wifiOnly: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoSyncOnWifiOnly(wifiOnly)
        }
    }

    fun setRetentionDays(days: Int) {
        viewModelScope.launch {
            preferencesRepository.setRetentionDays(days)
        }
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            syncScheduler.enqueueSync(prefs.autoSyncOnWifiOnly)
            _maintenanceMessage.value = "Background sync scheduled."
        }
    }

    fun cleanupOldDraftsNow() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val removed = incidentRepository.cleanupExpiredDrafts(prefs.retentionDays)
            _maintenanceMessage.value = "Removed $removed expired draft(s) older than ${prefs.retentionDays} days."
        }
    }

    fun availableStorageMb(): Long = storageManager.availableStorageMb()

    fun clearMessage() {
        _maintenanceMessage.value = null
    }
}
