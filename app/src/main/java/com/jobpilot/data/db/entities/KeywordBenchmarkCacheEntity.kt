package com.jobpilot.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "keyword_benchmark_cache")
data class KeywordBenchmarkCacheEntity(
    @PrimaryKey val cacheKey: String,
    val roleFamily: String,
    val targetJdHash: String,
    val benchmarkJson: String,
    val createdAt: Long = Instant.now().toEpochMilli(),
    val expiresAt: Long = Instant.now().plusSeconds(7 * 24 * 60 * 60).toEpochMilli()
) {
    companion object {
        const val TABLE_NAME = "keyword_benchmark_cache"
        const val TTL_DAYS = 7
        
        fun generateCacheKey(roleFamily: String, targetJdHash: String): String {
            return "${roleFamily}_${targetJdHash}"
        }
    }
    
    fun isExpired(): Boolean {
        return System.currentTimeMillis() > expiresAt
    }
}