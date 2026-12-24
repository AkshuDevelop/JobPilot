package com.jobpilot.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        JobEntity::class,
        ApplicationEntity::class,
        ReferralEntity::class,
        ChatMessageEntity::class,
        ResumeProfileEntity::class,
        KeywordBenchmarkCacheEntity::class
    ],
    version = 3,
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

        /**
         * Preserves all user data (Master Resume, saved jobs, applications, referrals)
         * when upgrading from schema v1 to v2.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE jobs ADD COLUMN validityStatus TEXT NOT NULL DEFAULT 'CAUTION'"
                )
            }
        }

        /**
         * Adds Gmail reply-tracking columns to referrals: threadId, messageId,
         * sentToEmail, companyDomain, replyStatus.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE referrals ADD COLUMN threadId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE referrals ADD COLUMN messageId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE referrals ADD COLUMN sentToEmail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE referrals ADD COLUMN companyDomain TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "ALTER TABLE referrals ADD COLUMN replyStatus TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun create(context: Context): JobPilotDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                JobPilotDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
        }
    }
}
