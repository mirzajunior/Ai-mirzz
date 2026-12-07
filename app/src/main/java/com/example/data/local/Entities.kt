package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "detection_logs")
data class DetectionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val confidence: Float,
    val source: String,
    val triggeredAlert: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "studio_presets")
data class PresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val geometryName: String,
    val modeName: String,
    val parametersJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "alert_rules")
data class AlertRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetKeyword: String,
    val customSpeechPhrase: String,
    val minConfidence: Float,
    val soundStyleName: String,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "mirza_chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val isUser: Boolean,
    val text: String,
    val thinkingTrace: String? = null,
    val attachedLabelsCsv: String = "",
    val artifactJson: String? = null,
    val notice: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "mirza_knowledge_base")
data class KnowledgeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "General",
    val createdAt: Long = System.currentTimeMillis()
)
