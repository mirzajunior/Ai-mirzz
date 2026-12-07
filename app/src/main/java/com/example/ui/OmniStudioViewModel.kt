package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioAlertEngine
import com.example.data.local.AlertRuleEntity
import com.example.data.local.AppDatabase
import com.example.data.local.DetectionLogEntity
import com.example.data.local.KnowledgeEntryEntity
import com.example.data.local.PresetEntity
import com.example.data.repository.AiChoreographyResult
import com.example.data.repository.AiRepository
import com.example.data.repository.AiSceneInsightResult
import com.example.data.repository.ChatArtifact
import com.example.data.repository.ChatMessage
import com.example.data.repository.ChatPersona
import com.example.data.repository.PlaceholderAiRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.StudioRepository
import com.example.domain.model.AlertSettings
import com.example.domain.model.AlertSoundStyle
import com.example.domain.model.AnimationMode
import com.example.domain.model.AnimationParameter
import com.example.domain.model.DetectedObjectInfo
import com.example.domain.model.ModelGeometry
import com.example.domain.model.ParameterTarget
import com.example.domain.model.SceneLabelInfo
import com.example.domain.model.Studio3DState
import com.example.domain.model.WaveDriver
import com.example.vision.VisionAnalyzerHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class VisionUiState(
    val isLiveScanning: Boolean = true,
    val useFrontCamera: Boolean = false,
    val torchEnabled: Boolean = false,
    val zoomRatio: Float = 1.0f,
    val confidenceFilter: Float = 0.40f,
    val detectAnyObject: Boolean = true,
    val watchlist: List<String> = listOf("Person", "Laptop", "Chair", "Cup", "Phone"),
    val detectedObjects: List<DetectedObjectInfo> = emptyList(),
    val sceneLabels: List<SceneLabelInfo> = emptyList(),
    val pickedBitmap: Bitmap? = null,
    val isAnalyzingStatic: Boolean = false,
    val lastAlertBanner: String? = null,
    val aiInsight: AiSceneInsightResult? = null,
    val isGeneratingInsight: Boolean = false,
    val errorMessage: String? = null
)

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val selectedPersona: ChatPersona = ChatPersona.SONNET_REASONING,
    val extendedThinking: Boolean = true,
    val isStreaming: Boolean = false,
    val attachedPhotoLabels: List<String> = emptyList(),
    val isAnalyzingAttachment: Boolean = false
)

class OmniStudioViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val studioRepo = StudioRepository(
        db.detectionLogDao(),
        db.presetDao(),
        db.alertRuleDao(),
        db.chatDao(),
        db.knowledgeDao()
    )
    private val prefsRepo = PreferencesRepository(application)
    private val aiRepository: AiRepository = PlaceholderAiRepository()
    private val audioEngine = AudioAlertEngine(application)
    val visionHelper = VisionAnalyzerHelper()

    private val _visionState = MutableStateFlow(VisionUiState())
    val visionState: StateFlow<VisionUiState> = _visionState.asStateFlow()

    private val _studioState = MutableStateFlow(Studio3DState())
    val studioState: StateFlow<Studio3DState> = _studioState.asStateFlow()

    private val _streamingMessage = MutableStateFlow<ChatMessage?>(null)
    private val _chatConfig = MutableStateFlow(ChatUiState())

    val chatState: StateFlow<ChatUiState> = combine(
        studioRepo.chatHistory,
        _streamingMessage,
        _chatConfig
    ) { dbMessages, streamingMsg, cfg ->
        val merged = if (streamingMsg != null && dbMessages.none { it.id == streamingMsg.id }) {
            dbMessages + streamingMsg
        } else if (streamingMsg != null) {
            dbMessages.map { if (it.id == streamingMsg.id) streamingMsg else it }
        } else {
            dbMessages
        }
        cfg.copy(
            messages = merged,
            isStreaming = streamingMsg?.isStreaming == true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ChatUiState()
    )

    private var chatStreamJob: Job? = null

    private val _aiChoreography = MutableStateFlow<AiChoreographyResult?>(null)
    val aiChoreography: StateFlow<AiChoreographyResult?> = _aiChoreography.asStateFlow()

    private val _isGeneratingChoreo = MutableStateFlow(false)
    val isGeneratingChoreo: StateFlow<Boolean> = _isGeneratingChoreo.asStateFlow()

    val alertSettings: StateFlow<AlertSettings> = prefsRepo.alertSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AlertSettings()
    )

    val alertRules: StateFlow<List<AlertRuleEntity>> = studioRepo.allAlertRules.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val presets: StateFlow<List<PresetEntity>> = studioRepo.allPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val detectionLogs: StateFlow<List<DetectionLogEntity>> = studioRepo.allLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val knowledgeEntries: StateFlow<List<KnowledgeEntryEntity>> = studioRepo.allKnowledge.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private var lastLoggedTimeMs = 0L

    fun onLiveCameraDetections(
        rawObjects: List<DetectedObjectInfo>,
        rawLabels: List<SceneLabelInfo>
    ) {
        val current = _visionState.value
        if (!current.isLiveScanning || current.pickedBitmap != null) return

        val enriched = rawObjects.mapIndexed { idx, obj ->
            if (obj.label == "Unclassified Object" && rawLabels.isNotEmpty()) {
                val lbl = rawLabels[idx % rawLabels.size]
                obj.copy(label = lbl.text, confidence = maxOf(obj.confidence, lbl.confidence))
            } else {
                obj
            }
        }

        val filtered = enriched.filter { obj ->
            val confOk = obj.confidence >= current.confidenceFilter
            val watchOk = current.detectAnyObject || current.watchlist.any { kw ->
                obj.label.contains(kw, ignoreCase = true)
            }
            confOk && watchOk
        }

        _visionState.update {
            it.copy(
                detectedObjects = filtered,
                sceneLabels = rawLabels,
                errorMessage = null
            )
        }

        val topObj = filtered.maxByOrNull { it.confidence }
        _studioState.update {
            it.copy(
                lastDetectedLabel = topObj?.label,
                lastDetectedCount = filtered.size,
                lastConfidence = topObj?.confidence ?: 0f
            )
        }

        val settings = alertSettings.value
        val rules = alertRules.value
        var alertedLabel: String? = null
        audioEngine.processDetections(
            detections = filtered,
            settings = settings,
            customRules = rules
        ) { label, phrase, conf ->
            alertedLabel = label
            _visionState.update { it.copy(lastAlertBanner = phrase) }
            viewModelScope.launch {
                studioRepo.logDetection(label, conf, "LIVE_CAMERA", triggeredAlert = true)
            }
        }

        val now = System.currentTimeMillis()
        if (alertedLabel == null && topObj != null && now - lastLoggedTimeMs > 4000L) {
            lastLoggedTimeMs = now
            viewModelScope.launch {
                studioRepo.logDetection(
                    label = topObj.label,
                    confidence = topObj.confidence,
                    source = "LIVE_CAMERA",
                    triggeredAlert = false
                )
            }
        }
    }

    fun analyzePickedImage(uri: Uri) {
        viewModelScope.launch {
            _visionState.update {
                it.copy(isAnalyzingStatic = true, errorMessage = null, aiInsight = null)
            }
            val result = visionHelper.analyzePickedUri(getApplication(), uri)
            if (result.error != null) {
                _visionState.update {
                    it.copy(isAnalyzingStatic = false, errorMessage = result.error)
                }
                return@launch
            }

            _visionState.update {
                it.copy(
                    pickedBitmap = result.bitmap,
                    detectedObjects = result.objects,
                    sceneLabels = result.sceneLabels,
                    isAnalyzingStatic = false
                )
            }

            val topObj = result.objects.maxByOrNull { it.confidence }
            if (topObj != null) {
                _studioState.update {
                    it.copy(
                        lastDetectedLabel = topObj.label,
                        lastDetectedCount = result.objects.size,
                        lastConfidence = topObj.confidence
                    )
                }
                audioEngine.processDetections(
                    detections = result.objects,
                    settings = alertSettings.value,
                    customRules = alertRules.value
                ) { _, phrase, _ ->
                    _visionState.update { it.copy(lastAlertBanner = phrase) }
                }
                studioRepo.logDetection(
                    label = topObj.label,
                    confidence = topObj.confidence,
                    source = "GALLERY_IMAGE",
                    triggeredAlert = true
                )
            }
        }
    }

    fun clearPickedImage() {
        _visionState.update {
            it.copy(
                pickedBitmap = null,
                detectedObjects = emptyList(),
                sceneLabels = emptyList(),
                aiInsight = null
            )
        }
    }

    fun requestAiSceneInsight() {
        viewModelScope.launch {
            val state = _visionState.value
            _visionState.update { it.copy(isGeneratingInsight = true) }
            val insight = aiRepository.analyzeSceneInsight(
                bitmap = state.pickedBitmap,
                detectedObjects = state.detectedObjects,
                sceneLabels = state.sceneLabels
            )
            _visionState.update {
                it.copy(aiInsight = insight, isGeneratingInsight = false)
            }
        }
    }

    fun toggleLiveScanning() {
        _visionState.update { it.copy(isLiveScanning = !it.isLiveScanning) }
    }

    fun toggleCameraFacing() {
        _visionState.update { it.copy(useFrontCamera = !it.useFrontCamera, torchEnabled = false) }
    }

    fun toggleTorch() {
        _visionState.update { it.copy(torchEnabled = !it.torchEnabled) }
    }

    fun setZoomRatio(zoom: Float) {
        _visionState.update { it.copy(zoomRatio = zoom.coerceIn(1f, 5f)) }
    }

    fun setConfidenceFilter(threshold: Float) {
        _visionState.update { it.copy(confidenceFilter = threshold.coerceIn(0.1f, 0.95f)) }
    }

    fun setDetectAnyObject(any: Boolean) {
        _visionState.update { it.copy(detectAnyObject = any) }
    }

    fun addWatchlistKeyword(keyword: String) {
        val clean = keyword.trim()
        if (clean.isEmpty()) return
        _visionState.update { state ->
            if (state.watchlist.any { it.equals(clean, ignoreCase = true) }) state
            else state.copy(watchlist = state.watchlist + clean)
        }
    }

    fun removeWatchlistKeyword(keyword: String) {
        _visionState.update { state ->
            state.copy(watchlist = state.watchlist.filterNot { it == keyword })
        }
    }

    fun spawn3DFromDetectedObject(label: String) {
        val lower = label.lowercase()
        val geometry = when {
            "person" in lower || "robot" in lower || "face" in lower -> ModelGeometry.MECH_DRONE
            "plant" in lower || "flower" in lower || "food" in lower -> ModelGeometry.HELIX_MATRIX
            "computer" in lower || "phone" in lower || "tv" in lower -> ModelGeometry.CYBER_CUBE
            "ball" in lower || "fruit" in lower || "clock" in lower -> ModelGeometry.GEODESIC_SPHERE
            "furniture" in lower || "table" in lower -> ModelGeometry.WAVE_TERRAIN
            else -> ModelGeometry.TORUS_REACTOR
        }
        _studioState.update {
            it.copy(
                geometry = geometry,
                mode = AnimationMode.AI_REACTIVE_ORBIT,
                lastDetectedLabel = label,
                isPlaying = true
            )
        }
    }

    // --- 3D Studio Actions ---
    fun setGeometry(geometry: ModelGeometry) {
        _studioState.update { it.copy(geometry = geometry) }
    }

    fun setAnimationMode(mode: AnimationMode) {
        _studioState.update { it.copy(mode = mode) }
    }

    fun togglePlayback() {
        _studioState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun setPlaybackSpeed(speed: Float) {
        _studioState.update { it.copy(playbackSpeed = speed.coerceIn(0.1f, 4.0f)) }
    }

    fun setMotionSmoothness(smoothness: Float) {
        _studioState.update { it.copy(motionSmoothness = smoothness.coerceIn(0f, 0.96f)) }
    }

    fun toggleWireframe() {
        _studioState.update { it.copy(wireframeOverlay = !it.wireframeOverlay) }
    }

    fun toggleGrid() {
        _studioState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleAutoOrbit() {
        _studioState.update { it.copy(autoOrbitCamera = !it.autoOrbitCamera) }
    }

    fun addUnlimitedParameter(
        name: String,
        target: ParameterTarget,
        driver: WaveDriver,
        baseValue: Float,
        minValue: Float,
        maxValue: Float,
        frequencyHz: Float,
        amplitude: Float
    ) {
        val param = AnimationParameter(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "${target.displayName} #${_studioState.value.parameters.size + 1}" },
            target = target,
            driver = driver,
            baseValue = baseValue.coerceIn(minValue, maxValue),
            minValue = minValue,
            maxValue = maxValue,
            frequencyHz = frequencyHz.coerceIn(0.05f, 15f),
            amplitude = amplitude
        )
        _studioState.update { it.copy(parameters = it.parameters + param) }
    }

    fun updateParameter(updated: AnimationParameter) {
        _studioState.update { state ->
            state.copy(
                parameters = state.parameters.map { if (it.id == updated.id) updated else it }
            )
        }
    }

    fun duplicateParameter(id: String) {
        _studioState.update { state ->
            val src = state.parameters.firstOrNull { it.id == id } ?: return@update state
            val copy = src.copy(
                id = UUID.randomUUID().toString(),
                name = "${src.name} (Copy)",
                phaseDeg = (src.phaseDeg + 45f) % 360f
            )
            state.copy(parameters = state.parameters + copy)
        }
    }

    fun toggleParameterEnabled(id: String) {
        _studioState.update { state ->
            state.copy(
                parameters = state.parameters.map {
                    if (it.id == id) it.copy(enabled = !it.enabled) else it
                }
            )
        }
    }

    fun removeParameter(id: String) {
        _studioState.update { state ->
            state.copy(parameters = state.parameters.filterNot { it.id == id })
        }
    }

    fun generateAiChoreography(prompt: String, appendToExisting: Boolean = false) {
        viewModelScope.launch {
            _isGeneratingChoreo.value = true
            val result = aiRepository.generate3DChoreography(prompt)
            _aiChoreography.value = result
            _studioState.update { current ->
                val newParams = if (appendToExisting) {
                    current.parameters + result.parameters
                } else {
                    result.parameters
                }
                current.copy(
                    geometry = result.geometry,
                    mode = result.mode,
                    parameters = newParams,
                    isPlaying = true
                )
            }
            _isGeneratingChoreo.value = false
        }
    }

    fun saveCurrentPreset(name: String) {
        viewModelScope.launch {
            val s = _studioState.value
            studioRepo.savePreset(name, s.geometry, s.mode, s.parameters)
        }
    }

    fun loadPreset(preset: PresetEntity) {
        val geom = runCatching { ModelGeometry.valueOf(preset.geometryName) }
            .getOrDefault(ModelGeometry.TORUS_REACTOR)
        val mode = runCatching { AnimationMode.valueOf(preset.modeName) }
            .getOrDefault(AnimationMode.KINEMATIC_KEYFRAME)
        val params = studioRepo.decodeParameters(preset.parametersJson)
        _studioState.update {
            it.copy(
                geometry = geom,
                mode = mode,
                parameters = if (params.isNotEmpty()) params else it.parameters,
                isPlaying = true
            )
        }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch { studioRepo.deletePreset(id) }
    }

    fun exportParametersJson(): String {
        return studioRepo.exportParametersJson(_studioState.value.parameters)
    }

    // --- Audio Alert Actions ---
    fun updateAlertSettings(transform: (AlertSettings) -> AlertSettings) {
        viewModelScope.launch { prefsRepo.updateSettings(transform) }
    }

    fun testAudioAlert() {
        audioEngine.triggerTestAlert(alertSettings.value)
    }

    fun speakCustomPhrase(phrase: String) {
        audioEngine.speakPhrase(phrase, alertSettings.value)
    }

    fun addAlertRule(
        keyword: String,
        phrase: String,
        minConfidence: Float,
        style: AlertSoundStyle
    ) {
        if (keyword.isBlank()) return
        viewModelScope.launch {
            studioRepo.addAlertRule(
                AlertRuleEntity(
                    targetKeyword = keyword.trim(),
                    customSpeechPhrase = phrase.trim(),
                    minConfidence = minConfidence,
                    soundStyleName = style.name,
                    enabled = true
                )
            )
        }
    }

    fun toggleAlertRule(rule: AlertRuleEntity) {
        viewModelScope.launch {
            studioRepo.updateAlertRule(rule.copy(enabled = !rule.enabled))
        }
    }

    fun deleteAlertRule(id: Long) {
        viewModelScope.launch { studioRepo.deleteAlertRule(id) }
    }

    // --- Mirza Hub AI Chat + Database Actions ---
    fun setChatPersona(persona: ChatPersona) {
        _chatConfig.update { it.copy(selectedPersona = persona) }
    }

    fun toggleExtendedThinking() {
        _chatConfig.update { it.copy(extendedThinking = !it.extendedThinking) }
    }

    fun startNewChat() {
        chatStreamJob?.cancel()
        _streamingMessage.value = null
        _chatConfig.update { it.copy(attachedPhotoLabels = emptyList()) }
        viewModelScope.launch {
            studioRepo.clearChatHistory()
        }
    }

    fun attachChatPhoto(uri: Uri) {
        viewModelScope.launch {
            _chatConfig.update { it.copy(isAnalyzingAttachment = true) }
            val result = visionHelper.analyzePickedUri(getApplication(), uri)
            val labels = (result.objects.map { it.label } + result.sceneLabels.map { it.text })
                .distinct()
                .take(6)
            _chatConfig.update {
                it.copy(
                    attachedPhotoLabels = labels.ifEmpty { listOf("Image Attached") },
                    isAnalyzingAttachment = false
                )
            }
        }
    }

    fun clearChatAttachment() {
        _chatConfig.update { it.copy(attachedPhotoLabels = emptyList()) }
    }

    fun sendChatMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _streamingMessage.value?.isStreaming == true) return

        val cfg = _chatConfig.value
        val attached = cfg.attachedPhotoLabels
        val recentObjects = _visionState.value.detectedObjects.map { it.label }.distinct()
        val knowledgeSnapshot = knowledgeEntries.value

        val userMsg = ChatMessage(
            isUser = true,
            text = prompt,
            attachedLabels = attached
        )
        val assistantId = UUID.randomUUID().toString()
        val assistantPlaceholder = ChatMessage(
            id = assistantId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _chatConfig.update { it.copy(attachedPhotoLabels = emptyList()) }
        _streamingMessage.value = assistantPlaceholder

        chatStreamJob?.cancel()
        chatStreamJob = viewModelScope.launch {
            studioRepo.saveChatMessage(userMsg)
            aiRepository.streamChatReply(
                prompt = prompt,
                persona = cfg.selectedPersona,
                extendedThinking = cfg.extendedThinking,
                attachedLabels = attached,
                recentVisionObjects = recentObjects,
                knowledgeEntries = knowledgeSnapshot
            ).collect { delta ->
                val updated = assistantPlaceholder.copy(
                    text = delta.partialText,
                    thinkingTrace = delta.thinkingTrace,
                    artifact = delta.artifact,
                    isStreaming = !delta.isComplete,
                    notice = delta.notice
                )
                if (delta.isComplete) {
                    studioRepo.saveChatMessage(updated)
                    _streamingMessage.value = null
                } else {
                    _streamingMessage.value = updated
                }
            }
        }
    }

    fun applyChatArtifactToStudio(artifact: ChatArtifact) {
        _studioState.update { current ->
            current.copy(
                geometry = artifact.geometry ?: current.geometry,
                mode = artifact.mode ?: current.mode,
                parameters = if (artifact.parameters.isNotEmpty()) artifact.parameters else current.parameters,
                isPlaying = true
            )
        }
    }

    fun addKnowledgeEntry(title: String, content: String, category: String) {
        viewModelScope.launch {
            studioRepo.addKnowledgeEntry(title, content, category)
        }
    }

    fun deleteKnowledgeEntry(id: Long) {
        viewModelScope.launch {
            studioRepo.deleteKnowledgeEntry(id)
        }
    }

    fun deleteChatMessage(id: String) {
        viewModelScope.launch {
            studioRepo.deleteChatMessage(id)
        }
    }

    // --- Logs Actions ---
    fun clearLogs() {
        viewModelScope.launch { studioRepo.clearLogs() }
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch { studioRepo.deleteLog(id) }
    }

    override fun onCleared() {
        super.onCleared()
        chatStreamJob?.cancel()
        audioEngine.shutdown()
    }
}
