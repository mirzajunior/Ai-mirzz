package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DetectionLogDao {
    @Query("SELECT * FROM detection_logs ORDER BY timestamp DESC")
    fun observeAllLogs(): Flow<List<DetectionLogEntity>>

    @Query("SELECT COUNT(*) FROM detection_logs")
    fun observeLogCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DetectionLogEntity)

    @Query("DELETE FROM detection_logs")
    suspend fun clearAllLogs()

    @Query("DELETE FROM detection_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)
}

@Dao
interface PresetDao {
    @Query("SELECT * FROM studio_presets ORDER BY createdAt DESC")
    fun observeAllPresets(): Flow<List<PresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: PresetEntity): Long

    @Query("DELETE FROM studio_presets WHERE id = :id")
    suspend fun deletePresetById(id: Long)
}

@Dao
interface AlertRuleDao {
    @Query("SELECT * FROM alert_rules ORDER BY createdAt DESC")
    fun observeAllRules(): Flow<List<AlertRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: AlertRuleEntity): Long

    @Update
    suspend fun updateRule(rule: AlertRuleEntity)

    @Query("DELETE FROM alert_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM mirza_chat_messages ORDER BY timestamp ASC")
    fun observeAllMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM mirza_chat_messages")
    suspend fun clearChatHistory()

    @Query("DELETE FROM mirza_chat_messages WHERE id = :id")
    suspend fun deleteMessageById(id: String)
}

@Dao
interface KnowledgeDao {
    @Query("SELECT * FROM mirza_knowledge_base ORDER BY createdAt DESC")
    fun observeAllKnowledge(): Flow<List<KnowledgeEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKnowledge(entry: KnowledgeEntryEntity): Long

    @Query("DELETE FROM mirza_knowledge_base WHERE id = :id")
    suspend fun deleteKnowledgeById(id: Long)
}
