package com.railsakshi.app.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.railsakshi.app.domain.model.SupportedLanguage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "railsakshi_prefs")

data class UserPreferences(
    val language: SupportedLanguage = SupportedLanguage.ENGLISH,
    val languageSelected: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val recordingConsentAccepted: Boolean = false,
    val voiceGuidanceEnabled: Boolean = true,
    val autoSyncOnWifiOnly: Boolean = false,
    val retentionDays: Int = 90,
    val activeJourneyId: String? = null,
    val deviceClientId: String = ""
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val LANGUAGE_SELECTED = booleanPreferencesKey("language_selected")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CONSENT_ACCEPTED = booleanPreferencesKey("recording_consent_accepted")
        val VOICE_GUIDANCE = booleanPreferencesKey("voice_guidance_enabled")
        val WIFI_ONLY_SYNC = booleanPreferencesKey("auto_sync_wifi_only")
        val RETENTION_DAYS = intPreferencesKey("retention_days")
        val ACTIVE_JOURNEY_ID = stringPreferencesKey("active_journey_id")
        val DEVICE_CLIENT_ID = stringPreferencesKey("device_client_id")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            language = SupportedLanguage.fromCode(prefs[Keys.LANGUAGE]),
            languageSelected = prefs[Keys.LANGUAGE_SELECTED] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            recordingConsentAccepted = prefs[Keys.CONSENT_ACCEPTED] ?: false,
            voiceGuidanceEnabled = prefs[Keys.VOICE_GUIDANCE] ?: true,
            autoSyncOnWifiOnly = prefs[Keys.WIFI_ONLY_SYNC] ?: false,
            retentionDays = prefs[Keys.RETENTION_DAYS] ?: 90,
            activeJourneyId = prefs[Keys.ACTIVE_JOURNEY_ID],
            deviceClientId = prefs[Keys.DEVICE_CLIENT_ID] ?: ""
        )
    }

    suspend fun ensureDeviceClientId(): String {
        var assignedId = ""
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.DEVICE_CLIENT_ID]
            if (existing.isNullOrBlank()) {
                val created = UUID.randomUUID().toString()
                prefs[Keys.DEVICE_CLIENT_ID] = created
                assignedId = created
            } else {
                assignedId = existing
            }
        }
        return assignedId
    }

    suspend fun setLanguage(language: SupportedLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
            prefs[Keys.LANGUAGE_SELECTED] = true
        }
    }

    suspend fun setOnboardingCompleted(acceptedConsent: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CONSENT_ACCEPTED] = acceptedConsent
            prefs[Keys.ONBOARDING_COMPLETED] = acceptedConsent
        }
    }

    suspend fun setVoiceGuidanceEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.VOICE_GUIDANCE] = enabled
        }
    }

    suspend fun setAutoSyncOnWifiOnly(wifiOnly: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIFI_ONLY_SYNC] = wifiOnly
        }
    }

    suspend fun setRetentionDays(days: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RETENTION_DAYS] = days.coerceIn(7, 365)
        }
    }

    suspend fun setActiveJourneyId(journeyId: String?) {
        context.dataStore.edit { prefs ->
            if (journeyId == null) {
                prefs.remove(Keys.ACTIVE_JOURNEY_ID)
            } else {
                prefs[Keys.ACTIVE_JOURNEY_ID] = journeyId
            }
        }
    }
}
