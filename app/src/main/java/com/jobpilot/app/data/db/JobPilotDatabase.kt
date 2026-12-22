package com.jobpilot.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        JobEntity::class,
        ApplicationEntity::class,
        ReferralEntity::class,
        ChatMessageEntity::class,
        ResumeProfileEntity::class,
        KeywordBenchmarkCacheEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class JobPilotDatabase : RoomDatabase() {
    abstract fun jobDao(): JobDao
    abstract fun applicationDao(): ApplicationDao
    abstract fun referralDao(): ReferralDao
    abstract fun chatDao(): ChatDao
    abstract fun resumeProfileDao(): ResumeProfileDao
    abstract fun keywordBenchmarkDao(): KeywordBenchmarkDao

    companion object {
        private const val DATABASE_NAME = "jobpilot.db"

        fun create(context: Context): JobPilotDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                JobPilotDatabase::class.java,
                DATABASE_NAME
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}
