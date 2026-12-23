package com.jobpilot.data.repository

import com.jobpilot.data.db.AppDatabase
import com.jobpilot.data.db.dao.ResumeProfileDao
import com.jobpilot.data.db.entities.ResumeProfileEntity
import kotlinx.coroutines.flow.Flow

class ResumeProfileRepository(private val db: AppDatabase) {
    private val dao: ResumeProfileDao = db.resumeProfileDao()
    
    suspend fun insert(profile: ResumeProfileEntity): Long = dao.insert(profile)
    
    suspend fun update(profile: ResumeProfileEntity): Int = dao.update(profile)
    
    suspend fun getLatestProfile(): ResumeProfileEntity? = dao.getLatestProfile()
    
    suspend fun getById(id: Long): ResumeProfileEntity? = dao.getById(id)
    
    fun getAllProfiles(): Flow<List<ResumeProfileEntity>> = dao.getAllProfiles()
    
    suspend fun deleteById(id: Long): Int = dao.deleteById(id)
}