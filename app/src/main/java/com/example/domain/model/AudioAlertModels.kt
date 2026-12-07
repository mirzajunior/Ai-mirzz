package com.example.domain.model

enum class AlertSoundStyle(val displayName: String) {
    VOICE_AND_CHIME("Voice + Cyber Chime"),
    VOICE_ONLY("Voice Only (TTS)"),
    RADAR_PING("Sonar Radar Ping"),
    CYBER_CHORD("Synth Harmonic Chord"),
    DUAL_SIREN("Dual-Tone Alert"),
    SILENT_HAPTIC("Silent + Vibrate")
}

enum class AlertLanguage(val code: String, val displayName: String) {
    INDONESIAN("id", "Bahasa Indonesia"),
    ENGLISH("en", "English")
}

data class AlertSettings(
    val alertsEnabled: Boolean = true,
    val soundStyle: AlertSoundStyle = AlertSoundStyle.VOICE_AND_CHIME,
    val language: AlertLanguage = AlertLanguage.INDONESIAN,
    val speechRate: Float = 1.05f,
    val speechPitch: Float = 1.0f,
    val cooldownMs: Long = 3000L,
    val minConfidence: Float = 0.45f,
    val speakAllObjects: Boolean = true,
    val vibrateOnDetect: Boolean = true
)
