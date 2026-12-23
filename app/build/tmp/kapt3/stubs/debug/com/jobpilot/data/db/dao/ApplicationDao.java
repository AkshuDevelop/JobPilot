package com.jobpilot.data.db.dao;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u00002\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\t\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0018\u0002\n\u0002\u0010 \n\u0002\b\f\bg\u0018\u00002\u00020\u0001J\u001e\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u0007H\u00a7@\u00a2\u0006\u0002\u0010\bJ\u0018\u0010\t\u001a\u0004\u0018\u00010\n2\u0006\u0010\u000b\u001a\u00020\u0007H\u00a7@\u00a2\u0006\u0002\u0010\fJ\u0018\u0010\r\u001a\u0004\u0018\u00010\n2\u0006\u0010\u000e\u001a\u00020\u0007H\u00a7@\u00a2\u0006\u0002\u0010\fJ\u001c\u0010\u000f\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\n0\u00110\u00102\u0006\u0010\u0004\u001a\u00020\u0005H\'J\u0016\u0010\u0012\u001a\u00020\u00072\u0006\u0010\u0013\u001a\u00020\nH\u00a7@\u00a2\u0006\u0002\u0010\u0014J\u0016\u0010\u0015\u001a\u00020\u00032\u0006\u0010\u0013\u001a\u00020\nH\u00a7@\u00a2\u0006\u0002\u0010\u0014J.\u0010\u0016\u001a\u00020\u00032\u0006\u0010\u000e\u001a\u00020\u00072\u0006\u0010\u0017\u001a\u00020\u00052\u0006\u0010\u0018\u001a\u00020\u00072\u0006\u0010\u0019\u001a\u00020\u0007H\u00a7@\u00a2\u0006\u0002\u0010\u001aJ&\u0010\u001b\u001a\u00020\u00032\u0006\u0010\u000e\u001a\u00020\u00072\u0006\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0019\u001a\u00020\u0007H\u00a7@\u00a2\u0006\u0002\u0010\u001c\u00a8\u0006\u001d"}, d2 = {"Lcom/jobpilot/data/db/dao/ApplicationDao;", "", "countSentToday", "", "segment", "", "startOfDay", "", "(Ljava/lang/String;JLkotlin/coroutines/Continuation;)Ljava/lang/Object;", "getById", "Lcom/jobpilot/data/db/entities/ApplicationEntity;", "id", "(JLkotlin/coroutines/Continuation;)Ljava/lang/Object;", "getByJobId", "jobId", "getBySegment", "Lkotlinx/coroutines/flow/Flow;", "", "insert", "application", "(Lcom/jobpilot/data/db/entities/ApplicationEntity;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "update", "updateDeliveryStatus", "status", "sentAt", "updatedAt", "(JLjava/lang/String;JJLkotlin/coroutines/Continuation;)Ljava/lang/Object;", "updateSegment", "(JLjava/lang/String;JLkotlin/coroutines/Continuation;)Ljava/lang/Object;", "app_debug"})
@androidx.room.Dao
public abstract interface ApplicationDao {
    
    @androidx.room.Insert(onConflict = 1)
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object insert(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.ApplicationEntity application, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Long> $completion);
    
    @androidx.room.Update
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object update(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.ApplicationEntity application, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
    
    @androidx.room.Query(value = "SELECT * FROM applications WHERE jobId = :jobId")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object getByJobId(long jobId, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super com.jobpilot.data.db.entities.ApplicationEntity> $completion);
    
    @androidx.room.Query(value = "SELECT * FROM applications WHERE id = :id")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object getById(long id, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super com.jobpilot.data.db.entities.ApplicationEntity> $completion);
    
    @androidx.room.Query(value = "SELECT * FROM applications WHERE segment = :segment")
    @org.jetbrains.annotations.NotNull
    public abstract kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.data.db.entities.ApplicationEntity>> getBySegment(@org.jetbrains.annotations.NotNull
    java.lang.String segment);
    
    @androidx.room.Query(value = "UPDATE applications SET segment = :segment, updatedAt = :updatedAt WHERE jobId = :jobId")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object updateSegment(long jobId, @org.jetbrains.annotations.NotNull
    java.lang.String segment, long updatedAt, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
    
    @androidx.room.Query(value = "UPDATE applications SET deliveryStatus = :status, sentAt = :sentAt, updatedAt = :updatedAt WHERE jobId = :jobId")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object updateDeliveryStatus(long jobId, @org.jetbrains.annotations.NotNull
    java.lang.String status, long sentAt, long updatedAt, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
    
    @androidx.room.Query(value = "SELECT COUNT(*) FROM applications WHERE segment = :segment AND sentAt >= :startOfDay")
    @org.jetbrains.annotations.Nullable
    public abstract java.lang.Object countSentToday(@org.jetbrains.annotations.NotNull
    java.lang.String segment, long startOfDay, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super java.lang.Integer> $completion);
}