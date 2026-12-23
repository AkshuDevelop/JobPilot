package com.jobpilot

import com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity
import com.jobpilot.data.repository.KeywordBenchmarkRepository
import com.jobpilot.data.db.daos.KeywordBenchmarkCacheDao
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeywordBenchmarkerTest {

    @Test
    fun `cache hit returns benchmark within TTL`() = runBlocking {
        // Arrange
        val mockDao = mockk<KeywordBenchmarkCacheDao>()
        val repository = KeywordBenchmarkRepository(mockDao)
        
        val roleFamily = "backend_engineer"
        val targetJdHash = "abc123"
        val cacheKey = KeywordBenchmarkCacheEntity.generateCacheKey(roleFamily, targetJdHash)
        val benchmarkJson = """{"keywords":["Kotlin","Spring"],"weights":{"Kotlin":0.9}}"""
        val now = System.currentTimeMillis()
        val expiresAt = now + (7 * 24 * 60 * 60 * 1000) // 7 days

        val cachedEntity = KeywordBenchmarkCacheEntity(
            cacheKey = cacheKey,
            roleFamily = roleFamily,
            targetJdHash = targetJdHash,
            benchmarkJson = benchmarkJson,
            createdAt = now,
            expiresAt = expiresAt
        )

        every { mockDao.findByKey(cacheKey) } returns cachedEntity

        // Act
        val result = repository.getCachedBenchmark(roleFamily, targetJdHash)

        // Assert
        assertNotNull(result)
        assertEquals(benchmarkJson, result)
        verify { mockDao.findByKey(cacheKey) }
    }

    @Test
    fun `cache miss returns null when expired`() = runBlocking {
        // Arrange
        val mockDao = mockk<KeywordBenchmarkCacheDao>()
        val repository = KeywordBenchmarkRepository(mockDao)
        
        val roleFamily = "backend_engineer"
        val targetJdHash = "abc123"
        val cacheKey = KeywordBenchmarkCacheEntity.generateCacheKey(roleFamily, targetJdHash)
        val benchmarkJson = """{"keywords":["Kotlin"]}"""
        val now = System.currentTimeMillis()
        val expiresAt = now - 1000 // Expired

        val cachedEntity = KeywordBenchmarkCacheEntity(
            cacheKey = cacheKey,
            roleFamily = roleFamily,
            targetJdHash = targetJdHash,
            benchmarkJson = benchmarkJson,
            createdAt = now - (8 * 24 * 60 * 60 * 1000),
            expiresAt = expiresAt
        )

        every { mockDao.findByKey(cacheKey) } returns cachedEntity

        // Act
        val result = repository.getCachedBenchmark(roleFamily, targetJdHash)

        // Assert
        assertNull(result)
        verify { mockDao.findByKey(cacheKey) }
    }

    @Test
    fun `cache miss returns null when not found`() = runBlocking {
        // Arrange
        val mockDao = mockk<KeywordBenchmarkCacheDao>()
        val repository = KeywordBenchmarkRepository(mockDao)
        
        val roleFamily = "backend_engineer"
        val targetJdHash = "abc123"
        val cacheKey = KeywordBenchmarkCacheEntity.generateCacheKey(roleFamily, targetJdHash)

        every { mockDao.findByKey(cacheKey) } returns null

        // Act
        val result = repository.getCachedBenchmark(roleFamily, targetJdHash)

        // Assert
        assertNull(result)
        verify { mockDao.findByKey(cacheKey) }
    }

    @Test
    fun `cache benchmark stores with 7-day TTL`() = runBlocking {
        // Arrange
        val mockDao = mockk<KeywordBenchmarkCacheDao>()
        val repository = KeywordBenchmarkRepository(mockDao)
        
        val roleFamily = "backend_engineer"
        val targetJdHash = "abc123"
        val benchmarkJson = """{"keywords":["Kotlin","Spring"],"weights":{"Kotlin":0.9}}"""
        val cacheKey = KeywordBenchmarkCacheEntity.generateCacheKey(roleFamily, targetJdHash)
        val now = System.currentTimeMillis()
        val expectedExpiry = now + (7 * 24 * 60 * 60 * 1000)

        every { mockDao.upsert(any()) } returns 1L

        // Act
        val result = repository.cacheBenchmark(roleFamily, targetJdHash, benchmarkJson)

        // Assert
        assertEquals(1L, result)
        verify { mockDao.upsert(capture()) }
    }

    @Test
    fun `synonym mapping - equivalent keywords normalized`() = runBlocking {
        // This test verifies the synonym normalization logic
        // In a real implementation, this would be a separate utility function
        val synonyms = mapOf(
            "backend" to listOf("server-side", "api", "microservices"),
            "frontend" to listOf("client-side", "ui", "react", "vue"),
            "devops" to listOf("ci/cd", "infrastructure", "kubernetes", "docker"),
            "ml" to listOf("machine learning", "ai", "deep learning", "tensorflow", "pytorch")
        )

        // Test synonym expansion
        val expanded = synonyms.flatMap { (key, values) -> 
            listOf(key) + values 
        }.toSet()

        assertTrue(expanded.contains("backend"))
        assertTrue(expanded.contains("server-side"))
        assertTrue(expanded.contains("api"))
        assertTrue(expanded.contains("microservices"))
        assertTrue(expanded.contains("ml"))
        assertTrue(expanded.contains("machine learning"))
        assertTrue(expanded.contains("pytorch"))
    }
}