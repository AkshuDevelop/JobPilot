package com.jobpilot.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jobpilot.data.db.entities.ResumeProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ResumeProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: ResumeProfileEntity): Long
    
    @Update
    suspend fun update(profile: ResumeProfileEntity): Int
    
    @Query("SELECT * FROM resume_profiles ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestProfile(): ResumeProfileEntity?
    
    @Query("SELECT * FROM resume_profiles WHERE id = :id")
    suspend fun getById(id: Long): ResumeProfileEntity?
    
    @Query("SELECT * FROM resume_profiles ORDER BY updatedAt DESC")
    fun getAllProfiles(): Flow<List<ResumeProfileEntity>>
    
    @Query("DELETE FROM resume_profiles WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}