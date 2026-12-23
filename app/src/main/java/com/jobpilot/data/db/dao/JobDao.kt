package com.jobpilot.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jobpilot.data.db.entities.JobEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(job: JobEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(jobs: List<JobEntity>)
    
    @Update
    suspend fun update(job: JobEntity): Int
    
    @Query("SELECT * FROM jobs WHERE id = :id")
    suspend fun getById(id: Long): JobEntity?
    
    @Query("SELECT * FROM jobs WHERE urlHash = :urlHash")
    suspend fun getByUrlHash(urlHash: String): JobEntity?
    
    @Query("SELECT * FROM jobs WHERE status = :status ORDER BY createdAt DESC")
    fun getByStatus(status: String): Flow<List<JobEntity>>
    
    @Query("SELECT * FROM jobs WHERE status IN (:statuses) ORDER BY createdAt DESC")
    fun getByStatuses(statuses: List<String>): Flow<List<JobEntity>>
    
    @Query("SELECT * FROM jobs ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getAll(limit: Int, offset: Int): List<JobEntity>
    
    @Query("UPDATE jobs SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, updatedAt: Long): Int
    
    @Query("UPDATE jobs SET referralAsked = :asked, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateReferralAsked(id: Long, asked: Boolean, updatedAt: Long): Int
    
    @Query("DELETE FROM jobs WHERE id = :id")
    suspend fun deleteById(id: Long): Int
    
    @Query("SELECT COUNT(*) FROM jobs WHERE status = :status")
    suspend fun countByStatus(status: String): Int
}