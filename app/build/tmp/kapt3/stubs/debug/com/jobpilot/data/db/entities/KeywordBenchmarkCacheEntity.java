package com.jobpilot.data.db.entities;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0004\n\u0002\u0010\t\n\u0002\b\u0012\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0004\b\u0087\b\u0018\u0000 !2\u00020\u0001:\u0001!B9\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u0012\u0006\u0010\u0005\u001a\u00020\u0003\u0012\u0006\u0010\u0006\u001a\u00020\u0003\u0012\b\b\u0002\u0010\u0007\u001a\u00020\b\u0012\b\b\u0002\u0010\t\u001a\u00020\b\u00a2\u0006\u0002\u0010\nJ\t\u0010\u0013\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0014\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0015\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0016\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0017\u001a\u00020\bH\u00c6\u0003J\t\u0010\u0018\u001a\u00020\bH\u00c6\u0003JE\u0010\u0019\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00032\b\b\u0002\u0010\u0006\u001a\u00020\u00032\b\b\u0002\u0010\u0007\u001a\u00020\b2\b\b\u0002\u0010\t\u001a\u00020\bH\u00c6\u0001J\u0013\u0010\u001a\u001a\u00020\u001b2\b\u0010\u001c\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u001d\u001a\u00020\u001eH\u00d6\u0001J\u0006\u0010\u001f\u001a\u00020\u001bJ\t\u0010 \u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\u0006\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\fR\u0016\u0010\u0002\u001a\u00020\u00038\u0006X\u0087\u0004\u00a2\u0006\b\n\u0000\u001a\u0004\b\r\u0010\fR\u0011\u0010\u0007\u001a\u00020\b\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\u000fR\u0011\u0010\t\u001a\u00020\b\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0010\u0010\u000fR\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0011\u0010\fR\u0011\u0010\u0005\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\f\u00a8\u0006\""}, d2 = {"Lcom/jobpilot/data/db/entities/KeywordBenchmarkCacheEntity;", "", "cacheKey", "", "roleFamily", "targetJdHash", "benchmarkJson", "createdAt", "", "expiresAt", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;JJ)V", "getBenchmarkJson", "()Ljava/lang/String;", "getCacheKey", "getCreatedAt", "()J", "getExpiresAt", "getRoleFamily", "getTargetJdHash", "component1", "component2", "component3", "component4", "component5", "component6", "copy", "equals", "", "other", "hashCode", "", "isExpired", "toString", "Companion", "app_debug"})
@androidx.room.Entity(tableName = "keyword_benchmark_cache")
public final class KeywordBenchmarkCacheEntity {
    @androidx.room.PrimaryKey
    @org.jetbrains.annotations.NotNull
    private final java.lang.String cacheKey = null;
    @org.jetbrains.annotations.NotNull
    private final java.lang.String roleFamily = null;
    @org.jetbrains.annotations.NotNull
    private final java.lang.String targetJdHash = null;
    @org.jetbrains.annotations.NotNull
    private final java.lang.String benchmarkJson = null;
    private final long createdAt = 0L;
    private final long expiresAt = 0L;
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String TABLE_NAME = "keyword_benchmark_cache";
    public static final int TTL_DAYS = 7;
    @org.jetbrains.annotations.NotNull
    public static final com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity.Companion Companion = null;
    
    public KeywordBenchmarkCacheEntity(@org.jetbrains.annotations.NotNull
    java.lang.String cacheKey, @org.jetbrains.annotations.NotNull
    java.lang.String roleFamily, @org.jetbrains.annotations.NotNull
    java.lang.String targetJdHash, @org.jetbrains.annotations.NotNull
    java.lang.String benchmarkJson, long createdAt, long expiresAt) {
        super();
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.lang.String getCacheKey() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.lang.String getRoleFamily() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.lang.String getTargetJdHash() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.lang.String getBenchmarkJson() {
        return null;
    }
    
    public final long getCreatedAt() {
        return 0L;
    }
    
    public final long getExpiresAt() {
        return 0L;
    }
    
    public final boolean isExpired() {
        return false;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.lang.String component1() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.lang.String component2() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.lang.String component3() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.lang.String component4() {
        return null;
    }
    
    public final long component5() {
        return 0L;
    }
    
    public final long component6() {
        return 0L;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity copy(@org.jetbrains.annotations.NotNull
    java.lang.String cacheKey, @org.jetbrains.annotations.NotNull
    java.lang.String roleFamily, @org.jetbrains.annotations.NotNull
    java.lang.String targetJdHash, @org.jetbrains.annotations.NotNull
    java.lang.String benchmarkJson, long createdAt, long expiresAt) {
        return null;
    }
    
    @java.lang.Override
    public boolean equals(@org.jetbrains.annotations.Nullable
    java.lang.Object other) {
        return false;
    }
    
    @java.lang.Override
    public int hashCode() {
        return 0;
    }
    
    @java.lang.Override
    @org.jetbrains.annotations.NotNull
    public java.lang.String toString() {
        return null;
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\u001a\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\b\n\u0002\b\u0004\b\u0086\u0003\u0018\u00002\u00020\u0001B\u0007\b\u0002\u00a2\u0006\u0002\u0010\u0002J\u0016\u0010\u0007\u001a\u00020\u00042\u0006\u0010\b\u001a\u00020\u00042\u0006\u0010\t\u001a\u00020\u0004R\u000e\u0010\u0003\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0005\u001a\u00020\u0006X\u0086T\u00a2\u0006\u0002\n\u0000\u00a8\u0006\n"}, d2 = {"Lcom/jobpilot/data/db/entities/KeywordBenchmarkCacheEntity$Companion;", "", "()V", "TABLE_NAME", "", "TTL_DAYS", "", "generateCacheKey", "roleFamily", "targetJdHash", "app_debug"})
    public static final class Companion {
        
        private Companion() {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String generateCacheKey(@org.jetbrains.annotations.NotNull
        java.lang.String roleFamily, @org.jetbrains.annotations.NotNull
        java.lang.String targetJdHash) {
            return null;
        }
    }
}