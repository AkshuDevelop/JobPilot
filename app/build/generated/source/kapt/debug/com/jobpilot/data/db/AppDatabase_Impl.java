package com.jobpilot.data.db;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import com.jobpilot.data.db.dao.ApplicationDao;
import com.jobpilot.data.db.dao.ApplicationDao_Impl;
import com.jobpilot.data.db.dao.ChatMessageDao;
import com.jobpilot.data.db.dao.ChatMessageDao_Impl;
import com.jobpilot.data.db.dao.JobDao;
import com.jobpilot.data.db.dao.JobDao_Impl;
import com.jobpilot.data.db.dao.KeywordBenchmarkCacheDao;
import com.jobpilot.data.db.dao.KeywordBenchmarkCacheDao_Impl;
import com.jobpilot.data.db.dao.ReferralDao;
import com.jobpilot.data.db.dao.ReferralDao_Impl;
import com.jobpilot.data.db.dao.ResumeProfileDao;
import com.jobpilot.data.db.dao.ResumeProfileDao_Impl;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile JobDao _jobDao;

  private volatile ApplicationDao _applicationDao;

  private volatile ResumeProfileDao _resumeProfileDao;

  private volatile ReferralDao _referralDao;

  private volatile ChatMessageDao _chatMessageDao;

  private volatile KeywordBenchmarkCacheDao _keywordBenchmarkCacheDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(1) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `jobs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `urlHash` TEXT NOT NULL, `initial` TEXT NOT NULL, `title` TEXT NOT NULL, `company` TEXT NOT NULL, `city` TEXT NOT NULL, `stipend` TEXT NOT NULL, `type` TEXT NOT NULL, `source` TEXT NOT NULL, `bannerUrl` TEXT NOT NULL, `matchNote` TEXT NOT NULL, `matchedProject` TEXT NOT NULL, `recruiterEmail` TEXT NOT NULL, `status` TEXT NOT NULL, `referralAsked` INTEGER NOT NULL, `emailSubject` TEXT NOT NULL, `emailBody` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `applications` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `jobId` INTEGER NOT NULL, `segment` TEXT NOT NULL, `subject` TEXT NOT NULL, `body` TEXT NOT NULL, `sentAt` INTEGER NOT NULL, `deliveryStatus` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`jobId`) REFERENCES `jobs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_applications_jobId` ON `applications` (`jobId`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `resume_profiles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `fullName` TEXT NOT NULL, `email` TEXT NOT NULL, `phone` TEXT NOT NULL, `linkedinUrl` TEXT NOT NULL, `githubUrl` TEXT NOT NULL, `portfolioUrl` TEXT NOT NULL, `location` TEXT NOT NULL, `summary` TEXT NOT NULL, `educationJson` TEXT NOT NULL, `experienceJson` TEXT NOT NULL, `projectsJson` TEXT NOT NULL, `skillsJson` TEXT NOT NULL, `certificationsJson` TEXT NOT NULL, `achievementsJson` TEXT NOT NULL, `parsedJson` TEXT NOT NULL, `sourceFilePath` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `referrals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `initials` TEXT NOT NULL, `name` TEXT NOT NULL, `company` TEXT NOT NULL, `role` TEXT NOT NULL, `when` TEXT NOT NULL, `status` TEXT NOT NULL, `body` TEXT NOT NULL, `sentAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `chat_messages` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sender` TEXT NOT NULL, `text` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `keyword_benchmark_cache` (`cacheKey` TEXT NOT NULL, `roleFamily` TEXT NOT NULL, `targetJdHash` TEXT NOT NULL, `benchmarkJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `expiresAt` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'd803b82a20c64733df01aa4df9931489')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `jobs`");
        db.execSQL("DROP TABLE IF EXISTS `applications`");
        db.execSQL("DROP TABLE IF EXISTS `resume_profiles`");
        db.execSQL("DROP TABLE IF EXISTS `referrals`");
        db.execSQL("DROP TABLE IF EXISTS `chat_messages`");
        db.execSQL("DROP TABLE IF EXISTS `keyword_benchmark_cache`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        db.execSQL("PRAGMA foreign_keys = ON");
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsJobs = new HashMap<String, TableInfo.Column>(19);
        _columnsJobs.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("urlHash", new TableInfo.Column("urlHash", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("initial", new TableInfo.Column("initial", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("company", new TableInfo.Column("company", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("city", new TableInfo.Column("city", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("stipend", new TableInfo.Column("stipend", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("type", new TableInfo.Column("type", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("source", new TableInfo.Column("source", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("bannerUrl", new TableInfo.Column("bannerUrl", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("matchNote", new TableInfo.Column("matchNote", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("matchedProject", new TableInfo.Column("matchedProject", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("recruiterEmail", new TableInfo.Column("recruiterEmail", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("status", new TableInfo.Column("status", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("referralAsked", new TableInfo.Column("referralAsked", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("emailSubject", new TableInfo.Column("emailSubject", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("emailBody", new TableInfo.Column("emailBody", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJobs.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysJobs = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesJobs = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoJobs = new TableInfo("jobs", _columnsJobs, _foreignKeysJobs, _indicesJobs);
        final TableInfo _existingJobs = TableInfo.read(db, "jobs");
        if (!_infoJobs.equals(_existingJobs)) {
          return new RoomOpenHelper.ValidationResult(false, "jobs(com.jobpilot.data.db.entities.JobEntity).\n"
                  + " Expected:\n" + _infoJobs + "\n"
                  + " Found:\n" + _existingJobs);
        }
        final HashMap<String, TableInfo.Column> _columnsApplications = new HashMap<String, TableInfo.Column>(8);
        _columnsApplications.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsApplications.put("jobId", new TableInfo.Column("jobId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsApplications.put("segment", new TableInfo.Column("segment", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsApplications.put("subject", new TableInfo.Column("subject", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsApplications.put("body", new TableInfo.Column("body", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsApplications.put("sentAt", new TableInfo.Column("sentAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsApplications.put("deliveryStatus", new TableInfo.Column("deliveryStatus", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsApplications.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysApplications = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysApplications.add(new TableInfo.ForeignKey("jobs", "CASCADE", "NO ACTION", Arrays.asList("jobId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesApplications = new HashSet<TableInfo.Index>(1);
        _indicesApplications.add(new TableInfo.Index("index_applications_jobId", false, Arrays.asList("jobId"), Arrays.asList("ASC")));
        final TableInfo _infoApplications = new TableInfo("applications", _columnsApplications, _foreignKeysApplications, _indicesApplications);
        final TableInfo _existingApplications = TableInfo.read(db, "applications");
        if (!_infoApplications.equals(_existingApplications)) {
          return new RoomOpenHelper.ValidationResult(false, "applications(com.jobpilot.data.db.entities.ApplicationEntity).\n"
                  + " Expected:\n" + _infoApplications + "\n"
                  + " Found:\n" + _existingApplications);
        }
        final HashMap<String, TableInfo.Column> _columnsResumeProfiles = new HashMap<String, TableInfo.Column>(19);
        _columnsResumeProfiles.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("fullName", new TableInfo.Column("fullName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("email", new TableInfo.Column("email", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("phone", new TableInfo.Column("phone", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("linkedinUrl", new TableInfo.Column("linkedinUrl", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("githubUrl", new TableInfo.Column("githubUrl", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("portfolioUrl", new TableInfo.Column("portfolioUrl", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("location", new TableInfo.Column("location", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("summary", new TableInfo.Column("summary", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("educationJson", new TableInfo.Column("educationJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("experienceJson", new TableInfo.Column("experienceJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("projectsJson", new TableInfo.Column("projectsJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("skillsJson", new TableInfo.Column("skillsJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("certificationsJson", new TableInfo.Column("certificationsJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("achievementsJson", new TableInfo.Column("achievementsJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("parsedJson", new TableInfo.Column("parsedJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("sourceFilePath", new TableInfo.Column("sourceFilePath", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResumeProfiles.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysResumeProfiles = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesResumeProfiles = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoResumeProfiles = new TableInfo("resume_profiles", _columnsResumeProfiles, _foreignKeysResumeProfiles, _indicesResumeProfiles);
        final TableInfo _existingResumeProfiles = TableInfo.read(db, "resume_profiles");
        if (!_infoResumeProfiles.equals(_existingResumeProfiles)) {
          return new RoomOpenHelper.ValidationResult(false, "resume_profiles(com.jobpilot.data.db.entities.ResumeProfileEntity).\n"
                  + " Expected:\n" + _infoResumeProfiles + "\n"
                  + " Found:\n" + _existingResumeProfiles);
        }
        final HashMap<String, TableInfo.Column> _columnsReferrals = new HashMap<String, TableInfo.Column>(9);
        _columnsReferrals.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReferrals.put("initials", new TableInfo.Column("initials", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReferrals.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReferrals.put("company", new TableInfo.Column("company", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReferrals.put("role", new TableInfo.Column("role", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReferrals.put("when", new TableInfo.Column("when", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReferrals.put("status", new TableInfo.Column("status", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReferrals.put("body", new TableInfo.Column("body", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReferrals.put("sentAt", new TableInfo.Column("sentAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysReferrals = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesReferrals = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoReferrals = new TableInfo("referrals", _columnsReferrals, _foreignKeysReferrals, _indicesReferrals);
        final TableInfo _existingReferrals = TableInfo.read(db, "referrals");
        if (!_infoReferrals.equals(_existingReferrals)) {
          return new RoomOpenHelper.ValidationResult(false, "referrals(com.jobpilot.data.db.entities.ReferralEntity).\n"
                  + " Expected:\n" + _infoReferrals + "\n"
                  + " Found:\n" + _existingReferrals);
        }
        final HashMap<String, TableInfo.Column> _columnsChatMessages = new HashMap<String, TableInfo.Column>(4);
        _columnsChatMessages.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsChatMessages.put("sender", new TableInfo.Column("sender", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsChatMessages.put("text", new TableInfo.Column("text", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsChatMessages.put("timestamp", new TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysChatMessages = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesChatMessages = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoChatMessages = new TableInfo("chat_messages", _columnsChatMessages, _foreignKeysChatMessages, _indicesChatMessages);
        final TableInfo _existingChatMessages = TableInfo.read(db, "chat_messages");
        if (!_infoChatMessages.equals(_existingChatMessages)) {
          return new RoomOpenHelper.ValidationResult(false, "chat_messages(com.jobpilot.data.db.entities.ChatMessageEntity).\n"
                  + " Expected:\n" + _infoChatMessages + "\n"
                  + " Found:\n" + _existingChatMessages);
        }
        final HashMap<String, TableInfo.Column> _columnsKeywordBenchmarkCache = new HashMap<String, TableInfo.Column>(6);
        _columnsKeywordBenchmarkCache.put("cacheKey", new TableInfo.Column("cacheKey", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsKeywordBenchmarkCache.put("roleFamily", new TableInfo.Column("roleFamily", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsKeywordBenchmarkCache.put("targetJdHash", new TableInfo.Column("targetJdHash", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsKeywordBenchmarkCache.put("benchmarkJson", new TableInfo.Column("benchmarkJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsKeywordBenchmarkCache.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsKeywordBenchmarkCache.put("expiresAt", new TableInfo.Column("expiresAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysKeywordBenchmarkCache = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesKeywordBenchmarkCache = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoKeywordBenchmarkCache = new TableInfo("keyword_benchmark_cache", _columnsKeywordBenchmarkCache, _foreignKeysKeywordBenchmarkCache, _indicesKeywordBenchmarkCache);
        final TableInfo _existingKeywordBenchmarkCache = TableInfo.read(db, "keyword_benchmark_cache");
        if (!_infoKeywordBenchmarkCache.equals(_existingKeywordBenchmarkCache)) {
          return new RoomOpenHelper.ValidationResult(false, "keyword_benchmark_cache(com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity).\n"
                  + " Expected:\n" + _infoKeywordBenchmarkCache + "\n"
                  + " Found:\n" + _existingKeywordBenchmarkCache);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "d803b82a20c64733df01aa4df9931489", "4fd6f6955c64e9bf2fcc311bb8351467");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "jobs","applications","resume_profiles","referrals","chat_messages","keyword_benchmark_cache");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    final boolean _supportsDeferForeignKeys = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP;
    try {
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = FALSE");
      }
      super.beginTransaction();
      if (_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA defer_foreign_keys = TRUE");
      }
      _db.execSQL("DELETE FROM `jobs`");
      _db.execSQL("DELETE FROM `applications`");
      _db.execSQL("DELETE FROM `resume_profiles`");
      _db.execSQL("DELETE FROM `referrals`");
      _db.execSQL("DELETE FROM `chat_messages`");
      _db.execSQL("DELETE FROM `keyword_benchmark_cache`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = TRUE");
      }
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(JobDao.class, JobDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ApplicationDao.class, ApplicationDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ResumeProfileDao.class, ResumeProfileDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ReferralDao.class, ReferralDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ChatMessageDao.class, ChatMessageDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(KeywordBenchmarkCacheDao.class, KeywordBenchmarkCacheDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public JobDao jobDao() {
    if (_jobDao != null) {
      return _jobDao;
    } else {
      synchronized(this) {
        if(_jobDao == null) {
          _jobDao = new JobDao_Impl(this);
        }
        return _jobDao;
      }
    }
  }

  @Override
  public ApplicationDao applicationDao() {
    if (_applicationDao != null) {
      return _applicationDao;
    } else {
      synchronized(this) {
        if(_applicationDao == null) {
          _applicationDao = new ApplicationDao_Impl(this);
        }
        return _applicationDao;
      }
    }
  }

  @Override
  public ResumeProfileDao resumeProfileDao() {
    if (_resumeProfileDao != null) {
      return _resumeProfileDao;
    } else {
      synchronized(this) {
        if(_resumeProfileDao == null) {
          _resumeProfileDao = new ResumeProfileDao_Impl(this);
        }
        return _resumeProfileDao;
      }
    }
  }

  @Override
  public ReferralDao referralDao() {
    if (_referralDao != null) {
      return _referralDao;
    } else {
      synchronized(this) {
        if(_referralDao == null) {
          _referralDao = new ReferralDao_Impl(this);
        }
        return _referralDao;
      }
    }
  }

  @Override
  public ChatMessageDao chatMessageDao() {
    if (_chatMessageDao != null) {
      return _chatMessageDao;
    } else {
      synchronized(this) {
        if(_chatMessageDao == null) {
          _chatMessageDao = new ChatMessageDao_Impl(this);
        }
        return _chatMessageDao;
      }
    }
  }

  @Override
  public KeywordBenchmarkCacheDao keywordBenchmarkCacheDao() {
    if (_keywordBenchmarkCacheDao != null) {
      return _keywordBenchmarkCacheDao;
    } else {
      synchronized(this) {
        if(_keywordBenchmarkCacheDao == null) {
          _keywordBenchmarkCacheDao = new KeywordBenchmarkCacheDao_Impl(this);
        }
        return _keywordBenchmarkCacheDao;
      }
    }
  }
}
