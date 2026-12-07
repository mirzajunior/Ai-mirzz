package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AlertLanguage
import com.example.domain.model.AlertSettings
import com.example.domain.model.AlertSoundStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "omnivision_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val SOUND_STYLE = stringPreferencesKey("sound_style")
        val LANGUAGE = stringPreferencesKey("language")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val COOLDOWN_MS = longPreferencesKey("cooldown_ms")
        val MIN_CONFIDENCE = floatPreferencesKey("min_confidence")
        val SPEAK_ALL = booleanPreferencesKey("speak_all")
        val VIBRATE = booleanPreferencesKey("vibrate")
    }

    val alertSettings: Flow<AlertSettings> = context.dataStore.data.map { prefs ->
        AlertSettings(
            alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true,
            soundStyle = prefs[Keys.SOUND_STYLE]?.let {
                runCatching { AlertSoundStyle.valueOf(it) }.getOrNull()
            } ?: AlertSoundStyle.VOICE_AND_CHIME,
            language = prefs[Keys.LANGUAGE]?.let {
                runCatching { AlertLanguage.valueOf(it) }.getOrNull()
            } ?: AlertLanguage.INDONESIAN,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.05f,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.0f,
            cooldownMs = prefs[Keys.COOLDOWN_MS] ?: 3000L,
            minConfidence = prefs[Keys.MIN_CONFIDENCE] ?: 0.45f,
            speakAllObjects = prefs[Keys.SPEAK_ALL] ?: true,
            vibrateOnDetect = prefs[Keys.VIBRATE] ?: true
        )
    }

    suspend fun updateSettings(transform: (AlertSettings) -> AlertSettings) {
        context.dataStore.edit { prefs ->
            val current = AlertSettings(
                alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true,
                soundStyle = prefs[Keys.SOUND_STYLE]?.let {
                    runCatching { AlertSoundStyle.valueOf(it) }.getOrNull()
                } ?: AlertSoundStyle.VOICE_AND_CHIME,
                language = prefs[Keys.LANGUAGE]?.let {
                    runCatching { AlertLanguage.valueOf(it) }.getOrNull()
                } ?: AlertLanguage.INDONESIAN,
                speechRate = prefs[Keys.SPEECH_RATE] ?: 1.05f,
                speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.0f,
                cooldownMs = prefs[Keys.COOLDOWN_MS] ?: 3000L,
                minConfidence = prefs[Keys.MIN_CONFIDENCE] ?: 0.45f,
                speakAllObjects = prefs[Keys.SPEAK_ALL] ?: true,
                vibrateOnDetect = prefs[Keys.VIBRATE] ?: true
            )
            val updated = transform(current)
            prefs[Keys.ALERTS_ENABLED] = updated.alertsEnabled
            prefs[Keys.SOUND_STYLE] = updated.soundStyle.name
            prefs[Keys.LANGUAGE] = updated.language.name
            prefs[Keys.SPEECH_RATE] = updated.speechRate
            prefs[Keys.SPEECH_PITCH] = updated.speechPitch
            prefs[Keys.COOLDOWN_MS] = updated.cooldownMs
            prefs[Keys.MIN_CONFIDENCE] = updated.minConfidence
            prefs[Keys.SPEAK_ALL] = updated.speakAllObjects
            prefs[Keys.VIBRATE] = updated.vibrateOnDetect
        }
    }
}
