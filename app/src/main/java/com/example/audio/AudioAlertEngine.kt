package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.data.local.AlertRuleEntity
import com.example.domain.model.AlertLanguage
import com.example.domain.model.AlertSettings
import com.example.domain.model.AlertSoundStyle
import com.example.domain.model.DetectedObjectInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class AudioAlertEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val lastAlertByLabel = mutableMapOf<String, Long>()
    private var lastGlobalAlertMs = 0L

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (!ttsReady) {
                Log.w("AudioAlertEngine", "TTS init failed with status=$status")
            }
        }
    }

    fun processDetections(
        detections: List<DetectedObjectInfo>,
        settings: AlertSettings,
        customRules: List<AlertRuleEntity>,
        onAlertTriggered: (label: String, phrase: String, confidence: Float) -> Unit
    ) {
        if (!settings.alertsEnabled || detections.isEmpty()) return

        val now = System.currentTimeMillis()
        if (now - lastGlobalAlertMs < 900L) return

        // Prioritize custom matching rules first
        val activeRules = customRules.filter { it.enabled }
        for (det in detections.sortedByDescending { it.confidence }) {
            val matchedRule = activeRules.firstOrNull { rule ->
                det.label.contains(rule.targetKeyword, ignoreCase = true) &&
                    det.confidence >= rule.minConfidence
            }

            val shouldTrigger = matchedRule != null ||
                (settings.speakAllObjects && det.confidence >= settings.minConfidence)

            if (!shouldTrigger) continue

            val labelKey = det.label.lowercase()
            val lastForLabel = lastAlertByLabel[labelKey] ?: 0L
            if (now - lastForLabel < settings.cooldownMs) continue

            lastAlertByLabel[labelKey] = now
            lastGlobalAlertMs = now

            val effectiveStyle = matchedRule?.soundStyleName?.let {
                runCatching { AlertSoundStyle.valueOf(it) }.getOrNull()
            } ?: settings.soundStyle

            val phrase = if (matchedRule != null && matchedRule.customSpeechPhrase.isNotBlank()) {
                matchedRule.customSpeechPhrase
            } else {
                buildDefaultPhrase(det.label, det.confidence, settings.language)
            }

            triggerAlert(
                phrase = phrase,
                style = effectiveStyle,
                settings = settings
            )
            onAlertTriggered(det.label, phrase, det.confidence)
            break
        }
    }

    fun triggerTestAlert(settings: AlertSettings) {
        val phrase = when (settings.language) {
            AlertLanguage.INDONESIAN -> "Sistem deteksi objek aktif. Suara notifikasi siap."
            AlertLanguage.ENGLISH -> "Object detection system active. Voice alert ready."
        }
        triggerAlert(phrase, settings.soundStyle, settings)
    }

    fun speakPhrase(phrase: String, settings: AlertSettings) {
        triggerAlert(phrase, settings.soundStyle, settings)
    }

    private fun buildDefaultPhrase(
        label: String,
        confidence: Float,
        language: AlertLanguage
    ): String {
        val pct = (confidence * 100).toInt()
        return when (language) {
            AlertLanguage.INDONESIAN -> "Objek ditemukan: $label, akurasi $pct persen"
            AlertLanguage.ENGLISH -> "Object detected: $label, $pct percent confidence"
        }
    }

    private fun triggerAlert(
        phrase: String,
        style: AlertSoundStyle,
        settings: AlertSettings
    ) {
        if (settings.vibrateOnDetect) {
            vibratePulse()
        }

        when (style) {
            AlertSoundStyle.VOICE_AND_CHIME -> {
                playTonePattern(TonePreset.CHIME)
                speakText(phrase, settings)
            }
            AlertSoundStyle.VOICE_ONLY -> {
                speakText(phrase, settings)
            }
            AlertSoundStyle.RADAR_PING -> {
                playTonePattern(TonePreset.RADAR)
            }
            AlertSoundStyle.CYBER_CHORD -> {
                playTonePattern(TonePreset.CHORD)
            }
            AlertSoundStyle.DUAL_SIREN -> {
                playTonePattern(TonePreset.SIREN)
                speakText(phrase, settings)
            }
            AlertSoundStyle.SILENT_HAPTIC -> {
                // Haptic handled above
            }
        }
    }

    private fun speakText(phrase: String, settings: AlertSettings) {
        val engine = tts ?: return
        if (!ttsReady) return
        val locale = when (settings.language) {
            AlertLanguage.INDONESIAN -> Locale("id", "ID")
            AlertLanguage.ENGLISH -> Locale.US
        }
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
            langResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            engine.language = Locale.US
        }
        engine.setSpeechRate(settings.speechRate.coerceIn(0.5f, 2.0f))
        engine.setPitch(settings.speechPitch.coerceIn(0.5f, 2.0f))
        engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "omni_alert_${System.nanoTime()}")
    }

    private enum class TonePreset { CHIME, RADAR, CHORD, SIREN }

    private fun playTonePattern(preset: TonePreset) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val samples: ShortArray = when (preset) {
                    TonePreset.CHIME -> synthesizeMultiTone(
                        sampleRate = sampleRate,
                        notes = listOf(880.0 to 0.09, 1318.5 to 0.14)
                    )
                    TonePreset.RADAR -> synthesizeRadarPing(sampleRate, 1480.0, 0.24)
                    TonePreset.CHORD -> synthesizeChord(
                        sampleRate = sampleRate,
                        freqs = listOf(523.25, 659.25, 783.99, 1046.5),
                        durationSec = 0.26
                    )
                    TonePreset.SIREN -> synthesizeMultiTone(
                        sampleRate = sampleRate,
                        notes = listOf(960.0 to 0.10, 1440.0 to 0.10, 960.0 to 0.10)
                    )
                }

                val bufferBytes = samples.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val sleepMs = (samples.size * 1000L / sampleRate) + 40L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            }.onFailure {
                Log.w("AudioAlertEngine", "Audio tone playback failed", it)
            }
        }
    }

    private fun synthesizeRadarPing(sampleRate: Int, freq: Double, durationSec: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-12.0 * t)
            val v = sin(2.0 * PI * freq * t) * env * 0.65
            (v * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthesizeMultiTone(
        sampleRate: Int,
        notes: List<Pair<Double, Double>>
    ): ShortArray {
        val list = ArrayList<Short>()
        for ((freq, dur) in notes) {
            val count = (sampleRate * dur).toInt()
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val fadeIn = (i / (sampleRate * 0.008)).coerceAtMost(1.0)
                val fadeOut = ((count - i) / (sampleRate * 0.02)).coerceAtMost(1.0)
                val v = sin(2.0 * PI * freq * t) * fadeIn * fadeOut * 0.55
                list.add((v * Short.MAX_VALUE).toInt().toShort())
            }
        }
        return list.toShortArray()
    }

    private fun synthesizeChord(
        sampleRate: Int,
        freqs: List<Double>,
        durationSec: Double
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-5.5 * t) * (i / (sampleRate * 0.01)).coerceAtMost(1.0)
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t)
            }
            val v = (sum / freqs.size) * env * 0.6
            (v * Short.MAX_VALUE).toInt().toShort()
        }
    }

    @Suppress("DEPRECATION")
    private fun vibratePulse() {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(75L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(75L)
                }
            }
        }
    }

    fun shutdown() {
        scope.cancel()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
