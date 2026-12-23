package com.jobpilot.automation.benchmarker;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\u001e\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\u0002\n\u0002\b\u0002\bf\u0018\u00002\u00020\u0001J\u0012\u0010\u0002\u001a\u0004\u0018\u00010\u00032\u0006\u0010\u0004\u001a\u00020\u0005H&J\u0010\u0010\u0006\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\u0003H&\u00a8\u0006\t"}, d2 = {"Lcom/jobpilot/automation/benchmarker/KeywordBenchmarkCacheDao;", "", "getByKey", "Lcom/jobpilot/data/db/entities/KeywordBenchmarkCacheEntity;", "key", "", "insert", "", "entity", "app_debug"})
public abstract interface KeywordBenchmarkCacheDao {
    
    @org.jetbrains.annotations.Nullable
    public abstract com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity getByKey(@org.jetbrains.annotations.NotNull
    java.lang.String key);
    
    public abstract void insert(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity entity);
}