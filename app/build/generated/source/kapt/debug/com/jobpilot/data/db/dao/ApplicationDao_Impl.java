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
import com.jobpilot.data.db.entities.ApplicationEntity;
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
public final class ApplicationDao_Impl implements ApplicationDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<ApplicationEntity> __insertionAdapterOfApplicationEntity;

  private final EntityDeletionOrUpdateAdapter<ApplicationEntity> __updateAdapterOfApplicationEntity;

  private final SharedSQLiteStatement __preparedStmtOfUpdateSegment;

  private final SharedSQLiteStatement __preparedStmtOfUpdateDeliveryStatus;

  public ApplicationDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfApplicationEntity = new EntityInsertionAdapter<ApplicationEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `applications` (`id`,`jobId`,`segment`,`subject`,`body`,`sentAt`,`deliveryStatus`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final ApplicationEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getJobId());
        if (entity.getSegment() == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.getSegment());
        }
        if (entity.getSubject() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getSubject());
        }
        if (entity.getBody() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getBody());
        }
        statement.bindLong(6, entity.getSentAt());
        if (entity.getDeliveryStatus() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getDeliveryStatus());
        }
        statement.bindLong(8, entity.getUpdatedAt());
      }
    };
    this.__updateAdapterOfApplicationEntity = new EntityDeletionOrUpdateAdapter<ApplicationEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `applications` SET `id` = ?,`jobId` = ?,`segment` = ?,`subject` = ?,`body` = ?,`sentAt` = ?,`deliveryStatus` = ?,`updatedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final ApplicationEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getJobId());
        if (entity.getSegment() == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.getSegment());
        }
        if (entity.getSubject() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getSubject());
        }
        if (entity.getBody() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getBody());
        }
        statement.bindLong(6, entity.getSentAt());
        if (entity.getDeliveryStatus() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getDeliveryStatus());
        }
        statement.bindLong(8, entity.getUpdatedAt());
        statement.bindLong(9, entity.getId());
      }
    };
    this.__preparedStmtOfUpdateSegment = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE applications SET segment = ?, updatedAt = ? WHERE jobId = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateDeliveryStatus = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE applications SET deliveryStatus = ?, sentAt = ?, updatedAt = ? WHERE jobId = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final ApplicationEntity application,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfApplicationEntity.insertAndReturnId(application);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final ApplicationEntity application,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        int _total = 0;
        __db.beginTransaction();
        try {
          _total += __updateAdapterOfApplicationEntity.handle(application);
          __db.setTransactionSuccessful();
          return _total;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateSegment(final long jobId, final String segment, final long updatedAt,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateSegment.acquire();
        int _argIndex = 1;
        if (segment == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindString(_argIndex, segment);
        }
        _argIndex = 2;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, jobId);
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
          __preparedStmtOfUpdateSegment.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateDeliveryStatus(final long jobId, final String status, final long sentAt,
      final long updatedAt, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateDeliveryStatus.acquire();
        int _argIndex = 1;
        if (status == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindString(_argIndex, status);
        }
        _argIndex = 2;
        _stmt.bindLong(_argIndex, sentAt);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 4;
        _stmt.bindLong(_argIndex, jobId);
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
          __preparedStmtOfUpdateDeliveryStatus.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object getByJobId(final long jobId,
      final Continuation<? super ApplicationEntity> $completion) {
    final String _sql = "SELECT * FROM applications WHERE jobId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, jobId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<ApplicationEntity>() {
      @Override
      @Nullable
      public ApplicationEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfJobId = CursorUtil.getColumnIndexOrThrow(_cursor, "jobId");
          final int _cursorIndexOfSegment = CursorUtil.getColumnIndexOrThrow(_cursor, "segment");
          final int _cursorIndexOfSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "subject");
          final int _cursorIndexOfBody = CursorUtil.getColumnIndexOrThrow(_cursor, "body");
          final int _cursorIndexOfSentAt = CursorUtil.getColumnIndexOrThrow(_cursor, "sentAt");
          final int _cursorIndexOfDeliveryStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "deliveryStatus");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final ApplicationEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpJobId;
            _tmpJobId = _cursor.getLong(_cursorIndexOfJobId);
            final String _tmpSegment;
            if (_cursor.isNull(_cursorIndexOfSegment)) {
              _tmpSegment = null;
            } else {
              _tmpSegment = _cursor.getString(_cursorIndexOfSegment);
            }
            final String _tmpSubject;
            if (_cursor.isNull(_cursorIndexOfSubject)) {
              _tmpSubject = null;
            } else {
              _tmpSubject = _cursor.getString(_cursorIndexOfSubject);
            }
            final String _tmpBody;
            if (_cursor.isNull(_cursorIndexOfBody)) {
              _tmpBody = null;
            } else {
              _tmpBody = _cursor.getString(_cursorIndexOfBody);
            }
            final long _tmpSentAt;
            _tmpSentAt = _cursor.getLong(_cursorIndexOfSentAt);
            final String _tmpDeliveryStatus;
            if (_cursor.isNull(_cursorIndexOfDeliveryStatus)) {
              _tmpDeliveryStatus = null;
            } else {
              _tmpDeliveryStatus = _cursor.getString(_cursorIndexOfDeliveryStatus);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new ApplicationEntity(_tmpId,_tmpJobId,_tmpSegment,_tmpSubject,_tmpBody,_tmpSentAt,_tmpDeliveryStatus,_tmpUpdatedAt);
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
  public Object getById(final long id, final Continuation<? super ApplicationEntity> $completion) {
    final String _sql = "SELECT * FROM applications WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<ApplicationEntity>() {
      @Override
      @Nullable
      public ApplicationEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfJobId = CursorUtil.getColumnIndexOrThrow(_cursor, "jobId");
          final int _cursorIndexOfSegment = CursorUtil.getColumnIndexOrThrow(_cursor, "segment");
          final int _cursorIndexOfSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "subject");
          final int _cursorIndexOfBody = CursorUtil.getColumnIndexOrThrow(_cursor, "body");
          final int _cursorIndexOfSentAt = CursorUtil.getColumnIndexOrThrow(_cursor, "sentAt");
          final int _cursorIndexOfDeliveryStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "deliveryStatus");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final ApplicationEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpJobId;
            _tmpJobId = _cursor.getLong(_cursorIndexOfJobId);
            final String _tmpSegment;
            if (_cursor.isNull(_cursorIndexOfSegment)) {
              _tmpSegment = null;
            } else {
              _tmpSegment = _cursor.getString(_cursorIndexOfSegment);
            }
            final String _tmpSubject;
            if (_cursor.isNull(_cursorIndexOfSubject)) {
              _tmpSubject = null;
            } else {
              _tmpSubject = _cursor.getString(_cursorIndexOfSubject);
            }
            final String _tmpBody;
            if (_cursor.isNull(_cursorIndexOfBody)) {
              _tmpBody = null;
            } else {
              _tmpBody = _cursor.getString(_cursorIndexOfBody);
            }
            final long _tmpSentAt;
            _tmpSentAt = _cursor.getLong(_cursorIndexOfSentAt);
            final String _tmpDeliveryStatus;
            if (_cursor.isNull(_cursorIndexOfDeliveryStatus)) {
              _tmpDeliveryStatus = null;
            } else {
              _tmpDeliveryStatus = _cursor.getString(_cursorIndexOfDeliveryStatus);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new ApplicationEntity(_tmpId,_tmpJobId,_tmpSegment,_tmpSubject,_tmpBody,_tmpSentAt,_tmpDeliveryStatus,_tmpUpdatedAt);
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
  public Flow<List<ApplicationEntity>> getBySegment(final String segment) {
    final String _sql = "SELECT * FROM applications WHERE segment = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    if (segment == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, segment);
    }
    return CoroutinesRoom.createFlow(__db, false, new String[] {"applications"}, new Callable<List<ApplicationEntity>>() {
      @Override
      @NonNull
      public List<ApplicationEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfJobId = CursorUtil.getColumnIndexOrThrow(_cursor, "jobId");
          final int _cursorIndexOfSegment = CursorUtil.getColumnIndexOrThrow(_cursor, "segment");
          final int _cursorIndexOfSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "subject");
          final int _cursorIndexOfBody = CursorUtil.getColumnIndexOrThrow(_cursor, "body");
          final int _cursorIndexOfSentAt = CursorUtil.getColumnIndexOrThrow(_cursor, "sentAt");
          final int _cursorIndexOfDeliveryStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "deliveryStatus");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<ApplicationEntity> _result = new ArrayList<ApplicationEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ApplicationEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpJobId;
            _tmpJobId = _cursor.getLong(_cursorIndexOfJobId);
            final String _tmpSegment;
            if (_cursor.isNull(_cursorIndexOfSegment)) {
              _tmpSegment = null;
            } else {
              _tmpSegment = _cursor.getString(_cursorIndexOfSegment);
            }
            final String _tmpSubject;
            if (_cursor.isNull(_cursorIndexOfSubject)) {
              _tmpSubject = null;
            } else {
              _tmpSubject = _cursor.getString(_cursorIndexOfSubject);
            }
            final String _tmpBody;
            if (_cursor.isNull(_cursorIndexOfBody)) {
              _tmpBody = null;
            } else {
              _tmpBody = _cursor.getString(_cursorIndexOfBody);
            }
            final long _tmpSentAt;
            _tmpSentAt = _cursor.getLong(_cursorIndexOfSentAt);
            final String _tmpDeliveryStatus;
            if (_cursor.isNull(_cursorIndexOfDeliveryStatus)) {
              _tmpDeliveryStatus = null;
            } else {
              _tmpDeliveryStatus = _cursor.getString(_cursorIndexOfDeliveryStatus);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new ApplicationEntity(_tmpId,_tmpJobId,_tmpSegment,_tmpSubject,_tmpBody,_tmpSentAt,_tmpDeliveryStatus,_tmpUpdatedAt);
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
  public Object countSentToday(final String segment, final long startOfDay,
      final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM applications WHERE segment = ? AND sentAt >= ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    if (segment == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, segment);
    }
    _argIndex = 2;
    _statement.bindLong(_argIndex, startOfDay);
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
