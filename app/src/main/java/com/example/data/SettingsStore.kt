package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.GraphicsQuality
import com.example.model.LocalSettings
import com.example.model.MapId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "pryatki_settings")

class SettingsStore(private val context: Context) {
    private val keySensitivity = floatPreferencesKey("camera_sensitivity")
    private val keyQuality = stringPreferencesKey("graphics_quality")
    private val keySfx = booleanPreferencesKey("sfx_enabled")
    private val keyMusic = booleanPreferencesKey("music_enabled")
    private val keyMap = stringPreferencesKey("selected_map")
    private val keyBots = booleanPreferencesKey("fill_with_bots")
    private val keyGadget = stringPreferencesKey("equipped_gadget_id")

    val settingsFlow: Flow<LocalSettings> = context.applicationContext.settingsDataStore.data.map { prefs ->
        LocalSettings(
            cameraSensitivity = (prefs[keySensitivity] ?: 1.0f).coerceIn(0.4f, 2.2f),
            graphicsQuality = GraphicsQuality.fromId(prefs[keyQuality] ?: GraphicsQuality.MEDIUM.name),
            sfxEnabled = prefs[keySfx] ?: true,
            musicEnabled = prefs[keyMusic] ?: true,
            selectedMap = MapId.fromId(prefs[keyMap] ?: MapId.SCHOOL.name),
            fillWithBots = prefs[keyBots] ?: true,
            equippedGadgetId = prefs[keyGadget] ?: ""
        )
    }

    suspend fun setCameraSensitivity(value: Float) {
        context.applicationContext.settingsDataStore.edit { it[keySensitivity] = value.coerceIn(0.4f, 2.2f) }
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.applicationContext.settingsDataStore.edit { it[keyQuality] = quality.name }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.applicationContext.settingsDataStore.edit { it[keySfx] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.applicationContext.settingsDataStore.edit { it[keyMusic] = enabled }
    }

    suspend fun setSelectedMap(mapId: MapId) {
        context.applicationContext.settingsDataStore.edit { it[keyMap] = mapId.name }
    }

    suspend fun setFillWithBots(fill: Boolean) {
        context.applicationContext.settingsDataStore.edit { it[keyBots] = fill }
    }

    suspend fun setEquippedGadgetId(gadgetId: String) {
        context.applicationContext.settingsDataStore.edit { it[keyGadget] = gadgetId }
    }
}
