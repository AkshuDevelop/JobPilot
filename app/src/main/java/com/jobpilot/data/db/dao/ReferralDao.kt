package com.jobpilot.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jobpilot.data.db.entities.ReferralEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReferralDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(referral: ReferralEntity): Long
    
    @Update
    suspend fun update(referral: ReferralEntity): Int
    
    @Query("SELECT * FROM referrals WHERE id = :id")
    suspend fun getById(id: Long): ReferralEntity?
    
    @Query("SELECT * FROM referrals WHERE status = :status ORDER BY sentAt DESC")
    fun getByStatus(status: String): Flow<List<ReferralEntity>>
    
    @Query("SELECT * FROM referrals ORDER BY sentAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getAll(limit: Int, offset: Int): List<ReferralEntity>
    
    @Query("UPDATE referrals SET status = :status, sentAt = :sentAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, sentAt: Long): Int
    
    @Query("DELETE FROM referrals WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}