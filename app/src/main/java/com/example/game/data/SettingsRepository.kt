package com.example.game.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.AvailableCars
import com.example.game.model.CarPaintSwatches
import com.example.game.model.PlayerPreferences
import com.example.game.model.ShaderPreset
import com.example.game.model.ShaderSettings
import com.example.game.model.SteeringMode
import com.example.game.model.TrackTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "neon_apex_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val CAR_ID = stringPreferencesKey("car_id")
        val PAINT_ID = stringPreferencesKey("paint_id")
        val UNDERGLOW_ID = stringPreferencesKey("underglow_id")
        val TRACK_ID = intPreferencesKey("track_id")
        val STEERING_MODE = stringPreferencesKey("steering_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SHADER_PRESET = intPreferencesKey("shader_preset")
        val SHADER_BLOOM = floatPreferencesKey("shader_bloom")
        val SHADER_WETNESS = floatPreferencesKey("shader_wetness")
        val SHADER_CHROMATIC = floatPreferencesKey("shader_chromatic")
        val SHADER_RAIN = floatPreferencesKey("shader_rain")
        val SHADER_SCANLINES = floatPreferencesKey("shader_scanlines")
    }

    val preferencesFlow: Flow<PlayerPreferences> = context.dataStore.data.map { prefs ->
        val presetId = prefs[Keys.SHADER_PRESET] ?: ShaderPreset.CYBER_NEON.id
        val preset = ShaderPreset.entries.find { it.id == presetId } ?: ShaderPreset.CYBER_NEON
        val trackId = prefs[Keys.TRACK_ID] ?: TrackTheme.NEON_METROPOLIS.id
        val track = TrackTheme.entries.find { it.id == trackId } ?: TrackTheme.NEON_METROPOLIS
        val steerName = prefs[Keys.STEERING_MODE] ?: SteeringMode.TOUCH_ZONES.name
        val steerMode = SteeringMode.entries.find { it.name == steerName } ?: SteeringMode.TOUCH_ZONES

        PlayerPreferences(
            selectedCarId = prefs[Keys.CAR_ID] ?: AvailableCars.first().id,
            selectedPaintId = prefs[Keys.PAINT_ID] ?: CarPaintSwatches.first().id,
            selectedUnderglowId = prefs[Keys.UNDERGLOW_ID] ?: CarPaintSwatches.first().id,
            selectedTrack = track,
            steeringMode = steerMode,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            shaderSettings = ShaderSettings(
                preset = preset,
                bloomIntensity = prefs[Keys.SHADER_BLOOM] ?: preset.bloom,
                wetness = prefs[Keys.SHADER_WETNESS] ?: preset.wetness,
                chromaticAberration = prefs[Keys.SHADER_CHROMATIC] ?: preset.chromatic,
                rainIntensity = prefs[Keys.SHADER_RAIN] ?: preset.rain,
                scanlines = prefs[Keys.SHADER_SCANLINES] ?: preset.scanlines
            )
        )
    }

    suspend fun setSelectedCar(carId: String) {
        context.dataStore.edit { it[Keys.CAR_ID] = carId }
    }

    suspend fun setPaintId(paintId: String) {
        context.dataStore.edit { it[Keys.PAINT_ID] = paintId }
    }

    suspend fun setUnderglowId(underglowId: String) {
        context.dataStore.edit { it[Keys.UNDERGLOW_ID] = underglowId }
    }

    suspend fun setTrack(track: TrackTheme) {
        context.dataStore.edit { it[Keys.TRACK_ID] = track.id }
    }

    suspend fun setSteeringMode(mode: SteeringMode) {
        context.dataStore.edit { it[Keys.STEERING_MODE] = mode.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun applyShaderPreset(preset: ShaderPreset) {
        context.dataStore.edit {
            it[Keys.SHADER_PRESET] = preset.id
            it[Keys.SHADER_BLOOM] = preset.bloom
            it[Keys.SHADER_WETNESS] = preset.wetness
            it[Keys.SHADER_CHROMATIC] = preset.chromatic
            it[Keys.SHADER_RAIN] = preset.rain
            it[Keys.SHADER_SCANLINES] = preset.scanlines
        }
    }

    suspend fun updateShaderValues(
        bloom: Float? = null,
        wetness: Float? = null,
        chromatic: Float? = null,
        rain: Float? = null,
        scanlines: Float? = null
    ) {
        context.dataStore.edit { prefs ->
            bloom?.let { prefs[Keys.SHADER_BLOOM] = it }
            wetness?.let { prefs[Keys.SHADER_WETNESS] = it }
            chromatic?.let { prefs[Keys.SHADER_CHROMATIC] = it }
            rain?.let { prefs[Keys.SHADER_RAIN] = it }
            scanlines?.let { prefs[Keys.SHADER_SCANLINES] = it }
        }
    }
}
