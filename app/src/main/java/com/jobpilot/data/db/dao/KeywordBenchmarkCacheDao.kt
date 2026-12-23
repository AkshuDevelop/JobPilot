package com.jobpilot.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface KeywordBenchmarkCacheDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: KeywordBenchmarkCacheEntity)
    
    @Query("SELECT * FROM keyword_benchmark_cache WHERE cacheKey = :key")
    suspend fun getByKey(key: String): KeywordBenchmarkCacheEntity?
    
    @Query("SELECT * FROM keyword_benchmark_cache WHERE roleFamily = :roleFamily AND expiresAt > :now")
    fun getValidByRoleFamily(roleFamily: String, now: Long): Flow<List<KeywordBenchmarkCacheEntity>>
    
    @Query("DELETE FROM keyword_benchmark_cache WHERE expiresAt <= :now")
    suspend fun cleanupExpired(now: Long): Int
    
    @Query("DELETE FROM keyword_benchmark_cache WHERE cacheKey = :key")
    suspend fun deleteByKey(key: String): Int
}