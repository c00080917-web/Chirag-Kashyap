package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.santosPrefs by preferencesDataStore(name = "santos_settings")

data class GameSettings(
    val soundEnabled: Boolean = true,
    val autoAimEnabled: Boolean = true,
    val highDetailGraphics: Boolean = true
)

class SettingsRepository(private val context: Context) {
    private val soundKey = booleanPreferencesKey("sound_enabled")
    private val autoAimKey = booleanPreferencesKey("auto_aim_enabled")
    private val highDetailKey = booleanPreferencesKey("high_detail_graphics")

    val settings: Flow<GameSettings> = context.applicationContext.santosPrefs.data.map { prefs ->
        GameSettings(
            soundEnabled = prefs[soundKey] ?: true,
            autoAimEnabled = prefs[autoAimKey] ?: true,
            highDetailGraphics = prefs[highDetailKey] ?: true
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.applicationContext.santosPrefs.edit { it[soundKey] = enabled }
    }

    suspend fun setAutoAimEnabled(enabled: Boolean) {
        context.applicationContext.santosPrefs.edit { it[autoAimKey] = enabled }
    }

    suspend fun setHighDetailGraphics(enabled: Boolean) {
        context.applicationContext.santosPrefs.edit { it[highDetailKey] = enabled }
    }
}
