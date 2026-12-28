package com.peewee.block.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.peeweeDataStore: DataStore<Preferences> by preferencesDataStore(name = "peewee_settings")

data class AppSettingsData(
    val onboardingCompleted: Boolean = false,
    val securityArmed: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val autoUpdateEnabled: Boolean = true,
    val accessibilityConsentGiven: Boolean = false,
    val safeSearchReminderEnabled: Boolean = true,
    val lastBackupAt: Long = 0L
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SECURITY_ARMED = booleanPreferencesKey("security_armed")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val AUTO_UPDATE_ENABLED = booleanPreferencesKey("auto_update_enabled")
        val ACCESSIBILITY_CONSENT = booleanPreferencesKey("accessibility_consent")
        val SAFE_SEARCH_REMINDER = booleanPreferencesKey("safe_search_reminder")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
    }

    val settingsFlow: Flow<AppSettingsData> = context.peeweeDataStore.data.map { prefs ->
        AppSettingsData(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            securityArmed = prefs[Keys.SECURITY_ARMED] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            autoUpdateEnabled = prefs[Keys.AUTO_UPDATE_ENABLED] ?: true,
            accessibilityConsentGiven = prefs[Keys.ACCESSIBILITY_CONSENT] ?: false,
            safeSearchReminderEnabled = prefs[Keys.SAFE_SEARCH_REMINDER] ?: true,
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT] ?: 0L
        )
    }

    suspend fun setOnboardingCompleted(value: Boolean) {
        context.peeweeDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = value }
    }

    suspend fun setSecurityArmed(value: Boolean) {
        context.peeweeDataStore.edit { it[Keys.SECURITY_ARMED] = value }
    }

    suspend fun setNotificationsEnabled(value: Boolean) {
        context.peeweeDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = value }
    }

    suspend fun setAutoUpdateEnabled(value: Boolean) {
        context.peeweeDataStore.edit { it[Keys.AUTO_UPDATE_ENABLED] = value }
    }

    suspend fun setAccessibilityConsent(value: Boolean) {
        context.peeweeDataStore.edit { it[Keys.ACCESSIBILITY_CONSENT] = value }
    }

    suspend fun setSafeSearchReminder(value: Boolean) {
        context.peeweeDataStore.edit { it[Keys.SAFE_SEARCH_REMINDER] = value }
    }

    suspend fun setLastBackupAt(timestamp: Long) {
        context.peeweeDataStore.edit { it[Keys.LAST_BACKUP_AT] = timestamp }
    }
}
