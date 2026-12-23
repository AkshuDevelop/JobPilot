package com.jobpilot.data.db.dao;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000:\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0010\t\n\u0002\b\u0003\n\u0002\u0010\u000e\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010 \n\u0002\b\u0002\n\u0002\u0010\u0002\n\u0002\b\u0003\bg\u0018\u00002\u00020\u0001J\u0016\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u0005H\u00a7@\u00a2\u0006\u0002\u0010\u0006J\u0016\u0010\u0007\u001a\u00020\u00032\u0006\u0010\b\u001a\u00020\tH\u00a7@\u00a2\u0006\u0002\u0010\nJ\u0018\u0010\u000b\u001a\u0004\u0018\u00010\f2\u0006\u0010\b\u001a\u00020\tH\u00a7@\u00a2\u0006\u0002\u0010\nJ$\u0010\r\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\f0\u000f0\u000e2\u0006\u0010\u0010\u001a\u00020\t2\u0006\u0010\u0004\u001a\u00020\u0005H\'J\u0016\u0010\u0011\u001a\u00020\u00122\u0006\u0010\u0013\u001a\u00020\fH\u00a7@\u00a2\u0006\u0002\u0010\u0014\u00a8\u0006\u0015"}, d2 = {"Lcom/jobpilot/data/db/dao/KeywordBenchmarkCacheDao;", "", "cleanupExpired", "", "now", "", "(JLkotlin/coroutines/Continuation;)Ljava/lang/Object;", "deleteByKey", "key", "", "(Ljava/lang/String;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "getByKey", "Lcom/jobpilot/data/db/entities/KeywordBenchmarkCacheEntity;", "getValidByRoleFamily", "Lkotlinx/coroutines/flow/Flow;", "", "roleFamily", "insert", "", "entity", "(Lcom/jobpilot/data/db/entities/KeywordBenchmarkCacheEntity;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "app_debug"})
@androidx.room.Dao
public abstract interface KeywordBenchmarkCacheDao {
    
    @androidx.room.Insert(onConflict = 1)
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object insert(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity entity, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion);
    
    @androidx.room.Query(value = "SELECT * FROM keyword_benchmark_cache WHERE cacheKey = :key")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object getByKey(@org.jetbrains.annotations.NotNull
    java.lang.String key, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity> $completion);
    
    @androidx.room.Query(value = "SELECT * FROM keyword_benchmark_cache WHERE roleFamily = :roleFamily AND expiresAt > :now")
    @org.jetbrains.annotations.NotNull
    public abstract kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity>> getValidByRoleFamily(@org.jetbrains.annotations.NotNull
    java.lang.String roleFamily, long now);
    
    @androidx.room.Query(value = "DELETE FROM keyword_benchmark_cache WHERE expiresAt <= :now")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object cleanupExpired(long now, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
    
    @androidx.room.Query(value = "DELETE FROM keyword_benchmark_cache WHERE cacheKey = :key")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object deleteByKey(@org.jetbrains.annotations.NotNull
    java.lang.String key, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
}