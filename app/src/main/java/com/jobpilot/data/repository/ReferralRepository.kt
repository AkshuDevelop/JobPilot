package com.jobpilot.data.repository

import com.jobpilot.data.db.AppDatabase
import com.jobpilot.data.db.dao.ReferralDao
import com.jobpilot.data.db.entities.ReferralEntity
import kotlinx.coroutines.flow.Flow

class ReferralRepository(private val db: AppDatabase) {
    private val dao: ReferralDao = db.referralDao()
    
    suspend fun insert(referral: ReferralEntity): Long = dao.insert(referral)
    
    suspend fun update(referral: ReferralEntity): Int = dao.update(referral)
    
    suspend fun getById(id: Long): ReferralEntity? = dao.getById(id)
    
    fun getByStatus(status: String): Flow<List<ReferralEntity>> = dao.getByStatus(status)
    
    suspend fun getAll(limit: Int = 50, offset: Int = 0): List<ReferralEntity> = dao.getAll(limit, offset)
    
    suspend fun updateStatus(id: Long, status: String, sentAt: Long = System.currentTimeMillis()): Int = dao.updateStatus(id, status, sentAt)
    
    suspend fun deleteById(id: Long): Int = dao.deleteById(id)
}