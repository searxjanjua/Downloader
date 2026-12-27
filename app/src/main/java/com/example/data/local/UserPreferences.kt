package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "clippulse_prefs")

data class UserPrefsData(
    val lastSafTreeUri: String? = null,
    val lastSafFolderName: String? = null,
    val autoDetectClipboard: Boolean = true,
    val neonGlowEnabled: Boolean = true,
    val defaultQuality: String = "1080p",
    val lastPresetId: String = "downloads"
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val LAST_SAF_URI = stringPreferencesKey("last_saf_uri")
        val LAST_SAF_NAME = stringPreferencesKey("last_saf_name")
        val LAST_PRESET_ID = stringPreferencesKey("last_preset_id")
        val AUTO_CLIPBOARD = booleanPreferencesKey("auto_clipboard")
        val NEON_GLOW = booleanPreferencesKey("neon_glow")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
    }

    val prefsFlow: Flow<UserPrefsData> = context.dataStore.data.map { prefs ->
        UserPrefsData(
            lastSafTreeUri = prefs[Keys.LAST_SAF_URI],
            lastSafFolderName = prefs[Keys.LAST_SAF_NAME],
            autoDetectClipboard = prefs[Keys.AUTO_CLIPBOARD] ?: true,
            neonGlowEnabled = prefs[Keys.NEON_GLOW] ?: true,
            defaultQuality = prefs[Keys.DEFAULT_QUALITY] ?: "1080p",
            lastPresetId = prefs[Keys.LAST_PRESET_ID] ?: "downloads"
        )
    }

    suspend fun saveSafFolder(uri: String, displayName: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SAF_URI] = uri
            prefs[Keys.LAST_SAF_NAME] = displayName
        }
    }

    suspend fun saveLastPreset(presetId: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_PRESET_ID] = presetId
        }
    }

    suspend fun setAutoDetectClipboard(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_CLIPBOARD] = enabled
        }
    }

    suspend fun setNeonGlowEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NEON_GLOW] = enabled
        }
    }

    suspend fun setDefaultQuality(quality: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_QUALITY] = quality
        }
    }
}
