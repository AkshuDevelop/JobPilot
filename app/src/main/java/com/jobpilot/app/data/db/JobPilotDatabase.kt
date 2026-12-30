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
        KeywordBenchmarkCacheEntity::class,
        PlatformAlertEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class JobPilotDatabase : RoomDatabase() {
    abstract fun jobDao(): JobDao
    abstract fun applicationDao(): ApplicationDao
    abstract fun referralDao(): ReferralDao
    abstract fun chatDao(): ChatDao
    abstract fun resumeProfileDao(): ResumeProfileDao
    abstract fun keywordBenchmarkDao(): KeywordBenchmarkDao
    abstract fun platformAlertDao(): PlatformAlertDao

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

        /**
         * Additive v3 -> v4 migration:
         * - Adds replySnippet / replyUpdatedAt columns to referrals.
         * - Creates platform_alerts table for Gmail & WebView inbox alerts.
         * - Adds query performance indices on jobs.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE referrals ADD COLUMN replySnippet TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE referrals ADD COLUMN replyUpdatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS platform_alerts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        externalId TEXT NOT NULL,
                        platform TEXT NOT NULL,
                        source TEXT NOT NULL,
                        sender TEXT NOT NULL,
                        subject TEXT NOT NULL,
                        snippet TEXT NOT NULL,
                        unreadCount INTEGER NOT NULL,
                        isSpam INTEGER NOT NULL,
                        isRead INTEGER NOT NULL,
                        receivedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_platform_alerts_platform ON platform_alerts(platform)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_platform_alerts_receivedAt ON platform_alerts(receivedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_platform_alerts_externalId ON platform_alerts(externalId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_jobs_isSaved ON jobs(isSaved)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_jobs_validityStatus ON jobs(validityStatus)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_jobs_matchScore ON jobs(matchScore)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_jobs_updatedAt ON jobs(updatedAt)")
            }
        }

        fun create(context: Context): JobPilotDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                JobPilotDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
        }
    }
}
