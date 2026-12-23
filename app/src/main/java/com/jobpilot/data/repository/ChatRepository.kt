package com.jobpilot.data.repository

import com.jobpilot.data.db.AppDatabase
import com.jobpilot.data.db.dao.ChatMessageDao
import com.jobpilot.data.db.entities.ChatMessageEntity
import kotlinx.coroutines.flow.Flow

class ChatRepository(private val db: AppDatabase) {
    private val dao: ChatMessageDao = db.chatMessageDao()
    
    suspend fun insert(message: ChatMessageEntity): Long = dao.insert(message)
    
    suspend fun insertAll(messages: List<ChatMessageEntity>) = dao.insertAll(messages)
    
    fun getAll(): Flow<List<ChatMessageEntity>> = dao.getAll()
    
    suspend fun getRecent(limit: Int = 100): List<ChatMessageEntity> = dao.getRecent(limit)
    
    suspend fun deleteOld(before: Long): Int = dao.deleteOld(before)
}