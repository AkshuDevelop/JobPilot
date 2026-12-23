package com.jobpilot.data.db.dao;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000D\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0003\n\u0002\u0010\t\n\u0002\b\u0002\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0018\u0002\n\u0002\b\b\n\u0002\u0010\u0002\n\u0002\b\u0005\n\u0002\u0010\u000b\n\u0002\b\u0005\bg\u0018\u00002\u00020\u0001J\u0016\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u0005H\u00a7@\u00a2\u0006\u0002\u0010\u0006J\u0016\u0010\u0007\u001a\u00020\u00032\u0006\u0010\b\u001a\u00020\tH\u00a7@\u00a2\u0006\u0002\u0010\nJ$\u0010\u000b\u001a\b\u0012\u0004\u0012\u00020\r0\f2\u0006\u0010\u000e\u001a\u00020\u00032\u0006\u0010\u000f\u001a\u00020\u0003H\u00a7@\u00a2\u0006\u0002\u0010\u0010J\u0018\u0010\u0011\u001a\u0004\u0018\u00010\r2\u0006\u0010\b\u001a\u00020\tH\u00a7@\u00a2\u0006\u0002\u0010\nJ\u001c\u0010\u0012\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\r0\f0\u00132\u0006\u0010\u0004\u001a\u00020\u0005H\'J\"\u0010\u0014\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\r0\f0\u00132\f\u0010\u0015\u001a\b\u0012\u0004\u0012\u00020\u00050\fH\'J\u0018\u0010\u0016\u001a\u0004\u0018\u00010\r2\u0006\u0010\u0017\u001a\u00020\u0005H\u00a7@\u00a2\u0006\u0002\u0010\u0006J\u0016\u0010\u0018\u001a\u00020\t2\u0006\u0010\u0019\u001a\u00020\rH\u00a7@\u00a2\u0006\u0002\u0010\u001aJ\u001c\u0010\u001b\u001a\u00020\u001c2\f\u0010\u001d\u001a\b\u0012\u0004\u0012\u00020\r0\fH\u00a7@\u00a2\u0006\u0002\u0010\u001eJ\u0016\u0010\u001f\u001a\u00020\u00032\u0006\u0010\u0019\u001a\u00020\rH\u00a7@\u00a2\u0006\u0002\u0010\u001aJ&\u0010 \u001a\u00020\u00032\u0006\u0010\b\u001a\u00020\t2\u0006\u0010!\u001a\u00020\"2\u0006\u0010#\u001a\u00020\tH\u00a7@\u00a2\u0006\u0002\u0010$J&\u0010%\u001a\u00020\u00032\u0006\u0010\b\u001a\u00020\t2\u0006\u0010\u0004\u001a\u00020\u00052\u0006\u0010#\u001a\u00020\tH\u00a7@\u00a2\u0006\u0002\u0010&\u00a8\u0006\'"}, d2 = {"Lcom/jobpilot/data/db/dao/JobDao;", "", "countByStatus", "", "status", "", "(Ljava/lang/String;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "deleteById", "id", "", "(JLkotlin/coroutines/Continuation;)Ljava/lang/Object;", "getAll", "", "Lcom/jobpilot/data/db/entities/JobEntity;", "limit", "offset", "(IILkotlin/coroutines/Continuation;)Ljava/lang/Object;", "getById", "getByStatus", "Lkotlinx/coroutines/flow/Flow;", "getByStatuses", "statuses", "getByUrlHash", "urlHash", "insert", "job", "(Lcom/jobpilot/data/db/entities/JobEntity;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "insertAll", "", "jobs", "(Ljava/util/List;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "update", "updateReferralAsked", "asked", "", "updatedAt", "(JZJLkotlin/coroutines/Continuation;)Ljava/lang/Object;", "updateStatus", "(JLjava/lang/String;JLkotlin/coroutines/Continuation;)Ljava/lang/Object;", "app_debug"})
@androidx.room.Dao
public abstract interface JobDao {
    
    @androidx.room.Insert(onConflict = 1)
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object insert(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.JobEntity job, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Long> $completion);
    
    @androidx.room.Insert(onConflict = 1)
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object insertAll(@org.jetbrains.annotations.NotNull
    java.util.List<com.jobpilot.data.db.entities.JobEntity> jobs, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion);
    
    @androidx.room.Update
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object update(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.JobEntity job, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
    
    @androidx.room.Query(value = "SELECT * FROM jobs WHERE id = :id")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object getById(long id, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super com.jobpilot.data.db.entities.JobEntity> $completion);
    
    @androidx.room.Query(value = "SELECT * FROM jobs WHERE urlHash = :urlHash")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object getByUrlHash(@org.jetbrains.annotations.NotNull
    java.lang.String urlHash, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super com.jobpilot.data.db.entities.JobEntity> $completion);
    
    @androidx.room.Query(value = "SELECT * FROM jobs WHERE status = :status ORDER BY createdAt DESC")
    @org.jetbrains.annotations.NotNull
    public abstract kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.data.db.entities.JobEntity>> getByStatus(@org.jetbrains.annotations.NotNull
    java.lang.String status);
    
    @androidx.room.Query(value = "SELECT * FROM jobs WHERE status IN (:statuses) ORDER BY createdAt DESC")
    @org.jetbrains.annotations.NotNull
    public abstract kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.data.db.entities.JobEntity>> getByStatuses(@org.jetbrains.annotations.NotNull
    java.util.List<java.lang.String> statuses);
    
    @androidx.room.Query(value = "SELECT * FROM jobs ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object getAll(int limit, int offset, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.util.List<com.jobpilot.data.db.entities.JobEntity>> $completion);
    
    @androidx.room.Query(value = "UPDATE jobs SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object updateStatus(long id, @org.jetbrains.annotations.NotNull
    java.lang.String status, long updatedAt, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
    
    @androidx.room.Query(value = "UPDATE jobs SET referralAsked = :asked, updatedAt = :updatedAt WHERE id = :id")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object updateReferralAsked(long id, boolean asked, long updatedAt, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
    
    @androidx.room.Query(value = "DELETE FROM jobs WHERE id = :id")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object deleteById(long id, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
    
    @androidx.room.Query(value = "SELECT COUNT(*) FROM jobs WHERE status = :status")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object countByStatus(@org.jetbrains.annotations.NotNull
    java.lang.String status, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
}