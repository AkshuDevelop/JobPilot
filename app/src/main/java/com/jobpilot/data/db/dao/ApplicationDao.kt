package com.jobpilot.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jobpilot.data.db.entities.ApplicationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ApplicationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(application: ApplicationEntity): Long
    
    @Update
    suspend fun update(application: ApplicationEntity): Int
    
    @Query("SELECT * FROM applications WHERE jobId = :jobId")
    suspend fun getByJobId(jobId: Long): ApplicationEntity?
    
    @Query("SELECT * FROM applications WHERE id = :id")
    suspend fun getById(id: Long): ApplicationEntity?
    
    @Query("SELECT * FROM applications WHERE segment = :segment")
    fun getBySegment(segment: String): Flow<List<ApplicationEntity>>
    
    @Query("UPDATE applications SET segment = :segment, updatedAt = :updatedAt WHERE jobId = :jobId")
    suspend fun updateSegment(jobId: Long, segment: String, updatedAt: Long): Int
    
    @Query("UPDATE applications SET deliveryStatus = :status, sentAt = :sentAt, updatedAt = :updatedAt WHERE jobId = :jobId")
    suspend fun updateDeliveryStatus(jobId: Long, status: String, sentAt: Long, updatedAt: Long): Int
    
    @Query("SELECT COUNT(*) FROM applications WHERE segment = :segment AND sentAt >= :startOfDay")
    suspend fun countSentToday(segment: String, startOfDay: Long): Int
}