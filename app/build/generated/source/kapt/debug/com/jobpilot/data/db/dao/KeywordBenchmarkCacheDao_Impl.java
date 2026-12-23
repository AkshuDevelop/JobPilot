package com.jobpilot.data.db.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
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
public final class KeywordBenchmarkCacheDao_Impl implements KeywordBenchmarkCacheDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<KeywordBenchmarkCacheEntity> __insertionAdapterOfKeywordBenchmarkCacheEntity;

  private final SharedSQLiteStatement __preparedStmtOfCleanupExpired;

  private final SharedSQLiteStatement __preparedStmtOfDeleteByKey;

  public KeywordBenchmarkCacheDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfKeywordBenchmarkCacheEntity = new EntityInsertionAdapter<KeywordBenchmarkCacheEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `keyword_benchmark_cache` (`cacheKey`,`roleFamily`,`targetJdHash`,`benchmarkJson`,`createdAt`,`expiresAt`) VALUES (?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final KeywordBenchmarkCacheEntity entity) {
        if (entity.getCacheKey() == null) {
          statement.bindNull(1);
        } else {
          statement.bindString(1, entity.getCacheKey());
        }
        if (entity.getRoleFamily() == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, entity.getRoleFamily());
        }
        if (entity.getTargetJdHash() == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.getTargetJdHash());
        }
        if (entity.getBenchmarkJson() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getBenchmarkJson());
        }
        statement.bindLong(5, entity.getCreatedAt());
        statement.bindLong(6, entity.getExpiresAt());
      }
    };
    this.__preparedStmtOfCleanupExpired = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM keyword_benchmark_cache WHERE expiresAt <= ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteByKey = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM keyword_benchmark_cache WHERE cacheKey = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final KeywordBenchmarkCacheEntity entity,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfKeywordBenchmarkCacheEntity.insert(entity);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object cleanupExpired(final long now, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfCleanupExpired.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, now);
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
          __preparedStmtOfCleanupExpired.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteByKey(final String key, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteByKey.acquire();
        int _argIndex = 1;
        if (key == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindString(_argIndex, key);
        }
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
          __preparedStmtOfDeleteByKey.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object getByKey(final String key,
      final Continuation<? super KeywordBenchmarkCacheEntity> $completion) {
    final String _sql = "SELECT * FROM keyword_benchmark_cache WHERE cacheKey = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    if (key == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, key);
    }
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<KeywordBenchmarkCacheEntity>() {
      @Override
      @Nullable
      public KeywordBenchmarkCacheEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfCacheKey = CursorUtil.getColumnIndexOrThrow(_cursor, "cacheKey");
          final int _cursorIndexOfRoleFamily = CursorUtil.getColumnIndexOrThrow(_cursor, "roleFamily");
          final int _cursorIndexOfTargetJdHash = CursorUtil.getColumnIndexOrThrow(_cursor, "targetJdHash");
          final int _cursorIndexOfBenchmarkJson = CursorUtil.getColumnIndexOrThrow(_cursor, "benchmarkJson");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfExpiresAt = CursorUtil.getColumnIndexOrThrow(_cursor, "expiresAt");
          final KeywordBenchmarkCacheEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpCacheKey;
            if (_cursor.isNull(_cursorIndexOfCacheKey)) {
              _tmpCacheKey = null;
            } else {
              _tmpCacheKey = _cursor.getString(_cursorIndexOfCacheKey);
            }
            final String _tmpRoleFamily;
            if (_cursor.isNull(_cursorIndexOfRoleFamily)) {
              _tmpRoleFamily = null;
            } else {
              _tmpRoleFamily = _cursor.getString(_cursorIndexOfRoleFamily);
            }
            final String _tmpTargetJdHash;
            if (_cursor.isNull(_cursorIndexOfTargetJdHash)) {
              _tmpTargetJdHash = null;
            } else {
              _tmpTargetJdHash = _cursor.getString(_cursorIndexOfTargetJdHash);
            }
            final String _tmpBenchmarkJson;
            if (_cursor.isNull(_cursorIndexOfBenchmarkJson)) {
              _tmpBenchmarkJson = null;
            } else {
              _tmpBenchmarkJson = _cursor.getString(_cursorIndexOfBenchmarkJson);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpExpiresAt;
            _tmpExpiresAt = _cursor.getLong(_cursorIndexOfExpiresAt);
            _result = new KeywordBenchmarkCacheEntity(_tmpCacheKey,_tmpRoleFamily,_tmpTargetJdHash,_tmpBenchmarkJson,_tmpCreatedAt,_tmpExpiresAt);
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
  public Flow<List<KeywordBenchmarkCacheEntity>> getValidByRoleFamily(final String roleFamily,
      final long now) {
    final String _sql = "SELECT * FROM keyword_benchmark_cache WHERE roleFamily = ? AND expiresAt > ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    if (roleFamily == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, roleFamily);
    }
    _argIndex = 2;
    _statement.bindLong(_argIndex, now);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"keyword_benchmark_cache"}, new Callable<List<KeywordBenchmarkCacheEntity>>() {
      @Override
      @NonNull
      public List<KeywordBenchmarkCacheEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfCacheKey = CursorUtil.getColumnIndexOrThrow(_cursor, "cacheKey");
          final int _cursorIndexOfRoleFamily = CursorUtil.getColumnIndexOrThrow(_cursor, "roleFamily");
          final int _cursorIndexOfTargetJdHash = CursorUtil.getColumnIndexOrThrow(_cursor, "targetJdHash");
          final int _cursorIndexOfBenchmarkJson = CursorUtil.getColumnIndexOrThrow(_cursor, "benchmarkJson");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfExpiresAt = CursorUtil.getColumnIndexOrThrow(_cursor, "expiresAt");
          final List<KeywordBenchmarkCacheEntity> _result = new ArrayList<KeywordBenchmarkCacheEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final KeywordBenchmarkCacheEntity _item;
            final String _tmpCacheKey;
            if (_cursor.isNull(_cursorIndexOfCacheKey)) {
              _tmpCacheKey = null;
            } else {
              _tmpCacheKey = _cursor.getString(_cursorIndexOfCacheKey);
            }
            final String _tmpRoleFamily;
            if (_cursor.isNull(_cursorIndexOfRoleFamily)) {
              _tmpRoleFamily = null;
            } else {
              _tmpRoleFamily = _cursor.getString(_cursorIndexOfRoleFamily);
            }
            final String _tmpTargetJdHash;
            if (_cursor.isNull(_cursorIndexOfTargetJdHash)) {
              _tmpTargetJdHash = null;
            } else {
              _tmpTargetJdHash = _cursor.getString(_cursorIndexOfTargetJdHash);
            }
            final String _tmpBenchmarkJson;
            if (_cursor.isNull(_cursorIndexOfBenchmarkJson)) {
              _tmpBenchmarkJson = null;
            } else {
              _tmpBenchmarkJson = _cursor.getString(_cursorIndexOfBenchmarkJson);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpExpiresAt;
            _tmpExpiresAt = _cursor.getLong(_cursorIndexOfExpiresAt);
            _item = new KeywordBenchmarkCacheEntity(_tmpCacheKey,_tmpRoleFamily,_tmpTargetJdHash,_tmpBenchmarkJson,_tmpCreatedAt,_tmpExpiresAt);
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
