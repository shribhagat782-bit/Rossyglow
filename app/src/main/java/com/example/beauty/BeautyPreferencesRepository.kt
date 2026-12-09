package com.example.beauty

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.beautyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rosy_beauty_settings",
)

class BeautyPreferencesRepository(private val context: Context) {

    private object Keys {
        val PRESET_ID = stringPreferencesKey("preset_id")
        val SMOOTH = floatPreferencesKey("smooth")
        val FAIRNESS = floatPreferencesKey("fairness")
        val ROSY_PINK = floatPreferencesKey("rosy_pink")
        val SOFT_GLOW = floatPreferencesKey("soft_glow")
    }

    val beautySettingsFlow: Flow<BeautySettings> = context.beautyDataStore.data.map { prefs ->
        val default = BeautyPresets.SAKURA_PINK
        BeautySettings(
            presetId = prefs[Keys.PRESET_ID] ?: default.id,
            smooth = prefs[Keys.SMOOTH] ?: default.smooth,
            fairness = prefs[Keys.FAIRNESS] ?: default.fairness,
            rosyPink = prefs[Keys.ROSY_PINK] ?: default.rosyPink,
            softGlow = prefs[Keys.SOFT_GLOW] ?: default.softGlow,
        ).clamped()
    }

    suspend fun saveSettings(settings: BeautySettings) {
        val clamped = settings.clamped()
        context.beautyDataStore.edit { prefs ->
            prefs[Keys.PRESET_ID] = clamped.presetId
            prefs[Keys.SMOOTH] = clamped.smooth
            prefs[Keys.FAIRNESS] = clamped.fairness
            prefs[Keys.ROSY_PINK] = clamped.rosyPink
            prefs[Keys.SOFT_GLOW] = clamped.softGlow
        }
    }
}
