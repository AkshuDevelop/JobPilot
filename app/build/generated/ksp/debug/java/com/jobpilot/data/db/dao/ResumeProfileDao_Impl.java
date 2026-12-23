package com.jobpilot.data.db.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.jobpilot.data.db.entities.ResumeProfileEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class ResumeProfileDao_Impl implements ResumeProfileDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<ResumeProfileEntity> __insertionAdapterOfResumeProfileEntity;

  private final EntityDeletionOrUpdateAdapter<ResumeProfileEntity> __updateAdapterOfResumeProfileEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeleteById;

  public ResumeProfileDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfResumeProfileEntity = new EntityInsertionAdapter<ResumeProfileEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `resume_profiles` (`id`,`fullName`,`email`,`phone`,`linkedinUrl`,`githubUrl`,`portfolioUrl`,`location`,`summary`,`educationJson`,`experienceJson`,`projectsJson`,`skillsJson`,`certificationsJson`,`achievementsJson`,`parsedJson`,`sourceFilePath`,`createdAt`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final ResumeProfileEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getFullName());
        statement.bindString(3, entity.getEmail());
        statement.bindString(4, entity.getPhone());
        statement.bindString(5, entity.getLinkedinUrl());
        statement.bindString(6, entity.getGithubUrl());
        statement.bindString(7, entity.getPortfolioUrl());
        statement.bindString(8, entity.getLocation());
        statement.bindString(9, entity.getSummary());
        statement.bindString(10, entity.getEducationJson());
        statement.bindString(11, entity.getExperienceJson());
        statement.bindString(12, entity.getProjectsJson());
        statement.bindString(13, entity.getSkillsJson());
        statement.bindString(14, entity.getCertificationsJson());
        statement.bindString(15, entity.getAchievementsJson());
        statement.bindString(16, entity.getParsedJson());
        statement.bindString(17, entity.getSourceFilePath());
        statement.bindLong(18, entity.getCreatedAt());
        statement.bindLong(19, entity.getUpdatedAt());
      }
    };
    this.__updateAdapterOfResumeProfileEntity = new EntityDeletionOrUpdateAdapter<ResumeProfileEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `resume_profiles` SET `id` = ?,`fullName` = ?,`email` = ?,`phone` = ?,`linkedinUrl` = ?,`githubUrl` = ?,`portfolioUrl` = ?,`location` = ?,`summary` = ?,`educationJson` = ?,`experienceJson` = ?,`projectsJson` = ?,`skillsJson` = ?,`certificationsJson` = ?,`achievementsJson` = ?,`parsedJson` = ?,`sourceFilePath` = ?,`createdAt` = ?,`updatedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final ResumeProfileEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getFullName());
        statement.bindString(3, entity.getEmail());
        statement.bindString(4, entity.getPhone());
        statement.bindString(5, entity.getLinkedinUrl());
        statement.bindString(6, entity.getGithubUrl());
        statement.bindString(7, entity.getPortfolioUrl());
        statement.bindString(8, entity.getLocation());
        statement.bindString(9, entity.getSummary());
        statement.bindString(10, entity.getEducationJson());
        statement.bindString(11, entity.getExperienceJson());
        statement.bindString(12, entity.getProjectsJson());
        statement.bindString(13, entity.getSkillsJson());
        statement.bindString(14, entity.getCertificationsJson());
        statement.bindString(15, entity.getAchievementsJson());
        statement.bindString(16, entity.getParsedJson());
        statement.bindString(17, entity.getSourceFilePath());
        statement.bindLong(18, entity.getCreatedAt());
        statement.bindLong(19, entity.getUpdatedAt());
        statement.bindLong(20, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM resume_profiles WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final ResumeProfileEntity profile,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfResumeProfileEntity.insertAndReturnId(profile);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final ResumeProfileEntity profile,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        int _total = 0;
        __db.beginTransaction();
        try {
          _total += __updateAdapterOfResumeProfileEntity.handle(profile);
          __db.setTransactionSuccessful();
          return _total;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteById(final long id, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteById.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object getLatestProfile(final Continuation<? super ResumeProfileEntity> $completion) {
    final String _sql = "SELECT * FROM resume_profiles ORDER BY updatedAt DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<ResumeProfileEntity>() {
      @Override
      @Nullable
      public ResumeProfileEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfFullName = CursorUtil.getColumnIndexOrThrow(_cursor, "fullName");
          final int _cursorIndexOfEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "email");
          final int _cursorIndexOfPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "phone");
          final int _cursorIndexOfLinkedinUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedinUrl");
          final int _cursorIndexOfGithubUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "githubUrl");
          final int _cursorIndexOfPortfolioUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "portfolioUrl");
          final int _cursorIndexOfLocation = CursorUtil.getColumnIndexOrThrow(_cursor, "location");
          final int _cursorIndexOfSummary = CursorUtil.getColumnIndexOrThrow(_cursor, "summary");
          final int _cursorIndexOfEducationJson = CursorUtil.getColumnIndexOrThrow(_cursor, "educationJson");
          final int _cursorIndexOfExperienceJson = CursorUtil.getColumnIndexOrThrow(_cursor, "experienceJson");
          final int _cursorIndexOfProjectsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "projectsJson");
          final int _cursorIndexOfSkillsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "skillsJson");
          final int _cursorIndexOfCertificationsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "certificationsJson");
          final int _cursorIndexOfAchievementsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "achievementsJson");
          final int _cursorIndexOfParsedJson = CursorUtil.getColumnIndexOrThrow(_cursor, "parsedJson");
          final int _cursorIndexOfSourceFilePath = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceFilePath");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final ResumeProfileEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpFullName;
            _tmpFullName = _cursor.getString(_cursorIndexOfFullName);
            final String _tmpEmail;
            _tmpEmail = _cursor.getString(_cursorIndexOfEmail);
            final String _tmpPhone;
            _tmpPhone = _cursor.getString(_cursorIndexOfPhone);
            final String _tmpLinkedinUrl;
            _tmpLinkedinUrl = _cursor.getString(_cursorIndexOfLinkedinUrl);
            final String _tmpGithubUrl;
            _tmpGithubUrl = _cursor.getString(_cursorIndexOfGithubUrl);
            final String _tmpPortfolioUrl;
            _tmpPortfolioUrl = _cursor.getString(_cursorIndexOfPortfolioUrl);
            final String _tmpLocation;
            _tmpLocation = _cursor.getString(_cursorIndexOfLocation);
            final String _tmpSummary;
            _tmpSummary = _cursor.getString(_cursorIndexOfSummary);
            final String _tmpEducationJson;
            _tmpEducationJson = _cursor.getString(_cursorIndexOfEducationJson);
            final String _tmpExperienceJson;
            _tmpExperienceJson = _cursor.getString(_cursorIndexOfExperienceJson);
            final String _tmpProjectsJson;
            _tmpProjectsJson = _cursor.getString(_cursorIndexOfProjectsJson);
            final String _tmpSkillsJson;
            _tmpSkillsJson = _cursor.getString(_cursorIndexOfSkillsJson);
            final String _tmpCertificationsJson;
            _tmpCertificationsJson = _cursor.getString(_cursorIndexOfCertificationsJson);
            final String _tmpAchievementsJson;
            _tmpAchievementsJson = _cursor.getString(_cursorIndexOfAchievementsJson);
            final String _tmpParsedJson;
            _tmpParsedJson = _cursor.getString(_cursorIndexOfParsedJson);
            final String _tmpSourceFilePath;
            _tmpSourceFilePath = _cursor.getString(_cursorIndexOfSourceFilePath);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new ResumeProfileEntity(_tmpId,_tmpFullName,_tmpEmail,_tmpPhone,_tmpLinkedinUrl,_tmpGithubUrl,_tmpPortfolioUrl,_tmpLocation,_tmpSummary,_tmpEducationJson,_tmpExperienceJson,_tmpProjectsJson,_tmpSkillsJson,_tmpCertificationsJson,_tmpAchievementsJson,_tmpParsedJson,_tmpSourceFilePath,_tmpCreatedAt,_tmpUpdatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getById(final long id,
      final Continuation<? super ResumeProfileEntity> $completion) {
    final String _sql = "SELECT * FROM resume_profiles WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<ResumeProfileEntity>() {
      @Override
      @Nullable
      public ResumeProfileEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfFullName = CursorUtil.getColumnIndexOrThrow(_cursor, "fullName");
          final int _cursorIndexOfEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "email");
          final int _cursorIndexOfPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "phone");
          final int _cursorIndexOfLinkedinUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedinUrl");
          final int _cursorIndexOfGithubUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "githubUrl");
          final int _cursorIndexOfPortfolioUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "portfolioUrl");
          final int _cursorIndexOfLocation = CursorUtil.getColumnIndexOrThrow(_cursor, "location");
          final int _cursorIndexOfSummary = CursorUtil.getColumnIndexOrThrow(_cursor, "summary");
          final int _cursorIndexOfEducationJson = CursorUtil.getColumnIndexOrThrow(_cursor, "educationJson");
          final int _cursorIndexOfExperienceJson = CursorUtil.getColumnIndexOrThrow(_cursor, "experienceJson");
          final int _cursorIndexOfProjectsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "projectsJson");
          final int _cursorIndexOfSkillsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "skillsJson");
          final int _cursorIndexOfCertificationsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "certificationsJson");
          final int _cursorIndexOfAchievementsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "achievementsJson");
          final int _cursorIndexOfParsedJson = CursorUtil.getColumnIndexOrThrow(_cursor, "parsedJson");
          final int _cursorIndexOfSourceFilePath = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceFilePath");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final ResumeProfileEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpFullName;
            _tmpFullName = _cursor.getString(_cursorIndexOfFullName);
            final String _tmpEmail;
            _tmpEmail = _cursor.getString(_cursorIndexOfEmail);
            final String _tmpPhone;
            _tmpPhone = _cursor.getString(_cursorIndexOfPhone);
            final String _tmpLinkedinUrl;
            _tmpLinkedinUrl = _cursor.getString(_cursorIndexOfLinkedinUrl);
            final String _tmpGithubUrl;
            _tmpGithubUrl = _cursor.getString(_cursorIndexOfGithubUrl);
            final String _tmpPortfolioUrl;
            _tmpPortfolioUrl = _cursor.getString(_cursorIndexOfPortfolioUrl);
            final String _tmpLocation;
            _tmpLocation = _cursor.getString(_cursorIndexOfLocation);
            final String _tmpSummary;
            _tmpSummary = _cursor.getString(_cursorIndexOfSummary);
            final String _tmpEducationJson;
            _tmpEducationJson = _cursor.getString(_cursorIndexOfEducationJson);
            final String _tmpExperienceJson;
            _tmpExperienceJson = _cursor.getString(_cursorIndexOfExperienceJson);
            final String _tmpProjectsJson;
            _tmpProjectsJson = _cursor.getString(_cursorIndexOfProjectsJson);
            final String _tmpSkillsJson;
            _tmpSkillsJson = _cursor.getString(_cursorIndexOfSkillsJson);
            final String _tmpCertificationsJson;
            _tmpCertificationsJson = _cursor.getString(_cursorIndexOfCertificationsJson);
            final String _tmpAchievementsJson;
            _tmpAchievementsJson = _cursor.getString(_cursorIndexOfAchievementsJson);
            final String _tmpParsedJson;
            _tmpParsedJson = _cursor.getString(_cursorIndexOfParsedJson);
            final String _tmpSourceFilePath;
            _tmpSourceFilePath = _cursor.getString(_cursorIndexOfSourceFilePath);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new ResumeProfileEntity(_tmpId,_tmpFullName,_tmpEmail,_tmpPhone,_tmpLinkedinUrl,_tmpGithubUrl,_tmpPortfolioUrl,_tmpLocation,_tmpSummary,_tmpEducationJson,_tmpExperienceJson,_tmpProjectsJson,_tmpSkillsJson,_tmpCertificationsJson,_tmpAchievementsJson,_tmpParsedJson,_tmpSourceFilePath,_tmpCreatedAt,_tmpUpdatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<ResumeProfileEntity>> getAllProfiles() {
    final String _sql = "SELECT * FROM resume_profiles ORDER BY updatedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"resume_profiles"}, new Callable<List<ResumeProfileEntity>>() {
      @Override
      @NonNull
      public List<ResumeProfileEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfFullName = CursorUtil.getColumnIndexOrThrow(_cursor, "fullName");
          final int _cursorIndexOfEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "email");
          final int _cursorIndexOfPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "phone");
          final int _cursorIndexOfLinkedinUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "linkedinUrl");
          final int _cursorIndexOfGithubUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "githubUrl");
          final int _cursorIndexOfPortfolioUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "portfolioUrl");
          final int _cursorIndexOfLocation = CursorUtil.getColumnIndexOrThrow(_cursor, "location");
          final int _cursorIndexOfSummary = CursorUtil.getColumnIndexOrThrow(_cursor, "summary");
          final int _cursorIndexOfEducationJson = CursorUtil.getColumnIndexOrThrow(_cursor, "educationJson");
          final int _cursorIndexOfExperienceJson = CursorUtil.getColumnIndexOrThrow(_cursor, "experienceJson");
          final int _cursorIndexOfProjectsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "projectsJson");
          final int _cursorIndexOfSkillsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "skillsJson");
          final int _cursorIndexOfCertificationsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "certificationsJson");
          final int _cursorIndexOfAchievementsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "achievementsJson");
          final int _cursorIndexOfParsedJson = CursorUtil.getColumnIndexOrThrow(_cursor, "parsedJson");
          final int _cursorIndexOfSourceFilePath = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceFilePath");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<ResumeProfileEntity> _result = new ArrayList<ResumeProfileEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ResumeProfileEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpFullName;
            _tmpFullName = _cursor.getString(_cursorIndexOfFullName);
            final String _tmpEmail;
            _tmpEmail = _cursor.getString(_cursorIndexOfEmail);
            final String _tmpPhone;
            _tmpPhone = _cursor.getString(_cursorIndexOfPhone);
            final String _tmpLinkedinUrl;
            _tmpLinkedinUrl = _cursor.getString(_cursorIndexOfLinkedinUrl);
            final String _tmpGithubUrl;
            _tmpGithubUrl = _cursor.getString(_cursorIndexOfGithubUrl);
            final String _tmpPortfolioUrl;
            _tmpPortfolioUrl = _cursor.getString(_cursorIndexOfPortfolioUrl);
            final String _tmpLocation;
            _tmpLocation = _cursor.getString(_cursorIndexOfLocation);
            final String _tmpSummary;
            _tmpSummary = _cursor.getString(_cursorIndexOfSummary);
            final String _tmpEducationJson;
            _tmpEducationJson = _cursor.getString(_cursorIndexOfEducationJson);
            final String _tmpExperienceJson;
            _tmpExperienceJson = _cursor.getString(_cursorIndexOfExperienceJson);
            final String _tmpProjectsJson;
            _tmpProjectsJson = _cursor.getString(_cursorIndexOfProjectsJson);
            final String _tmpSkillsJson;
            _tmpSkillsJson = _cursor.getString(_cursorIndexOfSkillsJson);
            final String _tmpCertificationsJson;
            _tmpCertificationsJson = _cursor.getString(_cursorIndexOfCertificationsJson);
            final String _tmpAchievementsJson;
            _tmpAchievementsJson = _cursor.getString(_cursorIndexOfAchievementsJson);
            final String _tmpParsedJson;
            _tmpParsedJson = _cursor.getString(_cursorIndexOfParsedJson);
            final String _tmpSourceFilePath;
            _tmpSourceFilePath = _cursor.getString(_cursorIndexOfSourceFilePath);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new ResumeProfileEntity(_tmpId,_tmpFullName,_tmpEmail,_tmpPhone,_tmpLinkedinUrl,_tmpGithubUrl,_tmpPortfolioUrl,_tmpLocation,_tmpSummary,_tmpEducationJson,_tmpExperienceJson,_tmpProjectsJson,_tmpSkillsJson,_tmpCertificationsJson,_tmpAchievementsJson,_tmpParsedJson,_tmpSourceFilePath,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
