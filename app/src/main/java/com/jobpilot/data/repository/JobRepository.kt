package com.jobpilot.data.repository

import com.jobpilot.data.db.AppDatabase
import com.jobpilot.data.db.dao.JobDao
import com.jobpilot.data.db.entities.JobEntity
import kotlinx.coroutines.flow.Flow

class JobRepository(private val db: AppDatabase) {
    private val jobDao: JobDao = db.jobDao()
    
    suspend fun insert(job: JobEntity): Long = jobDao.insert(job)
    
    suspend fun insertAll(jobs: List<JobEntity>) = jobDao.insertAll(jobs)
    
    suspend fun update(job: JobEntity): Int = jobDao.update(job)
    
    suspend fun getById(id: Long): JobEntity? = jobDao.getById(id)
    
    suspend fun getByUrlHash(urlHash: String): JobEntity? = jobDao.getByUrlHash(urlHash)
    
    fun getByStatus(status: String): Flow<List<JobEntity>> = jobDao.getByStatus(status)
    
    fun getByStatuses(statuses: List<String>): Flow<List<JobEntity>> = jobDao.getByStatuses(statuses)
    
    suspend fun getAll(limit: Int = 50, offset: Int = 0): List<JobEntity> = jobDao.getAll(limit, offset)
    
    suspend fun updateStatus(id: Long, status: String): Int = jobDao.updateStatus(id, status, System.currentTimeMillis())
    
    suspend fun updateReferralAsked(id: Long, asked: Boolean): Int = jobDao.updateReferralAsked(id, asked, System.currentTimeMillis())
    
    suspend fun deleteById(id: Long): Int = jobDao.deleteById(id)
    
    suspend fun countByStatus(status: String): Int = jobDao.countByStatus(status)
}