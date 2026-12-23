package com.jobpilot.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.jobpilot.data.db.dao.ApplicationDao
import com.jobpilot.data.db.dao.ChatMessageDao
import com.jobpilot.data.db.dao.JobDao
import com.jobpilot.data.db.dao.KeywordBenchmarkCacheDao
import com.jobpilot.data.db.dao.ReferralDao
import com.jobpilot.data.db.dao.ResumeProfileDao
import com.jobpilot.data.db.entities.ApplicationEntity
import com.jobpilot.data.db.entities.ChatMessageEntity
import com.jobpilot.data.db.entities.JobEntity
import com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity
import com.jobpilot.data.db.entities.ReferralEntity
import com.jobpilot.data.db.entities.ResumeProfileEntity
import com.jobpilot.data.db.converters.Converters

@Database(
    entities = [
        JobEntity::class,
        ApplicationEntity::class,
        ResumeProfileEntity::class,
        ReferralEntity::class,
        ChatMessageEntity::class,
        KeywordBenchmarkCacheEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun jobDao(): JobDao
    abstract fun applicationDao(): ApplicationDao
    abstract fun resumeProfileDao(): ResumeProfileDao
    abstract fun referralDao(): ReferralDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun keywordBenchmarkCacheDao(): KeywordBenchmarkCacheDao
    
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "jobpilot_db"
                ).fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}