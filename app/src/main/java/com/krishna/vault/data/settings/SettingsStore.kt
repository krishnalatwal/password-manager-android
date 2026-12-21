package com.krishna.vault.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.krishna.vault.core.settings.AutoLockTimeout
import com.krishna.vault.core.settings.VaultSettings
import com.krishna.vault.core.settings.VaultSettingsCodec
import com.krishna.vault.core.theme.AppTheme
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

// One DataStore per process: the delegate must live at top level so
// every SettingsStore instance shares the same underlying file.
private val Context.settingsDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "vault_settings")

/**
 * Persists [VaultSettings] (theme + auto-lock timeout) in DataStore
 * Preferences. These are plain UI/security preferences, not secrets,
 * so they do not belong in the SQLCipher vault or in
 * EncryptedSharedPreferences — nothing sensitive is stored here.
 */
class SettingsStore(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<VaultSettings> = dataStore.data
        .catch { error ->
            // A corrupted store must not crash the app or leave the
            // vault without a lock timeout: fall back to defaults.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            VaultSettings(
                theme = VaultSettingsCodec.parseTheme(prefs[THEME_KEY]),
                autoLockTimeout =
                    VaultSettingsCodec.parseAutoLockTimeout(prefs[AUTO_LOCK_MINUTES_KEY]),
                onboardingSeen = prefs[ONBOARDING_SEEN_KEY] ?: false,
            )
        }

    suspend fun setTheme(theme: AppTheme) {
        dataStore.edit { prefs -> prefs[THEME_KEY] = theme.name }
    }

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        dataStore.edit { prefs -> prefs[AUTO_LOCK_MINUTES_KEY] = timeout.minutes }
    }

    suspend fun setOnboardingSeen() {
        dataStore.edit { prefs -> prefs[ONBOARDING_SEEN_KEY] = true }
    }

    private companion object {
        val THEME_KEY = stringPreferencesKey("theme")
        val AUTO_LOCK_MINUTES_KEY = intPreferencesKey("auto_lock_minutes")
        val ONBOARDING_SEEN_KEY = booleanPreferencesKey("onboarding_seen")
    }
}
