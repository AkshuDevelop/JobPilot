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
import androidx.room.util.StringUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.jobpilot.data.db.entities.JobEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.StringBuilder;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class JobDao_Impl implements JobDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<JobEntity> __insertionAdapterOfJobEntity;

  private final EntityDeletionOrUpdateAdapter<JobEntity> __updateAdapterOfJobEntity;

  private final SharedSQLiteStatement __preparedStmtOfUpdateStatus;

  private final SharedSQLiteStatement __preparedStmtOfUpdateReferralAsked;

  private final SharedSQLiteStatement __preparedStmtOfDeleteById;

  public JobDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfJobEntity = new EntityInsertionAdapter<JobEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `jobs` (`id`,`urlHash`,`initial`,`title`,`company`,`city`,`stipend`,`type`,`source`,`bannerUrl`,`matchNote`,`matchedProject`,`recruiterEmail`,`status`,`referralAsked`,`emailSubject`,`emailBody`,`createdAt`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final JobEntity entity) {
        statement.bindLong(1, entity.getId());
        if (entity.getUrlHash() == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, entity.getUrlHash());
        }
        if (entity.getInitial() == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.getInitial());
        }
        if (entity.getTitle() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getTitle());
        }
        if (entity.getCompany() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getCompany());
        }
        if (entity.getCity() == null) {
          statement.bindNull(6);
        } else {
          statement.bindString(6, entity.getCity());
        }
        if (entity.getStipend() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getStipend());
        }
        if (entity.getType() == null) {
          statement.bindNull(8);
        } else {
          statement.bindString(8, entity.getType());
        }
        if (entity.getSource() == null) {
          statement.bindNull(9);
        } else {
          statement.bindString(9, entity.getSource());
        }
        if (entity.getBannerUrl() == null) {
          statement.bindNull(10);
        } else {
          statement.bindString(10, entity.getBannerUrl());
        }
        if (entity.getMatchNote() == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.getMatchNote());
        }
        if (entity.getMatchedProject() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getMatchedProject());
        }
        if (entity.getRecruiterEmail() == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.getRecruiterEmail());
        }
        if (entity.getStatus() == null) {
          statement.bindNull(14);
        } else {
          statement.bindString(14, entity.getStatus());
        }
        final int _tmp = entity.getReferralAsked() ? 1 : 0;
        statement.bindLong(15, _tmp);
        if (entity.getEmailSubject() == null) {
          statement.bindNull(16);
        } else {
          statement.bindString(16, entity.getEmailSubject());
        }
        if (entity.getEmailBody() == null) {
          statement.bindNull(17);
        } else {
          statement.bindString(17, entity.getEmailBody());
        }
        statement.bindLong(18, entity.getCreatedAt());
        statement.bindLong(19, entity.getUpdatedAt());
      }
    };
    this.__updateAdapterOfJobEntity = new EntityDeletionOrUpdateAdapter<JobEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `jobs` SET `id` = ?,`urlHash` = ?,`initial` = ?,`title` = ?,`company` = ?,`city` = ?,`stipend` = ?,`type` = ?,`source` = ?,`bannerUrl` = ?,`matchNote` = ?,`matchedProject` = ?,`recruiterEmail` = ?,`status` = ?,`referralAsked` = ?,`emailSubject` = ?,`emailBody` = ?,`createdAt` = ?,`updatedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final JobEntity entity) {
        statement.bindLong(1, entity.getId());
        if (entity.getUrlHash() == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, entity.getUrlHash());
        }
        if (entity.getInitial() == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.getInitial());
        }
        if (entity.getTitle() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getTitle());
        }
        if (entity.getCompany() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getCompany());
        }
        if (entity.getCity() == null) {
          statement.bindNull(6);
        } else {
          statement.bindString(6, entity.getCity());
        }
        if (entity.getStipend() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getStipend());
        }
        if (entity.getType() == null) {
          statement.bindNull(8);
        } else {
          statement.bindString(8, entity.getType());
        }
        if (entity.getSource() == null) {
          statement.bindNull(9);
        } else {
          statement.bindString(9, entity.getSource());
        }
        if (entity.getBannerUrl() == null) {
          statement.bindNull(10);
        } else {
          statement.bindString(10, entity.getBannerUrl());
        }
        if (entity.getMatchNote() == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.getMatchNote());
        }
        if (entity.getMatchedProject() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getMatchedProject());
        }
        if (entity.getRecruiterEmail() == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.getRecruiterEmail());
        }
        if (entity.getStatus() == null) {
          statement.bindNull(14);
        } else {
          statement.bindString(14, entity.getStatus());
        }
        final int _tmp = entity.getReferralAsked() ? 1 : 0;
        statement.bindLong(15, _tmp);
        if (entity.getEmailSubject() == null) {
          statement.bindNull(16);
        } else {
          statement.bindString(16, entity.getEmailSubject());
        }
        if (entity.getEmailBody() == null) {
          statement.bindNull(17);
        } else {
          statement.bindString(17, entity.getEmailBody());
        }
        statement.bindLong(18, entity.getCreatedAt());
        statement.bindLong(19, entity.getUpdatedAt());
        statement.bindLong(20, entity.getId());
      }
    };
    this.__preparedStmtOfUpdateStatus = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE jobs SET status = ?, updatedAt = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateReferralAsked = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE jobs SET referralAsked = ?, updatedAt = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM jobs WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final JobEntity job, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfJobEntity.insertAndReturnId(job);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<JobEntity> jobs,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfJobEntity.insert(jobs);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final JobEntity job, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        int _total = 0;
        __db.beginTransaction();
        try {
          _total += __updateAdapterOfJobEntity.handle(job);
          __db.setTransactionSuccessful();
          return _total;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateStatus(final long id, final String status, final long updatedAt,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateStatus.acquire();
        int _argIndex = 1;
        if (status == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindString(_argIndex, status);
        }
        _argIndex = 2;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 3;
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
          __preparedStmtOfUpdateStatus.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateReferralAsked(final long id, final boolean asked, final long updatedAt,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateReferralAsked.acquire();
        int _argIndex = 1;
        final int _tmp = asked ? 1 : 0;
        _stmt.bindLong(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 3;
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
          __preparedStmtOfUpdateReferralAsked.release(_stmt);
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
  public Object getById(final long id, final Continuation<? super JobEntity> $completion) {
    final String _sql = "SELECT * FROM jobs WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<JobEntity>() {
      @Override
      @Nullable
      public JobEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUrlHash = CursorUtil.getColumnIndexOrThrow(_cursor, "urlHash");
          final int _cursorIndexOfInitial = CursorUtil.getColumnIndexOrThrow(_cursor, "initial");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCompany = CursorUtil.getColumnIndexOrThrow(_cursor, "company");
          final int _cursorIndexOfCity = CursorUtil.getColumnIndexOrThrow(_cursor, "city");
          final int _cursorIndexOfStipend = CursorUtil.getColumnIndexOrThrow(_cursor, "stipend");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfSource = CursorUtil.getColumnIndexOrThrow(_cursor, "source");
          final int _cursorIndexOfBannerUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "bannerUrl");
          final int _cursorIndexOfMatchNote = CursorUtil.getColumnIndexOrThrow(_cursor, "matchNote");
          final int _cursorIndexOfMatchedProject = CursorUtil.getColumnIndexOrThrow(_cursor, "matchedProject");
          final int _cursorIndexOfRecruiterEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "recruiterEmail");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfReferralAsked = CursorUtil.getColumnIndexOrThrow(_cursor, "referralAsked");
          final int _cursorIndexOfEmailSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "emailSubject");
          final int _cursorIndexOfEmailBody = CursorUtil.getColumnIndexOrThrow(_cursor, "emailBody");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final JobEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUrlHash;
            if (_cursor.isNull(_cursorIndexOfUrlHash)) {
              _tmpUrlHash = null;
            } else {
              _tmpUrlHash = _cursor.getString(_cursorIndexOfUrlHash);
            }
            final String _tmpInitial;
            if (_cursor.isNull(_cursorIndexOfInitial)) {
              _tmpInitial = null;
            } else {
              _tmpInitial = _cursor.getString(_cursorIndexOfInitial);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final String _tmpCompany;
            if (_cursor.isNull(_cursorIndexOfCompany)) {
              _tmpCompany = null;
            } else {
              _tmpCompany = _cursor.getString(_cursorIndexOfCompany);
            }
            final String _tmpCity;
            if (_cursor.isNull(_cursorIndexOfCity)) {
              _tmpCity = null;
            } else {
              _tmpCity = _cursor.getString(_cursorIndexOfCity);
            }
            final String _tmpStipend;
            if (_cursor.isNull(_cursorIndexOfStipend)) {
              _tmpStipend = null;
            } else {
              _tmpStipend = _cursor.getString(_cursorIndexOfStipend);
            }
            final String _tmpType;
            if (_cursor.isNull(_cursorIndexOfType)) {
              _tmpType = null;
            } else {
              _tmpType = _cursor.getString(_cursorIndexOfType);
            }
            final String _tmpSource;
            if (_cursor.isNull(_cursorIndexOfSource)) {
              _tmpSource = null;
            } else {
              _tmpSource = _cursor.getString(_cursorIndexOfSource);
            }
            final String _tmpBannerUrl;
            if (_cursor.isNull(_cursorIndexOfBannerUrl)) {
              _tmpBannerUrl = null;
            } else {
              _tmpBannerUrl = _cursor.getString(_cursorIndexOfBannerUrl);
            }
            final String _tmpMatchNote;
            if (_cursor.isNull(_cursorIndexOfMatchNote)) {
              _tmpMatchNote = null;
            } else {
              _tmpMatchNote = _cursor.getString(_cursorIndexOfMatchNote);
            }
            final String _tmpMatchedProject;
            if (_cursor.isNull(_cursorIndexOfMatchedProject)) {
              _tmpMatchedProject = null;
            } else {
              _tmpMatchedProject = _cursor.getString(_cursorIndexOfMatchedProject);
            }
            final String _tmpRecruiterEmail;
            if (_cursor.isNull(_cursorIndexOfRecruiterEmail)) {
              _tmpRecruiterEmail = null;
            } else {
              _tmpRecruiterEmail = _cursor.getString(_cursorIndexOfRecruiterEmail);
            }
            final String _tmpStatus;
            if (_cursor.isNull(_cursorIndexOfStatus)) {
              _tmpStatus = null;
            } else {
              _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            }
            final boolean _tmpReferralAsked;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfReferralAsked);
            _tmpReferralAsked = _tmp != 0;
            final String _tmpEmailSubject;
            if (_cursor.isNull(_cursorIndexOfEmailSubject)) {
              _tmpEmailSubject = null;
            } else {
              _tmpEmailSubject = _cursor.getString(_cursorIndexOfEmailSubject);
            }
            final String _tmpEmailBody;
            if (_cursor.isNull(_cursorIndexOfEmailBody)) {
              _tmpEmailBody = null;
            } else {
              _tmpEmailBody = _cursor.getString(_cursorIndexOfEmailBody);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new JobEntity(_tmpId,_tmpUrlHash,_tmpInitial,_tmpTitle,_tmpCompany,_tmpCity,_tmpStipend,_tmpType,_tmpSource,_tmpBannerUrl,_tmpMatchNote,_tmpMatchedProject,_tmpRecruiterEmail,_tmpStatus,_tmpReferralAsked,_tmpEmailSubject,_tmpEmailBody,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Object getByUrlHash(final String urlHash,
      final Continuation<? super JobEntity> $completion) {
    final String _sql = "SELECT * FROM jobs WHERE urlHash = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    if (urlHash == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, urlHash);
    }
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<JobEntity>() {
      @Override
      @Nullable
      public JobEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUrlHash = CursorUtil.getColumnIndexOrThrow(_cursor, "urlHash");
          final int _cursorIndexOfInitial = CursorUtil.getColumnIndexOrThrow(_cursor, "initial");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCompany = CursorUtil.getColumnIndexOrThrow(_cursor, "company");
          final int _cursorIndexOfCity = CursorUtil.getColumnIndexOrThrow(_cursor, "city");
          final int _cursorIndexOfStipend = CursorUtil.getColumnIndexOrThrow(_cursor, "stipend");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfSource = CursorUtil.getColumnIndexOrThrow(_cursor, "source");
          final int _cursorIndexOfBannerUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "bannerUrl");
          final int _cursorIndexOfMatchNote = CursorUtil.getColumnIndexOrThrow(_cursor, "matchNote");
          final int _cursorIndexOfMatchedProject = CursorUtil.getColumnIndexOrThrow(_cursor, "matchedProject");
          final int _cursorIndexOfRecruiterEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "recruiterEmail");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfReferralAsked = CursorUtil.getColumnIndexOrThrow(_cursor, "referralAsked");
          final int _cursorIndexOfEmailSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "emailSubject");
          final int _cursorIndexOfEmailBody = CursorUtil.getColumnIndexOrThrow(_cursor, "emailBody");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final JobEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUrlHash;
            if (_cursor.isNull(_cursorIndexOfUrlHash)) {
              _tmpUrlHash = null;
            } else {
              _tmpUrlHash = _cursor.getString(_cursorIndexOfUrlHash);
            }
            final String _tmpInitial;
            if (_cursor.isNull(_cursorIndexOfInitial)) {
              _tmpInitial = null;
            } else {
              _tmpInitial = _cursor.getString(_cursorIndexOfInitial);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final String _tmpCompany;
            if (_cursor.isNull(_cursorIndexOfCompany)) {
              _tmpCompany = null;
            } else {
              _tmpCompany = _cursor.getString(_cursorIndexOfCompany);
            }
            final String _tmpCity;
            if (_cursor.isNull(_cursorIndexOfCity)) {
              _tmpCity = null;
            } else {
              _tmpCity = _cursor.getString(_cursorIndexOfCity);
            }
            final String _tmpStipend;
            if (_cursor.isNull(_cursorIndexOfStipend)) {
              _tmpStipend = null;
            } else {
              _tmpStipend = _cursor.getString(_cursorIndexOfStipend);
            }
            final String _tmpType;
            if (_cursor.isNull(_cursorIndexOfType)) {
              _tmpType = null;
            } else {
              _tmpType = _cursor.getString(_cursorIndexOfType);
            }
            final String _tmpSource;
            if (_cursor.isNull(_cursorIndexOfSource)) {
              _tmpSource = null;
            } else {
              _tmpSource = _cursor.getString(_cursorIndexOfSource);
            }
            final String _tmpBannerUrl;
            if (_cursor.isNull(_cursorIndexOfBannerUrl)) {
              _tmpBannerUrl = null;
            } else {
              _tmpBannerUrl = _cursor.getString(_cursorIndexOfBannerUrl);
            }
            final String _tmpMatchNote;
            if (_cursor.isNull(_cursorIndexOfMatchNote)) {
              _tmpMatchNote = null;
            } else {
              _tmpMatchNote = _cursor.getString(_cursorIndexOfMatchNote);
            }
            final String _tmpMatchedProject;
            if (_cursor.isNull(_cursorIndexOfMatchedProject)) {
              _tmpMatchedProject = null;
            } else {
              _tmpMatchedProject = _cursor.getString(_cursorIndexOfMatchedProject);
            }
            final String _tmpRecruiterEmail;
            if (_cursor.isNull(_cursorIndexOfRecruiterEmail)) {
              _tmpRecruiterEmail = null;
            } else {
              _tmpRecruiterEmail = _cursor.getString(_cursorIndexOfRecruiterEmail);
            }
            final String _tmpStatus;
            if (_cursor.isNull(_cursorIndexOfStatus)) {
              _tmpStatus = null;
            } else {
              _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            }
            final boolean _tmpReferralAsked;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfReferralAsked);
            _tmpReferralAsked = _tmp != 0;
            final String _tmpEmailSubject;
            if (_cursor.isNull(_cursorIndexOfEmailSubject)) {
              _tmpEmailSubject = null;
            } else {
              _tmpEmailSubject = _cursor.getString(_cursorIndexOfEmailSubject);
            }
            final String _tmpEmailBody;
            if (_cursor.isNull(_cursorIndexOfEmailBody)) {
              _tmpEmailBody = null;
            } else {
              _tmpEmailBody = _cursor.getString(_cursorIndexOfEmailBody);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new JobEntity(_tmpId,_tmpUrlHash,_tmpInitial,_tmpTitle,_tmpCompany,_tmpCity,_tmpStipend,_tmpType,_tmpSource,_tmpBannerUrl,_tmpMatchNote,_tmpMatchedProject,_tmpRecruiterEmail,_tmpStatus,_tmpReferralAsked,_tmpEmailSubject,_tmpEmailBody,_tmpCreatedAt,_tmpUpdatedAt);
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
  public Flow<List<JobEntity>> getByStatus(final String status) {
    final String _sql = "SELECT * FROM jobs WHERE status = ? ORDER BY createdAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    if (status == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, status);
    }
    return CoroutinesRoom.createFlow(__db, false, new String[] {"jobs"}, new Callable<List<JobEntity>>() {
      @Override
      @NonNull
      public List<JobEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUrlHash = CursorUtil.getColumnIndexOrThrow(_cursor, "urlHash");
          final int _cursorIndexOfInitial = CursorUtil.getColumnIndexOrThrow(_cursor, "initial");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCompany = CursorUtil.getColumnIndexOrThrow(_cursor, "company");
          final int _cursorIndexOfCity = CursorUtil.getColumnIndexOrThrow(_cursor, "city");
          final int _cursorIndexOfStipend = CursorUtil.getColumnIndexOrThrow(_cursor, "stipend");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfSource = CursorUtil.getColumnIndexOrThrow(_cursor, "source");
          final int _cursorIndexOfBannerUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "bannerUrl");
          final int _cursorIndexOfMatchNote = CursorUtil.getColumnIndexOrThrow(_cursor, "matchNote");
          final int _cursorIndexOfMatchedProject = CursorUtil.getColumnIndexOrThrow(_cursor, "matchedProject");
          final int _cursorIndexOfRecruiterEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "recruiterEmail");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfReferralAsked = CursorUtil.getColumnIndexOrThrow(_cursor, "referralAsked");
          final int _cursorIndexOfEmailSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "emailSubject");
          final int _cursorIndexOfEmailBody = CursorUtil.getColumnIndexOrThrow(_cursor, "emailBody");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<JobEntity> _result = new ArrayList<JobEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final JobEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUrlHash;
            if (_cursor.isNull(_cursorIndexOfUrlHash)) {
              _tmpUrlHash = null;
            } else {
              _tmpUrlHash = _cursor.getString(_cursorIndexOfUrlHash);
            }
            final String _tmpInitial;
            if (_cursor.isNull(_cursorIndexOfInitial)) {
              _tmpInitial = null;
            } else {
              _tmpInitial = _cursor.getString(_cursorIndexOfInitial);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final String _tmpCompany;
            if (_cursor.isNull(_cursorIndexOfCompany)) {
              _tmpCompany = null;
            } else {
              _tmpCompany = _cursor.getString(_cursorIndexOfCompany);
            }
            final String _tmpCity;
            if (_cursor.isNull(_cursorIndexOfCity)) {
              _tmpCity = null;
            } else {
              _tmpCity = _cursor.getString(_cursorIndexOfCity);
            }
            final String _tmpStipend;
            if (_cursor.isNull(_cursorIndexOfStipend)) {
              _tmpStipend = null;
            } else {
              _tmpStipend = _cursor.getString(_cursorIndexOfStipend);
            }
            final String _tmpType;
            if (_cursor.isNull(_cursorIndexOfType)) {
              _tmpType = null;
            } else {
              _tmpType = _cursor.getString(_cursorIndexOfType);
            }
            final String _tmpSource;
            if (_cursor.isNull(_cursorIndexOfSource)) {
              _tmpSource = null;
            } else {
              _tmpSource = _cursor.getString(_cursorIndexOfSource);
            }
            final String _tmpBannerUrl;
            if (_cursor.isNull(_cursorIndexOfBannerUrl)) {
              _tmpBannerUrl = null;
            } else {
              _tmpBannerUrl = _cursor.getString(_cursorIndexOfBannerUrl);
            }
            final String _tmpMatchNote;
            if (_cursor.isNull(_cursorIndexOfMatchNote)) {
              _tmpMatchNote = null;
            } else {
              _tmpMatchNote = _cursor.getString(_cursorIndexOfMatchNote);
            }
            final String _tmpMatchedProject;
            if (_cursor.isNull(_cursorIndexOfMatchedProject)) {
              _tmpMatchedProject = null;
            } else {
              _tmpMatchedProject = _cursor.getString(_cursorIndexOfMatchedProject);
            }
            final String _tmpRecruiterEmail;
            if (_cursor.isNull(_cursorIndexOfRecruiterEmail)) {
              _tmpRecruiterEmail = null;
            } else {
              _tmpRecruiterEmail = _cursor.getString(_cursorIndexOfRecruiterEmail);
            }
            final String _tmpStatus;
            if (_cursor.isNull(_cursorIndexOfStatus)) {
              _tmpStatus = null;
            } else {
              _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            }
            final boolean _tmpReferralAsked;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfReferralAsked);
            _tmpReferralAsked = _tmp != 0;
            final String _tmpEmailSubject;
            if (_cursor.isNull(_cursorIndexOfEmailSubject)) {
              _tmpEmailSubject = null;
            } else {
              _tmpEmailSubject = _cursor.getString(_cursorIndexOfEmailSubject);
            }
            final String _tmpEmailBody;
            if (_cursor.isNull(_cursorIndexOfEmailBody)) {
              _tmpEmailBody = null;
            } else {
              _tmpEmailBody = _cursor.getString(_cursorIndexOfEmailBody);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new JobEntity(_tmpId,_tmpUrlHash,_tmpInitial,_tmpTitle,_tmpCompany,_tmpCity,_tmpStipend,_tmpType,_tmpSource,_tmpBannerUrl,_tmpMatchNote,_tmpMatchedProject,_tmpRecruiterEmail,_tmpStatus,_tmpReferralAsked,_tmpEmailSubject,_tmpEmailBody,_tmpCreatedAt,_tmpUpdatedAt);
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

  @Override
  public Flow<List<JobEntity>> getByStatuses(final List<String> statuses) {
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT * FROM jobs WHERE status IN (");
    final int _inputSize = statuses.size();
    StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
    _stringBuilder.append(") ORDER BY createdAt DESC");
    final String _sql = _stringBuilder.toString();
    final int _argCount = 0 + _inputSize;
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, _argCount);
    int _argIndex = 1;
    for (String _item : statuses) {
      if (_item == null) {
        _statement.bindNull(_argIndex);
      } else {
        _statement.bindString(_argIndex, _item);
      }
      _argIndex++;
    }
    return CoroutinesRoom.createFlow(__db, false, new String[] {"jobs"}, new Callable<List<JobEntity>>() {
      @Override
      @NonNull
      public List<JobEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUrlHash = CursorUtil.getColumnIndexOrThrow(_cursor, "urlHash");
          final int _cursorIndexOfInitial = CursorUtil.getColumnIndexOrThrow(_cursor, "initial");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCompany = CursorUtil.getColumnIndexOrThrow(_cursor, "company");
          final int _cursorIndexOfCity = CursorUtil.getColumnIndexOrThrow(_cursor, "city");
          final int _cursorIndexOfStipend = CursorUtil.getColumnIndexOrThrow(_cursor, "stipend");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfSource = CursorUtil.getColumnIndexOrThrow(_cursor, "source");
          final int _cursorIndexOfBannerUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "bannerUrl");
          final int _cursorIndexOfMatchNote = CursorUtil.getColumnIndexOrThrow(_cursor, "matchNote");
          final int _cursorIndexOfMatchedProject = CursorUtil.getColumnIndexOrThrow(_cursor, "matchedProject");
          final int _cursorIndexOfRecruiterEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "recruiterEmail");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfReferralAsked = CursorUtil.getColumnIndexOrThrow(_cursor, "referralAsked");
          final int _cursorIndexOfEmailSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "emailSubject");
          final int _cursorIndexOfEmailBody = CursorUtil.getColumnIndexOrThrow(_cursor, "emailBody");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<JobEntity> _result = new ArrayList<JobEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final JobEntity _item_1;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUrlHash;
            if (_cursor.isNull(_cursorIndexOfUrlHash)) {
              _tmpUrlHash = null;
            } else {
              _tmpUrlHash = _cursor.getString(_cursorIndexOfUrlHash);
            }
            final String _tmpInitial;
            if (_cursor.isNull(_cursorIndexOfInitial)) {
              _tmpInitial = null;
            } else {
              _tmpInitial = _cursor.getString(_cursorIndexOfInitial);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final String _tmpCompany;
            if (_cursor.isNull(_cursorIndexOfCompany)) {
              _tmpCompany = null;
            } else {
              _tmpCompany = _cursor.getString(_cursorIndexOfCompany);
            }
            final String _tmpCity;
            if (_cursor.isNull(_cursorIndexOfCity)) {
              _tmpCity = null;
            } else {
              _tmpCity = _cursor.getString(_cursorIndexOfCity);
            }
            final String _tmpStipend;
            if (_cursor.isNull(_cursorIndexOfStipend)) {
              _tmpStipend = null;
            } else {
              _tmpStipend = _cursor.getString(_cursorIndexOfStipend);
            }
            final String _tmpType;
            if (_cursor.isNull(_cursorIndexOfType)) {
              _tmpType = null;
            } else {
              _tmpType = _cursor.getString(_cursorIndexOfType);
            }
            final String _tmpSource;
            if (_cursor.isNull(_cursorIndexOfSource)) {
              _tmpSource = null;
            } else {
              _tmpSource = _cursor.getString(_cursorIndexOfSource);
            }
            final String _tmpBannerUrl;
            if (_cursor.isNull(_cursorIndexOfBannerUrl)) {
              _tmpBannerUrl = null;
            } else {
              _tmpBannerUrl = _cursor.getString(_cursorIndexOfBannerUrl);
            }
            final String _tmpMatchNote;
            if (_cursor.isNull(_cursorIndexOfMatchNote)) {
              _tmpMatchNote = null;
            } else {
              _tmpMatchNote = _cursor.getString(_cursorIndexOfMatchNote);
            }
            final String _tmpMatchedProject;
            if (_cursor.isNull(_cursorIndexOfMatchedProject)) {
              _tmpMatchedProject = null;
            } else {
              _tmpMatchedProject = _cursor.getString(_cursorIndexOfMatchedProject);
            }
            final String _tmpRecruiterEmail;
            if (_cursor.isNull(_cursorIndexOfRecruiterEmail)) {
              _tmpRecruiterEmail = null;
            } else {
              _tmpRecruiterEmail = _cursor.getString(_cursorIndexOfRecruiterEmail);
            }
            final String _tmpStatus;
            if (_cursor.isNull(_cursorIndexOfStatus)) {
              _tmpStatus = null;
            } else {
              _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            }
            final boolean _tmpReferralAsked;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfReferralAsked);
            _tmpReferralAsked = _tmp != 0;
            final String _tmpEmailSubject;
            if (_cursor.isNull(_cursorIndexOfEmailSubject)) {
              _tmpEmailSubject = null;
            } else {
              _tmpEmailSubject = _cursor.getString(_cursorIndexOfEmailSubject);
            }
            final String _tmpEmailBody;
            if (_cursor.isNull(_cursorIndexOfEmailBody)) {
              _tmpEmailBody = null;
            } else {
              _tmpEmailBody = _cursor.getString(_cursorIndexOfEmailBody);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item_1 = new JobEntity(_tmpId,_tmpUrlHash,_tmpInitial,_tmpTitle,_tmpCompany,_tmpCity,_tmpStipend,_tmpType,_tmpSource,_tmpBannerUrl,_tmpMatchNote,_tmpMatchedProject,_tmpRecruiterEmail,_tmpStatus,_tmpReferralAsked,_tmpEmailSubject,_tmpEmailBody,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item_1);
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

  @Override
  public Object getAll(final int limit, final int offset,
      final Continuation<? super List<JobEntity>> $completion) {
    final String _sql = "SELECT * FROM jobs ORDER BY createdAt DESC LIMIT ? OFFSET ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, limit);
    _argIndex = 2;
    _statement.bindLong(_argIndex, offset);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<JobEntity>>() {
      @Override
      @NonNull
      public List<JobEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUrlHash = CursorUtil.getColumnIndexOrThrow(_cursor, "urlHash");
          final int _cursorIndexOfInitial = CursorUtil.getColumnIndexOrThrow(_cursor, "initial");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCompany = CursorUtil.getColumnIndexOrThrow(_cursor, "company");
          final int _cursorIndexOfCity = CursorUtil.getColumnIndexOrThrow(_cursor, "city");
          final int _cursorIndexOfStipend = CursorUtil.getColumnIndexOrThrow(_cursor, "stipend");
          final int _cursorIndexOfType = CursorUtil.getColumnIndexOrThrow(_cursor, "type");
          final int _cursorIndexOfSource = CursorUtil.getColumnIndexOrThrow(_cursor, "source");
          final int _cursorIndexOfBannerUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "bannerUrl");
          final int _cursorIndexOfMatchNote = CursorUtil.getColumnIndexOrThrow(_cursor, "matchNote");
          final int _cursorIndexOfMatchedProject = CursorUtil.getColumnIndexOrThrow(_cursor, "matchedProject");
          final int _cursorIndexOfRecruiterEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "recruiterEmail");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfReferralAsked = CursorUtil.getColumnIndexOrThrow(_cursor, "referralAsked");
          final int _cursorIndexOfEmailSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "emailSubject");
          final int _cursorIndexOfEmailBody = CursorUtil.getColumnIndexOrThrow(_cursor, "emailBody");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<JobEntity> _result = new ArrayList<JobEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final JobEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUrlHash;
            if (_cursor.isNull(_cursorIndexOfUrlHash)) {
              _tmpUrlHash = null;
            } else {
              _tmpUrlHash = _cursor.getString(_cursorIndexOfUrlHash);
            }
            final String _tmpInitial;
            if (_cursor.isNull(_cursorIndexOfInitial)) {
              _tmpInitial = null;
            } else {
              _tmpInitial = _cursor.getString(_cursorIndexOfInitial);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final String _tmpCompany;
            if (_cursor.isNull(_cursorIndexOfCompany)) {
              _tmpCompany = null;
            } else {
              _tmpCompany = _cursor.getString(_cursorIndexOfCompany);
            }
            final String _tmpCity;
            if (_cursor.isNull(_cursorIndexOfCity)) {
              _tmpCity = null;
            } else {
              _tmpCity = _cursor.getString(_cursorIndexOfCity);
            }
            final String _tmpStipend;
            if (_cursor.isNull(_cursorIndexOfStipend)) {
              _tmpStipend = null;
            } else {
              _tmpStipend = _cursor.getString(_cursorIndexOfStipend);
            }
            final String _tmpType;
            if (_cursor.isNull(_cursorIndexOfType)) {
              _tmpType = null;
            } else {
              _tmpType = _cursor.getString(_cursorIndexOfType);
            }
            final String _tmpSource;
            if (_cursor.isNull(_cursorIndexOfSource)) {
              _tmpSource = null;
            } else {
              _tmpSource = _cursor.getString(_cursorIndexOfSource);
            }
            final String _tmpBannerUrl;
            if (_cursor.isNull(_cursorIndexOfBannerUrl)) {
              _tmpBannerUrl = null;
            } else {
              _tmpBannerUrl = _cursor.getString(_cursorIndexOfBannerUrl);
            }
            final String _tmpMatchNote;
            if (_cursor.isNull(_cursorIndexOfMatchNote)) {
              _tmpMatchNote = null;
            } else {
              _tmpMatchNote = _cursor.getString(_cursorIndexOfMatchNote);
            }
            final String _tmpMatchedProject;
            if (_cursor.isNull(_cursorIndexOfMatchedProject)) {
              _tmpMatchedProject = null;
            } else {
              _tmpMatchedProject = _cursor.getString(_cursorIndexOfMatchedProject);
            }
            final String _tmpRecruiterEmail;
            if (_cursor.isNull(_cursorIndexOfRecruiterEmail)) {
              _tmpRecruiterEmail = null;
            } else {
              _tmpRecruiterEmail = _cursor.getString(_cursorIndexOfRecruiterEmail);
            }
            final String _tmpStatus;
            if (_cursor.isNull(_cursorIndexOfStatus)) {
              _tmpStatus = null;
            } else {
              _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            }
            final boolean _tmpReferralAsked;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfReferralAsked);
            _tmpReferralAsked = _tmp != 0;
            final String _tmpEmailSubject;
            if (_cursor.isNull(_cursorIndexOfEmailSubject)) {
              _tmpEmailSubject = null;
            } else {
              _tmpEmailSubject = _cursor.getString(_cursorIndexOfEmailSubject);
            }
            final String _tmpEmailBody;
            if (_cursor.isNull(_cursorIndexOfEmailBody)) {
              _tmpEmailBody = null;
            } else {
              _tmpEmailBody = _cursor.getString(_cursorIndexOfEmailBody);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new JobEntity(_tmpId,_tmpUrlHash,_tmpInitial,_tmpTitle,_tmpCompany,_tmpCity,_tmpStipend,_tmpType,_tmpSource,_tmpBannerUrl,_tmpMatchNote,_tmpMatchedProject,_tmpRecruiterEmail,_tmpStatus,_tmpReferralAsked,_tmpEmailSubject,_tmpEmailBody,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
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
  public Object countByStatus(final String status,
      final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM jobs WHERE status = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    if (status == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, status);
    }
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final Integer _tmp;
            if (_cursor.isNull(0)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getInt(0);
            }
            _result = _tmp;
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
