package com.jobpilot.data.repository

import com.jobpilot.data.db.AppDatabase
import com.jobpilot.data.db.dao.KeywordBenchmarkCacheDao
import com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity
import kotlinx.coroutines.flow.Flow

class KeywordBenchmarkRepository(private val db: AppDatabase) {
    private val dao: KeywordBenchmarkCacheDao = db.keywordBenchmarkCacheDao()
    
    suspend fun insert(entity: KeywordBenchmarkCacheEntity) = dao.insert(entity)
    
    suspend fun getByKey(key: String): KeywordBenchmarkCacheEntity? = dao.getByKey(key)
    
    fun getValidByRoleFamily(roleFamily: String, now: Long): Flow<List<KeywordBenchmarkCacheEntity>> = dao.getValidByRoleFamily(roleFamily, now)
    
    suspend fun cleanupExpired(now: Long): Int = dao.cleanupExpired(now)
    
    suspend fun deleteByKey(key: String): Int = dao.deleteByKey(key)
}