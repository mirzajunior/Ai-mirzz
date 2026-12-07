package com.example.data.repository

import android.graphics.Bitmap
import com.example.data.local.KnowledgeEntryEntity
import com.example.domain.model.AnimationMode
import com.example.domain.model.AnimationParameter
import com.example.domain.model.DetectedObjectInfo
import com.example.domain.model.ModelGeometry
import com.example.domain.model.ParameterTarget
import com.example.domain.model.SceneLabelInfo
import com.example.domain.model.WaveDriver
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.UUID

data class AiSceneInsightResult(
    val summary: String,
    val suggested3DGeometry: ModelGeometry,
    val suggestedMode: AnimationMode,
    val isPlaceholder: Boolean = true,
    val notice: String
)

data class AiChoreographyResult(
    val title: String,
    val description: String,
    val geometry: ModelGeometry,
    val mode: AnimationMode,
    val parameters: List<AnimationParameter>,
    val isPlaceholder: Boolean = true,
    val notice: String
)

enum class ChatPersona(val title: String, val badge: String) {
    SONNET_REASONING("Mirza Hub Reasoning", "Thinking"),
    RIG_ARCHITECT("Mirza Hub 3D Rig", "Smooth 3D"),
    VISION_EXPERT("Mirza Hub Vision", "ML Kit")
}

@JsonClass(generateAdapter = true)
data class ChatArtifact(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val typeLabel: String,
    val previewCode: String,
    val geometry: ModelGeometry? = null,
    val mode: AnimationMode? = null,
    val parameters: List<AnimationParameter> = emptyList()
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val thinkingTrace: String? = null,
    val attachedLabels: List<String> = emptyList(),
    val artifact: ChatArtifact? = null,
    val isStreaming: Boolean = false,
    val notice: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class ChatStreamDelta(
    val thinkingTrace: String?,
    val partialText: String,
    val artifact: ChatArtifact?,
    val isComplete: Boolean,
    val notice: String
)

interface AiRepository {
    suspend fun analyzeSceneInsight(
        bitmap: Bitmap?,
        detectedObjects: List<DetectedObjectInfo>,
        sceneLabels: List<SceneLabelInfo>
    ): AiSceneInsightResult

    suspend fun generate3DChoreography(prompt: String): AiChoreographyResult

    fun streamChatReply(
        prompt: String,
        persona: ChatPersona,
        extendedThinking: Boolean,
        attachedLabels: List<String>,
        recentVisionObjects: List<String>,
        knowledgeEntries: List<KnowledgeEntryEntity>
    ): Flow<ChatStreamDelta>
}

/**
 * Placeholder implementation for Mirza Hub AI when Firebase AI Logic is not enabled.
 * Reads local Room database knowledge entries and returns clearly labeled sample responses.
 */
class PlaceholderAiRepository : AiRepository {
    override suspend fun analyzeSceneInsight(
        bitmap: Bitmap?,
        detectedObjects: List<DetectedObjectInfo>,
        sceneLabels: List<SceneLabelInfo>
    ): AiSceneInsightResult {
        delay(400)
        val topObject = detectedObjects.maxByOrNull { it.confidence }?.label
            ?: sceneLabels.firstOrNull()?.text
            ?: "Geometric Subject"
        val labelList = (detectedObjects.map { it.label } + sceneLabels.map { it.text })
            .distinct()
            .take(5)
            .joinToString(", ")
            .ifBlank { "General Environment" }

        val mappedGeometry = when {
            topObject.contains("person", ignoreCase = true) ||
                topObject.contains("robot", ignoreCase = true) -> ModelGeometry.MECH_DRONE
            topObject.contains("plant", ignoreCase = true) ||
                topObject.contains("food", ignoreCase = true) -> ModelGeometry.HELIX_MATRIX
            topObject.contains("electronic", ignoreCase = true) ||
                topObject.contains("computer", ignoreCase = true) -> ModelGeometry.CYBER_CUBE
            else -> ModelGeometry.TORUS_REACTOR
        }

        return AiSceneInsightResult(
            summary = "[Mirza Hub Sample Insight] Fokus terdeteksi: $topObject. Tag konteks: $labelList. " +
                "Rekomendasi rig 3D: ${mappedGeometry.displayName} (mode AI-Reactive Orbit).",
            suggested3DGeometry = mappedGeometry,
            suggestedMode = AnimationMode.AI_REACTIVE_ORBIT,
            isPlaceholder = true,
            notice = "Cloud Gemini AI memerlukan Firebase. Menampilkan respons sampel Mirza Hub — deteksi ML Kit lokal aktif."
        )
    }

    override suspend fun generate3DChoreography(prompt: String): AiChoreographyResult {
        delay(420)
        val lower = prompt.lowercase()
        val (geometry, mode, title) = when {
            "dna" in lower || "helix" in lower || "spiral" in lower ->
                Triple(ModelGeometry.HELIX_MATRIX, AnimationMode.HARMONIC_PHYSICS, "Mirza Hub Bio-Helix Surge")
            "drone" in lower || "robot" in lower || "mech" in lower ->
                Triple(ModelGeometry.MECH_DRONE, AnimationMode.KINEMATIC_KEYFRAME, "Mirza Hub Recon Drone Rig")
            "terrain" in lower || "wave" in lower || "ocean" in lower ->
                Triple(ModelGeometry.WAVE_TERRAIN, AnimationMode.HARMONIC_PHYSICS, "Mirza Hub Harmonic Wave")
            "crystal" in lower || "diamond" in lower || "prism" in lower ->
                Triple(ModelGeometry.CRYSTAL_OCTAHEDRON, AnimationMode.AI_REACTIVE_ORBIT, "Mirza Hub Quantum Crystal")
            else ->
                Triple(ModelGeometry.TORUS_REACTOR, AnimationMode.AI_REACTIVE_ORBIT, "Mirza Hub Smooth Reactor")
        }

        val sampleParams = listOf(
            AnimationParameter(
                name = "Smooth Core Spin",
                target = ParameterTarget.ROTATE_Y,
                driver = WaveDriver.CONSTANT,
                baseValue = 58f,
                minValue = -360f,
                maxValue = 360f,
                frequencyHz = 1f,
                amplitude = 0f
            ),
            AnimationParameter(
                name = "Silky Harmonic Surge",
                target = ParameterTarget.WAVE_AMPLITUDE,
                driver = WaveDriver.SINE,
                baseValue = 0.22f,
                minValue = 0f,
                maxValue = 1.2f,
                frequencyHz = 1.2f,
                amplitude = 0.16f
            ),
            AnimationParameter(
                name = "Fluid Vortex Twist",
                target = ParameterTarget.TWIST_ANGLE,
                driver = WaveDriver.COSINE,
                baseValue = 10f,
                minValue = -180f,
                maxValue = 180f,
                frequencyHz = 0.55f,
                amplitude = 55f
            ),
            AnimationParameter(
                name = "Vision Orbit Float",
                target = ParameterTarget.ORBIT_RADIUS,
                driver = WaveDriver.VISION_REACTIVE,
                baseValue = 1.85f,
                minValue = 0.8f,
                maxValue = 3.5f,
                frequencyHz = 0.9f,
                amplitude = 0.4f
            ),
            AnimationParameter(
                name = "Spectrum Glide",
                target = ParameterTarget.HUE_SHIFT,
                driver = WaveDriver.SAWTOOTH,
                baseValue = 195f,
                minValue = 0f,
                maxValue = 360f,
                frequencyHz = 0.18f,
                amplitude = 120f
            )
        )

        return AiChoreographyResult(
            title = title,
            description = "[Mirza Hub Sample Preset] 5 parameter halus untuk \"$prompt\".",
            geometry = geometry,
            mode = mode,
            parameters = sampleParams,
            isPlaceholder = true,
            notice = "Cloud Gemini AI memerlukan Firebase. Menampilkan koreografi sampel Mirza Hub — parameter tanpa batas berjalan lokal 60fps."
        )
    }

    override fun streamChatReply(
        prompt: String,
        persona: ChatPersona,
        extendedThinking: Boolean,
        attachedLabels: List<String>,
        recentVisionObjects: List<String>,
        knowledgeEntries: List<KnowledgeEntryEntity>
    ): Flow<ChatStreamDelta> = flow {
        val notice = "Cloud Gemini AI memerlukan Firebase. Menampilkan respons sampel Mirza Hub (tersimpan di Database lokal)."
        val lower = prompt.lowercase()
        val visionContext = (attachedLabels + recentVisionObjects).distinct().take(4)
            .joinToString(", ")
            .ifBlank { "belum ada objek aktif" }

        val matchedKnowledge = knowledgeEntries.filter { entry ->
            val words = lower.split(" ").filter { it.length >= 3 }
            words.any { w ->
                entry.title.contains(w, ignoreCase = true) ||
                    entry.content.contains(w, ignoreCase = true)
            }
        }.take(2)

        val thinking = if (extendedThinking) {
            "Mirza Hub Thinking • Query: \"${prompt.take(44)}\" • Persona: ${persona.title} • " +
                "Database Knowledge Matches: ${matchedKnowledge.size} • Vision Context: [$visionContext]"
        } else null

        val shouldEmit3DArtifact = "3d" in lower || "animasi" in lower || "parameter" in lower ||
            "rig" in lower || "helix" in lower || "drone" in lower || "smooth" in lower ||
            persona == ChatPersona.RIG_ARCHITECT

        val artifact: ChatArtifact? = if (shouldEmit3DArtifact) {
            val chosenGeom = when {
                "dna" in lower || "helix" in lower -> ModelGeometry.HELIX_MATRIX
                "drone" in lower || "robot" in lower -> ModelGeometry.MECH_DRONE
                "crystal" in lower || "prism" in lower -> ModelGeometry.CRYSTAL_OCTAHEDRON
                "terrain" in lower || "wave" in lower -> ModelGeometry.WAVE_TERRAIN
                else -> ModelGeometry.TORUS_REACTOR
            }
            val chosenMode = when {
                "keyframe" in lower || "kinematic" in lower -> AnimationMode.KINEMATIC_KEYFRAME
                "wave" in lower || "physics" in lower || "harmonik" in lower -> AnimationMode.HARMONIC_PHYSICS
                else -> AnimationMode.AI_REACTIVE_ORBIT
            }
            val params = listOf(
                AnimationParameter(
                    name = "Mirza Smooth Spin Y",
                    target = ParameterTarget.ROTATE_Y,
                    driver = WaveDriver.CONSTANT,
                    baseValue = 54f,
                    minValue = -360f,
                    maxValue = 360f,
                    frequencyHz = 1.0f,
                    amplitude = 0f
                ),
                AnimationParameter(
                    name = "Fluid Sine Wave",
                    target = ParameterTarget.WAVE_AMPLITUDE,
                    driver = WaveDriver.SINE,
                    baseValue = 0.20f,
                    minValue = 0f,
                    maxValue = 1.2f,
                    frequencyHz = 1.1f,
                    amplitude = 0.14f
                ),
                AnimationParameter(
                    name = "Orbital Swarm Nodes",
                    target = ParameterTarget.PARTICLE_COUNT,
                    driver = WaveDriver.VISION_REACTIVE,
                    baseValue = 8f,
                    minValue = 0f,
                    maxValue = 16f,
                    frequencyHz = 0.8f,
                    amplitude = 4f
                ),
                AnimationParameter(
                    name = "Spectrum Glide",
                    target = ParameterTarget.HUE_SHIFT,
                    driver = WaveDriver.SAWTOOTH,
                    baseValue = 195f,
                    minValue = 0f,
                    maxValue = 360f,
                    frequencyHz = 0.16f,
                    amplitude = 140f
                )
            )
            ChatArtifact(
                title = "Mirza Hub 3D Rig: ${chosenGeom.displayName}",
                typeLabel = "${chosenMode.badge} • ${params.size} Smooth Parameters",
                previewCode = buildString {
                    appendLine("assistant = Mirza Hub AI")
                    appendLine("geometry = ${chosenGeom.name}")
                    appendLine("mode = ${chosenMode.name}")
                    params.forEach {
                        appendLine("+ ${it.name}: ${it.target.name} [${it.driver.name}] base=${it.baseValue}")
                    }
                }.trim(),
                geometry = chosenGeom,
                mode = chosenMode,
                parameters = params
            )
        } else null

        val fullText = buildString {
            appendLine("[Mirza Hub • Sample Response]")
            appendLine()
            if (attachedLabels.isNotEmpty()) {
                appendLine("Analisis gambar ML Kit pada lampiran Anda menemukan: **${attachedLabels.joinToString(", ")}**.")
                appendLine()
            }
            if (matchedKnowledge.isNotEmpty()) {
                appendLine("Saya menemukan catatan relevan di **Database Mirza Hub** Anda:")
                matchedKnowledge.forEach { k ->
                    appendLine("• **${k.title}** (${k.category}): ${k.content}")
                }
                appendLine()
            }
            when {
                "download" in lower || "apk" in lower || "hp" in lower -> {
                    appendLine("Kenapa tombol di dalam pratinjau tidak langsung masuk ke HP fisik Anda?")
                    appendLine("1. **Pratinjau berjalan di Emulator Cloud Browser**, bukan di HP Anda secara langsung — jadi tombol *Simpan APK* di dalam aplikasi menyimpan APK ke penyimpanan *emulator*.")
                    appendLine("2. **Cara download ke HP Anda**: Gunakan menu **Export / Download APK** di bilah pengaturan AI Studio (browser) untuk mengunduh file `.apk` ke HP/PC Anda, lalu instal.")
                    appendLine("3. **Jika aplikasi sudah terinstal di HP Anda**: Tombol **Simpan APK** di menu Export akan langsung menyimpan salinan APK ke folder *Downloads* HP Anda.")
                }
                shouldEmit3DArtifact -> {
                    appendLine("Saya telah menyiapkan rig animasi **Smooth Move** untuk Mirza Hub 3D Studio:")
                    appendLine("• **Smooth Damping Engine**: Transisi orbit sentuhan, perubahan parameter, dan perpindahan 3 mode kini dihaluskan dengan interpolasi eksponensial tiap frame agar bebas patah-patah.")
                    appendLine("• **Database Tersimpan**: Semua percakapan Mirza Hub, pengetahuan kustom, rig 3D, dan log deteksi otomatis tersimpan di Room SQLite.")
                }
                else -> {
                    appendLine("Halo! Saya **Mirza Hub**, asisten AI Anda yang terhubung dengan Room Database lokal, ML Kit Vision ($visionContext), Notifikasi Suara TTS, dan Studio 3D Smooth Move.")
                    appendLine()
                    appendLine("Anda dapat menyimpan catatan baru ke **Database Knowledge** di tab *Database*, mengirim gambar lewat tombol galeri di bawah, atau meminta rig animasi 3D baru!")
                }
            }
        }.trim()

        val words = fullText.split(" ")
        val acc = StringBuilder()
        for (i in words.indices) {
            if (i > 0) acc.append(" ")
            acc.append(words[i])
            if (i % 4 == 0 || i == words.lastIndex) {
                val isLast = i == words.lastIndex
                emit(
                    ChatStreamDelta(
                        thinkingTrace = thinking,
                        partialText = acc.toString(),
                        artifact = if (isLast) artifact else null,
                        isComplete = isLast,
                        notice = notice
                    )
                )
                if (!isLast) delay(30)
            }
        }
    }
}
