package com.jobpilot.data.repository

import com.jobpilot.data.db.AppDatabase
import com.jobpilot.data.db.dao.ApplicationDao
import com.jobpilot.data.db.entities.ApplicationEntity
import kotlinx.coroutines.flow.Flow

class ApplicationRepository(private val db: AppDatabase) {
    private val applicationDao: ApplicationDao = db.applicationDao()
    
    suspend fun insert(application: ApplicationEntity): Long = applicationDao.insert(application)
    
    suspend fun update(application: ApplicationEntity): Int = applicationDao.update(application)
    
    suspend fun getByJobId(jobId: Long): ApplicationEntity? = applicationDao.getByJobId(jobId)
    
    suspend fun getById(id: Long): ApplicationEntity? = applicationDao.getById(id)
    
    fun getBySegment(segment: String): Flow<List<ApplicationEntity>> = applicationDao.getBySegment(segment)
    
    suspend fun updateSegment(jobId: Long, segment: String): Int = applicationDao.updateSegment(jobId, segment, System.currentTimeMillis())
    
    suspend fun updateDeliveryStatus(jobId: Long, status: String, sentAt: Long): Int = applicationDao.updateDeliveryStatus(jobId, status, sentAt, System.currentTimeMillis())
    
    suspend fun countSentToday(segment: String, startOfDay: Long): Int = applicationDao.countSentToday(segment, startOfDay)
}