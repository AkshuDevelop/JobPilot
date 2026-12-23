package com.jobpilot.automation.benchmarker;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000h\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010$\n\u0002\u0010\u000e\n\u0002\u0010 \n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0007\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0002\b\b\u0018\u00002\u00020\u0001:\u000523456B\u0015\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\u0002\u0010\u0006J\u0018\u0010\u0014\u001a\u00020\t2\u0006\u0010\u0015\u001a\u00020\t2\u0006\u0010\u0016\u001a\u00020\tH\u0002J\u0018\u0010\u0017\u001a\u00020\t2\u0006\u0010\u0018\u001a\u00020\t2\u0006\u0010\u0019\u001a\u00020\tH\u0002J\u001e\u0010\u001a\u001a\u00020\u001b2\u0006\u0010\u0015\u001a\u00020\t2\f\u0010\u001c\u001a\b\u0012\u0004\u0012\u00020\t0\nH\u0002J$\u0010\u001d\u001a\b\u0012\u0004\u0012\u00020\t0\n2\u0006\u0010\u001e\u001a\u00020\t2\f\u0010\u001f\u001a\b\u0012\u0004\u0012\u00020 0\nH\u0002J\u0016\u0010!\u001a\b\u0012\u0004\u0012\u00020\t0\n2\u0006\u0010\u001e\u001a\u00020\tH\u0002J\u0016\u0010\"\u001a\b\u0012\u0004\u0012\u00020\t0\n2\u0006\u0010#\u001a\u00020\tH\u0002J\u0012\u0010$\u001a\u0004\u0018\u00010\t2\u0006\u0010\u0018\u001a\u00020\tH\u0002J\u0016\u0010%\u001a\u00020&2\u0006\u0010\'\u001a\u00020(H\u0086@\u00a2\u0006\u0002\u0010)J\u0010\u0010*\u001a\u00020\t2\u0006\u0010+\u001a\u00020\tH\u0002J\u0016\u0010,\u001a\b\u0012\u0004\u0012\u00020\t0\n2\u0006\u0010-\u001a\u00020\tH\u0002J\u001e\u0010.\u001a\b\u0012\u0004\u0012\u00020/0\n2\u0006\u00100\u001a\u00020\u001b2\u0006\u0010\u0015\u001a\u00020\tH\u0002J\u001e\u00101\u001a\b\u0012\u0004\u0012\u00020\t0\n2\u0006\u0010\u0015\u001a\u00020\t2\u0006\u0010\u0016\u001a\u00020\tH\u0002R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R \u0010\u0007\u001a\u0014\u0012\u0004\u0012\u00020\t\u0012\n\u0012\b\u0012\u0004\u0012\u00020\t0\n0\bX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\fX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\r\u001a\u00020\u000eX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000f\u001a\u00020\u0010X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0011\u001a\u00020\tX\u0082D\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0012\u001a\u00020\u0013X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u00067"}, d2 = {"Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker;", "", "context", "Landroid/content/Context;", "cacheDao", "Lcom/jobpilot/automation/benchmarker/KeywordBenchmarkCacheDao;", "(Landroid/content/Context;Lcom/jobpilot/automation/benchmarker/KeywordBenchmarkCacheDao;)V", "developerSynonymMap", "", "", "", "gson", "Lcom/google/gson/Gson;", "jsonMediaType", "Lokhttp3/MediaType;", "okHttpClient", "Lokhttp3/OkHttpClient;", "serperUrl", "vault", "Lcom/jobpilot/data/prefs/EncryptedPrefsVault;", "buildSearchQuery", "targetJD", "roleFamily", "determineMatchType", "normalizedTerm", "targetJDLower", "extractFourLayers", "Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$ExtractedLayers;", "similarPostings", "extractLayer", "text", "patterns", "Lkotlin/text/Regex;", "extractTitleDialect", "extractTitleKeywords", "jd", "findCanonical", "getBenchmarkedKeywords", "Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$BenchmarkResult;", "request", "Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$BenchmarkRequest;", "(Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$BenchmarkRequest;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "hashString", "input", "parseSerperResults", "json", "rankAndMapKeywords", "Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$RankedKeyword;", "layers", "searchSimilarPostings", "BenchmarkRequest", "BenchmarkResult", "ExtractedLayers", "RankedKeyword", "SynonymMapEntry", "app_debug"})
public final class KeywordBenchmarker {
    @org.jetbrains.annotations.NotNull
    private final android.content.Context context = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.benchmarker.KeywordBenchmarkCacheDao cacheDao = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.prefs.EncryptedPrefsVault vault = null;
    @org.jetbrains.annotations.NotNull
    private final com.google.gson.Gson gson = null;
    @org.jetbrains.annotations.NotNull
    private final okhttp3.OkHttpClient okHttpClient = null;
    @org.jetbrains.annotations.NotNull
    private final okhttp3.MediaType jsonMediaType = null;
    @org.jetbrains.annotations.NotNull
    private final java.lang.String serperUrl = "https://google.serper.dev/search";
    @org.jetbrains.annotations.NotNull
    private final java.util.Map<java.lang.String, java.util.List<java.lang.String>> developerSynonymMap = null;
    
    public KeywordBenchmarker(@org.jetbrains.annotations.NotNull
    android.content.Context context, @org.jetbrains.annotations.NotNull
    com.jobpilot.automation.benchmarker.KeywordBenchmarkCacheDao cacheDao) {
        super();
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object getBenchmarkedKeywords(@org.jetbrains.annotations.NotNull
    com.jobpilot.automation.benchmarker.KeywordBenchmarker.BenchmarkRequest request, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super com.jobpilot.automation.benchmarker.KeywordBenchmarker.BenchmarkResult> $completion) {
        return null;
    }
    
    private final java.util.List<java.lang.String> searchSimilarPostings(java.lang.String targetJD, java.lang.String roleFamily) {
        return null;
    }
    
    private final java.lang.String buildSearchQuery(java.lang.String targetJD, java.lang.String roleFamily) {
        return null;
    }
    
    private final java.util.List<java.lang.String> extractTitleKeywords(java.lang.String jd) {
        return null;
    }
    
    private final java.util.List<java.lang.String> parseSerperResults(java.lang.String json) {
        return null;
    }
    
    private final com.jobpilot.automation.benchmarker.KeywordBenchmarker.ExtractedLayers extractFourLayers(java.lang.String targetJD, java.util.List<java.lang.String> similarPostings) {
        return null;
    }
    
    private final java.util.List<java.lang.String> extractLayer(java.lang.String text, java.util.List<kotlin.text.Regex> patterns) {
        return null;
    }
    
    private final java.util.List<java.lang.String> extractTitleDialect(java.lang.String text) {
        return null;
    }
    
    private final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> rankAndMapKeywords(com.jobpilot.automation.benchmarker.KeywordBenchmarker.ExtractedLayers layers, java.lang.String targetJD) {
        return null;
    }
    
    private final java.lang.String determineMatchType(java.lang.String normalizedTerm, java.lang.String targetJDLower) {
        return null;
    }
    
    private final java.lang.String findCanonical(java.lang.String normalizedTerm) {
        return null;
    }
    
    private final java.lang.String hashString(java.lang.String input) {
        return null;
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\t\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B\u0015\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0005J\t\u0010\t\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\n\u001a\u00020\u0003H\u00c6\u0003J\u001d\u0010\u000b\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u0003H\u00c6\u0001J\u0013\u0010\f\u001a\u00020\r2\b\u0010\u000e\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u000f\u001a\u00020\u0010H\u00d6\u0001J\t\u0010\u0011\u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0006\u0010\u0007R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\b\u0010\u0007\u00a8\u0006\u0012"}, d2 = {"Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$BenchmarkRequest;", "", "targetJD", "", "roleFamily", "(Ljava/lang/String;Ljava/lang/String;)V", "getRoleFamily", "()Ljava/lang/String;", "getTargetJD", "component1", "component2", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class BenchmarkRequest {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String targetJD = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String roleFamily = null;
        
        public BenchmarkRequest(@org.jetbrains.annotations.NotNull
        java.lang.String targetJD, @org.jetbrains.annotations.NotNull
        java.lang.String roleFamily) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getTargetJD() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getRoleFamily() {
            return null;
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
        public final com.jobpilot.automation.benchmarker.KeywordBenchmarker.BenchmarkRequest copy(@org.jetbrains.annotations.NotNull
        java.lang.String targetJD, @org.jetbrains.annotations.NotNull
        java.lang.String roleFamily) {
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
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0012\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0000\b\u0086\b\u0018\u00002\u00020\u0001BK\u0012\f\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u0012\f\u0010\u0005\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u0012\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u0012\f\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u0012\f\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\u0002\u0010\tJ\u000f\u0010\u0010\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u000f\u0010\u0011\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u000f\u0010\u0012\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u000f\u0010\u0013\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u000f\u0010\u0014\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003JY\u0010\u0015\u001a\u00020\u00002\u000e\b\u0002\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u00032\u000e\b\u0002\u0010\u0005\u001a\b\u0012\u0004\u0012\u00020\u00040\u00032\u000e\b\u0002\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00040\u00032\u000e\b\u0002\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00040\u00032\u000e\b\u0002\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0001J\u0013\u0010\u0016\u001a\u00020\u00172\b\u0010\u0018\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0019\u001a\u00020\u001aH\u00d6\u0001J\t\u0010\u001b\u001a\u00020\u001cH\u00d6\u0001R\u0017\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\n\u0010\u000bR\u0017\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\f\u0010\u000bR\u0017\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\r\u0010\u000bR\u0017\u0010\u0005\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\u000bR\u0017\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000f\u0010\u000b\u00a8\u0006\u001d"}, d2 = {"Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$BenchmarkResult;", "", "mustHave", "", "Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$RankedKeyword;", "preferred", "hiddenVerbPhrases", "titleDialect", "allRanked", "(Ljava/util/List;Ljava/util/List;Ljava/util/List;Ljava/util/List;Ljava/util/List;)V", "getAllRanked", "()Ljava/util/List;", "getHiddenVerbPhrases", "getMustHave", "getPreferred", "getTitleDialect", "component1", "component2", "component3", "component4", "component5", "copy", "equals", "", "other", "hashCode", "", "toString", "", "app_debug"})
    public static final class BenchmarkResult {
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> mustHave = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> preferred = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> hiddenVerbPhrases = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> titleDialect = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> allRanked = null;
        
        public BenchmarkResult(@org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> mustHave, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> preferred, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> hiddenVerbPhrases, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> titleDialect, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> allRanked) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> getMustHave() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> getPreferred() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> getHiddenVerbPhrases() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> getTitleDialect() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> getAllRanked() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> component2() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> component3() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> component4() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> component5() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.benchmarker.KeywordBenchmarker.BenchmarkResult copy(@org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> mustHave, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> preferred, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> hiddenVerbPhrases, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> titleDialect, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword> allRanked) {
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
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000&\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010 \n\u0002\u0010\u000e\n\u0002\b\u000f\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0082\b\u0018\u00002\u00020\u0001B=\u0012\f\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u0012\f\u0010\u0005\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u0012\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u0012\f\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\u0002\u0010\bJ\u000f\u0010\u000e\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u000f\u0010\u000f\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u000f\u0010\u0010\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u000f\u0010\u0011\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003JI\u0010\u0012\u001a\u00020\u00002\u000e\b\u0002\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u00032\u000e\b\u0002\u0010\u0005\u001a\b\u0012\u0004\u0012\u00020\u00040\u00032\u000e\b\u0002\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00040\u00032\u000e\b\u0002\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0001J\u0013\u0010\u0013\u001a\u00020\u00142\b\u0010\u0015\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0016\u001a\u00020\u0017H\u00d6\u0001J\t\u0010\u0018\u001a\u00020\u0004H\u00d6\u0001R\u0017\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\t\u0010\nR\u0017\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\nR\u0017\u0010\u0005\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\f\u0010\nR\u0017\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\r\u0010\n\u00a8\u0006\u0019"}, d2 = {"Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$ExtractedLayers;", "", "mustHave", "", "", "preferred", "hiddenVerbPhrases", "titleDialect", "(Ljava/util/List;Ljava/util/List;Ljava/util/List;Ljava/util/List;)V", "getHiddenVerbPhrases", "()Ljava/util/List;", "getMustHave", "getPreferred", "getTitleDialect", "component1", "component2", "component3", "component4", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    static final class ExtractedLayers {
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> mustHave = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> preferred = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> hiddenVerbPhrases = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> titleDialect = null;
        
        public ExtractedLayers(@org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> mustHave, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> preferred, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> hiddenVerbPhrases, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> titleDialect) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getMustHave() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getPreferred() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getHiddenVerbPhrases() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getTitleDialect() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> component2() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> component3() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> component4() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.benchmarker.KeywordBenchmarker.ExtractedLayers copy(@org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> mustHave, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> preferred, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> hiddenVerbPhrases, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> titleDialect) {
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
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0014\n\u0002\u0010\u000b\n\u0002\b\u0004\b\u0086\b\u0018\u00002\u00020\u0001B9\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u0012\u0006\u0010\u0005\u001a\u00020\u0006\u0012\u0006\u0010\u0007\u001a\u00020\u0006\u0012\u0006\u0010\b\u001a\u00020\u0003\u0012\n\b\u0002\u0010\t\u001a\u0004\u0018\u00010\u0003\u00a2\u0006\u0002\u0010\nJ\t\u0010\u0013\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0014\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0015\u001a\u00020\u0006H\u00c6\u0003J\t\u0010\u0016\u001a\u00020\u0006H\u00c6\u0003J\t\u0010\u0017\u001a\u00020\u0003H\u00c6\u0003J\u000b\u0010\u0018\u001a\u0004\u0018\u00010\u0003H\u00c6\u0003JG\u0010\u0019\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00062\b\b\u0002\u0010\u0007\u001a\u00020\u00062\b\b\u0002\u0010\b\u001a\u00020\u00032\n\b\u0002\u0010\t\u001a\u0004\u0018\u00010\u0003H\u00c6\u0001J\u0013\u0010\u001a\u001a\u00020\u001b2\b\u0010\u001c\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u001d\u001a\u00020\u0006H\u00d6\u0001J\t\u0010\u001e\u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\u0005\u001a\u00020\u0006\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\fR\u0011\u0010\u0007\u001a\u00020\u0006\u00a2\u0006\b\n\u0000\u001a\u0004\b\r\u0010\fR\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\u000fR\u0011\u0010\b\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0010\u0010\u000fR\u0013\u0010\t\u001a\u0004\u0018\u00010\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0011\u0010\u000fR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\u000f\u00a8\u0006\u001f"}, d2 = {"Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$RankedKeyword;", "", "term", "", "layer", "frequency", "", "importance", "matchType", "sourceTerm", "(Ljava/lang/String;Ljava/lang/String;IILjava/lang/String;Ljava/lang/String;)V", "getFrequency", "()I", "getImportance", "getLayer", "()Ljava/lang/String;", "getMatchType", "getSourceTerm", "getTerm", "component1", "component2", "component3", "component4", "component5", "component6", "copy", "equals", "", "other", "hashCode", "toString", "app_debug"})
    public static final class RankedKeyword {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String term = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String layer = null;
        private final int frequency = 0;
        private final int importance = 0;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String matchType = null;
        @org.jetbrains.annotations.Nullable
        private final java.lang.String sourceTerm = null;
        
        public RankedKeyword(@org.jetbrains.annotations.NotNull
        java.lang.String term, @org.jetbrains.annotations.NotNull
        java.lang.String layer, int frequency, int importance, @org.jetbrains.annotations.NotNull
        java.lang.String matchType, @org.jetbrains.annotations.Nullable
        java.lang.String sourceTerm) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getTerm() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getLayer() {
            return null;
        }
        
        public final int getFrequency() {
            return 0;
        }
        
        public final int getImportance() {
            return 0;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getMatchType() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final java.lang.String getSourceTerm() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component2() {
            return null;
        }
        
        public final int component3() {
            return 0;
        }
        
        public final int component4() {
            return 0;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component5() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final java.lang.String component6() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.benchmarker.KeywordBenchmarker.RankedKeyword copy(@org.jetbrains.annotations.NotNull
        java.lang.String term, @org.jetbrains.annotations.NotNull
        java.lang.String layer, int frequency, int importance, @org.jetbrains.annotations.NotNull
        java.lang.String matchType, @org.jetbrains.annotations.Nullable
        java.lang.String sourceTerm) {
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
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000(\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010 \n\u0002\b\t\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B\u001b\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\f\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005\u00a2\u0006\u0002\u0010\u0006J\t\u0010\u000b\u001a\u00020\u0003H\u00c6\u0003J\u000f\u0010\f\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005H\u00c6\u0003J#\u0010\r\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\u000e\b\u0002\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005H\u00c6\u0001J\u0013\u0010\u000e\u001a\u00020\u000f2\b\u0010\u0010\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0011\u001a\u00020\u0012H\u00d6\u0001J\t\u0010\u0013\u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0007\u0010\bR\u0017\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\t\u0010\n\u00a8\u0006\u0014"}, d2 = {"Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker$SynonymMapEntry;", "", "canonical", "", "synonyms", "", "(Ljava/lang/String;Ljava/util/List;)V", "getCanonical", "()Ljava/lang/String;", "getSynonyms", "()Ljava/util/List;", "component1", "component2", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class SynonymMapEntry {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String canonical = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> synonyms = null;
        
        public SynonymMapEntry(@org.jetbrains.annotations.NotNull
        java.lang.String canonical, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> synonyms) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getCanonical() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getSynonyms() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> component2() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.benchmarker.KeywordBenchmarker.SynonymMapEntry copy(@org.jetbrains.annotations.NotNull
        java.lang.String canonical, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> synonyms) {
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
    }
}