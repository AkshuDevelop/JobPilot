package com.jobpilot.automation;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\\\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\b\u0018\u00002\u00020\u0001:\u0001#B\r\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0004J\u000e\u0010\u0013\u001a\u00020\u00142\u0006\u0010\u0015\u001a\u00020\u0016J\u001e\u0010\u0017\u001a\u00020\u00182\u0006\u0010\u0015\u001a\u00020\u00162\u0006\u0010\u0019\u001a\u00020\u001a2\u0006\u0010\u001b\u001a\u00020\u001cJ\u0006\u0010\u001d\u001a\u00020\bJ\u0006\u0010\u001e\u001a\u00020\nJ\u0006\u0010\u001f\u001a\u00020\fJ\u0006\u0010 \u001a\u00020\u000eJ\u0006\u0010!\u001a\u00020\u0010J\u0006\u0010\"\u001a\u00020\u0012R\u000e\u0010\u0005\u001a\u00020\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\bX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\nX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\fX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\r\u001a\u00020\u000eX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000f\u001a\u00020\u0010X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0011\u001a\u00020\u0012X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006$"}, d2 = {"Lcom/jobpilot/automation/AutomationModule;", "", "context", "Landroid/content/Context;", "(Landroid/content/Context;)V", "appDatabase", "Lcom/jobpilot/data/db/AppDatabase;", "geminiClient", "Lcom/jobpilot/automation/gemini/GeminiClient;", "keywordBenchmarkRepository", "Lcom/jobpilot/data/repository/KeywordBenchmarkRepository;", "keywordBenchmarker", "Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker;", "pdfBuilder", "Lcom/jobpilot/automation/pdf/PdfBuilder;", "resumeProfileRepository", "Lcom/jobpilot/data/repository/ResumeProfileRepository;", "resumeTailorEngine", "Lcom/jobpilot/automation/tailor/ResumeTailorEngine;", "createGmailOAuthManager", "Lcom/jobpilot/automation/gmail/GmailOAuthManager;", "activity", "Landroid/app/Activity;", "createSmartApplyWebView", "Lcom/jobpilot/automation/webview/SmartApplyWebView;", "webView", "Landroid/webkit/WebView;", "resumeProfile", "Lcom/jobpilot/data/db/entities/ResumeProfileEntity;", "getGeminiClient", "getKeywordBenchmarkRepository", "getKeywordBenchmarker", "getPdfBuilder", "getResumeProfileRepository", "getResumeTailorEngine", "KeywordBenchmarkCacheDaoImpl", "app_debug"})
public final class AutomationModule {
    @org.jetbrains.annotations.NotNull
    private final android.content.Context context = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.db.AppDatabase appDatabase = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.repository.KeywordBenchmarkRepository keywordBenchmarkRepository = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.repository.ResumeProfileRepository resumeProfileRepository = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.gemini.GeminiClient geminiClient = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.pdf.PdfBuilder pdfBuilder = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.benchmarker.KeywordBenchmarker keywordBenchmarker = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.tailor.ResumeTailorEngine resumeTailorEngine = null;
    
    public AutomationModule(@org.jetbrains.annotations.NotNull
    android.content.Context context) {
        super();
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.automation.gemini.GeminiClient getGeminiClient() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.automation.pdf.PdfBuilder getPdfBuilder() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.automation.benchmarker.KeywordBenchmarker getKeywordBenchmarker() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.automation.tailor.ResumeTailorEngine getResumeTailorEngine() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.data.repository.ResumeProfileRepository getResumeProfileRepository() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.data.repository.KeywordBenchmarkRepository getKeywordBenchmarkRepository() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.automation.gmail.GmailOAuthManager createGmailOAuthManager(@org.jetbrains.annotations.NotNull
    android.app.Activity activity) {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.automation.webview.SmartApplyWebView createSmartApplyWebView(@org.jetbrains.annotations.NotNull
    android.app.Activity activity, @org.jetbrains.annotations.NotNull
    android.webkit.WebView webView, @org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.ResumeProfileEntity resumeProfile) {
        return null;
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000(\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0002\n\u0002\u0010\u0002\n\u0002\b\u0003\b\u0002\u0018\u00002\u00020\u0001B\r\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0004J\u0018\u0010\u0005\u001a\u0004\u0018\u00010\u00062\u0006\u0010\u0007\u001a\u00020\bH\u0096@\u00a2\u0006\u0002\u0010\tJ\u0016\u0010\n\u001a\u00020\u000b2\u0006\u0010\f\u001a\u00020\u0006H\u0096@\u00a2\u0006\u0002\u0010\rR\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006\u000e"}, d2 = {"Lcom/jobpilot/automation/AutomationModule$KeywordBenchmarkCacheDaoImpl;", "Lcom/jobpilot/data/db/dao/KeywordBenchmarkCacheDao;", "repository", "Lcom/jobpilot/data/repository/KeywordBenchmarkRepository;", "(Lcom/jobpilot/data/repository/KeywordBenchmarkRepository;)V", "getByKey", "Lcom/jobpilot/data/db/entities/KeywordBenchmarkCacheEntity;", "key", "", "(Ljava/lang/String;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "insert", "", "entity", "(Lcom/jobpilot/data/db/entities/KeywordBenchmarkCacheEntity;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "app_debug"})
    static final class KeywordBenchmarkCacheDaoImpl implements com.jobpilot.data.db.dao.KeywordBenchmarkCacheDao {
        @org.jetbrains.annotations.NotNull
        private final com.jobpilot.data.repository.KeywordBenchmarkRepository repository = null;
        
        public KeywordBenchmarkCacheDaoImpl(@org.jetbrains.annotations.NotNull
        com.jobpilot.data.repository.KeywordBenchmarkRepository repository) {
            super();
        }
        
        @java.lang.Override
        @org.jetbrains.annotations.Nullable
        public java.lang.Object getByKey(@org.jetbrains.annotations.NotNull
        java.lang.String key, @org.jetbrains.annotations.NotNull
        kotlin.coroutines.Continuation<? super com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity> $completion) {
            return null;
        }
        
        @java.lang.Override
        @org.jetbrains.annotations.Nullable
        public java.lang.Object insert(@org.jetbrains.annotations.NotNull
        com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity entity, @org.jetbrains.annotations.NotNull
        kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
            return null;
        }
    }
}