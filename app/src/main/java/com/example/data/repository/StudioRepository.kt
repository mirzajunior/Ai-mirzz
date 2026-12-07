package com.example.data.repository

import com.example.data.local.AlertRuleDao
import com.example.data.local.AlertRuleEntity
import com.example.data.local.ChatDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DetectionLogDao
import com.example.data.local.DetectionLogEntity
import com.example.data.local.KnowledgeDao
import com.example.data.local.KnowledgeEntryEntity
import com.example.data.local.PresetDao
import com.example.data.local.PresetEntity
import com.example.domain.model.AnimationMode
import com.example.domain.model.AnimationParameter
import com.example.domain.model.ModelGeometry
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StudioRepository(
    private val detectionLogDao: DetectionLogDao,
    private val presetDao: PresetDao,
    private val alertRuleDao: AlertRuleDao,
    private val chatDao: ChatDao,
    private val knowledgeDao: KnowledgeDao
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val paramListType = Types.newParameterizedType(
        List::class.java,
        AnimationParameter::class.java
    )
    private val paramListAdapter = moshi.adapter<List<AnimationParameter>>(paramListType)
    private val artifactAdapter = moshi.adapter(ChatArtifact::class.java)

    val allLogs: Flow<List<DetectionLogEntity>> = detectionLogDao.observeAllLogs()
    val logCount: Flow<Int> = detectionLogDao.observeLogCount()
    val allPresets: Flow<List<PresetEntity>> = presetDao.observeAllPresets()
    val allAlertRules: Flow<List<AlertRuleEntity>> = alertRuleDao.observeAllRules()
    val allKnowledge: Flow<List<KnowledgeEntryEntity>> = knowledgeDao.observeAllKnowledge()

    val chatHistory: Flow<List<ChatMessage>> = chatDao.observeAllMessages().map { rows ->
        rows.map { row ->
            ChatMessage(
                id = row.id,
                isUser = row.isUser,
                text = row.text,
                thinkingTrace = row.thinkingTrace,
                attachedLabels = if (row.attachedLabelsCsv.isBlank()) emptyList()
                else row.attachedLabelsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                artifact = row.artifactJson?.let { runCatching { artifactAdapter.fromJson(it) }.getOrNull() },
                isStreaming = false,
                notice = row.notice,
                timestamp = row.timestamp
            )
        }
    }

    suspend fun saveChatMessage(message: ChatMessage) {
        chatDao.upsertMessage(
            ChatMessageEntity(
                id = message.id,
                isUser = message.isUser,
                text = message.text,
                thinkingTrace = message.thinkingTrace,
                attachedLabelsCsv = message.attachedLabels.joinToString(", "),
                artifactJson = message.artifact?.let { artifactAdapter.toJson(it) },
                notice = message.notice,
                timestamp = message.timestamp
            )
        )
    }

    suspend fun clearChatHistory() = chatDao.clearChatHistory()

    suspend fun deleteChatMessage(id: String) = chatDao.deleteMessageById(id)

    suspend fun addKnowledgeEntry(title: String, content: String, category: String) {
        if (title.isBlank() || content.isBlank()) return
        knowledgeDao.insertKnowledge(
            KnowledgeEntryEntity(
                title = title.trim(),
                content = content.trim(),
                category = category.trim().ifBlank { "General" }
            )
        )
    }

    suspend fun deleteKnowledgeEntry(id: Long) = knowledgeDao.deleteKnowledgeById(id)

    suspend fun logDetection(
        label: String,
        confidence: Float,
        source: String,
        triggeredAlert: Boolean
    ) {
        detectionLogDao.insertLog(
            DetectionLogEntity(
                label = label,
                confidence = confidence,
                source = source,
                triggeredAlert = triggeredAlert
            )
        )
    }

    suspend fun clearLogs() = detectionLogDao.clearAllLogs()

    suspend fun deleteLog(id: Long) = detectionLogDao.deleteLogById(id)

    suspend fun savePreset(
        name: String,
        geometry: ModelGeometry,
        mode: AnimationMode,
        parameters: List<AnimationParameter>
    ): Long {
        val json = paramListAdapter.toJson(parameters)
        return presetDao.insertPreset(
            PresetEntity(
                name = name.trim().ifBlank { "Custom Rig ${System.currentTimeMillis() % 1000}" },
                geometryName = geometry.name,
                modeName = mode.name,
                parametersJson = json
            )
        )
    }

    fun exportParametersJson(parameters: List<AnimationParameter>): String {
        return paramListAdapter.toJson(parameters)
    }

    fun decodeParameters(json: String): List<AnimationParameter> {
        return runCatching { paramListAdapter.fromJson(json) }.getOrNull().orEmpty()
    }

    suspend fun deletePreset(id: Long) = presetDao.deletePresetById(id)

    suspend fun addAlertRule(rule: AlertRuleEntity): Long = alertRuleDao.insertRule(rule)

    suspend fun updateAlertRule(rule: AlertRuleEntity) = alertRuleDao.updateRule(rule)

    suspend fun deleteAlertRule(id: Long) = alertRuleDao.deleteRuleById(id)
}
