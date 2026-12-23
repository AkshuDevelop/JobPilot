package com.jobpilot;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000,\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\b\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u000e\n\u0002\b\u0004\n\u0002\u0010\u0002\n\u0002\b\b\u0018\u0000 \u001e2\u00020\u0001:\u0001\u001eB\u0005\u00a2\u0006\u0002\u0010\u0002J\u0006\u0010\u000e\u001a\u00020\u000fJ\u0006\u0010\u0010\u001a\u00020\u000fJ\b\u0010\u0011\u001a\u0004\u0018\u00010\u0012J\b\u0010\u0013\u001a\u0004\u0018\u00010\u0012J\b\u0010\u0014\u001a\u0004\u0018\u00010\u0012J\b\u0010\u0015\u001a\u0004\u0018\u00010\u0012J\u0006\u0010\u0016\u001a\u00020\u0017J\u000e\u0010\u0018\u001a\u00020\u000f2\u0006\u0010\u0019\u001a\u00020\u0012J\u0016\u0010\u001a\u001a\u00020\u000f2\u0006\u0010\u001b\u001a\u00020\u00122\u0006\u0010\u001c\u001a\u00020\u0012J\u000e\u0010\u001d\u001a\u00020\u000f2\u0006\u0010\u0019\u001a\u00020\u0012R\u001b\u0010\u0003\u001a\u00020\u00048FX\u0086\u0084\u0002\u00a2\u0006\f\n\u0004\b\u0007\u0010\b\u001a\u0004\b\u0005\u0010\u0006R\u001b\u0010\t\u001a\u00020\n8FX\u0086\u0084\u0002\u00a2\u0006\f\n\u0004\b\r\u0010\b\u001a\u0004\b\u000b\u0010\f\u00a8\u0006\u001f"}, d2 = {"Lcom/jobpilot/JobPilotApplication;", "Landroid/app/Application;", "()V", "dataStore", "error/NonExistentClass", "getDataStore", "()Lerror/NonExistentClass;", "dataStore$delegate", "Lkotlin/Lazy;", "encryptedPrefs", "Landroid/content/SharedPreferences;", "getEncryptedPrefs", "()Landroid/content/SharedPreferences;", "encryptedPrefs$delegate", "clearAllApiKeys", "Lio/reactivex/rxjava3/core/Completable;", "clearGmailTokens", "getGeminiApiKey", "", "getGmailAccessToken", "getGmailRefreshToken", "getSerperApiKey", "initializeDefaults", "", "saveGeminiApiKey", "key", "saveGmailTokens", "accessToken", "refreshToken", "saveSerperApiKey", "Companion", "app_debug"})
public final class JobPilotApplication extends android.app.Application {
    @org.jetbrains.annotations.NotNull
    private final kotlin.Lazy dataStore$delegate = null;
    @org.jetbrains.annotations.NotNull
    private final kotlin.Lazy encryptedPrefs$delegate = null;
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String GEMINI_API_KEY = "gemini_api_key";
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String SERPER_API_KEY = "serper_api_key";
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String GMAIL_OAUTH_TOKEN = "gmail_oauth_token";
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String GMAIL_REFRESH_TOKEN = "gmail_refresh_token";
    @org.jetbrains.annotations.NotNull
    public static final com.jobpilot.JobPilotApplication.Companion Companion = null;
    
    public JobPilotApplication() {
        super();
    }
    
    @org.jetbrains.annotations.NotNull
    public final error.NonExistentClass getDataStore() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final android.content.SharedPreferences getEncryptedPrefs() {
        return null;
    }
    
    public final void initializeDefaults() {
    }
    
    @org.jetbrains.annotations.NotNull
    public final io.reactivex.rxjava3.core.Completable saveGeminiApiKey(@org.jetbrains.annotations.NotNull
    java.lang.String key) {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.String getGeminiApiKey() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final io.reactivex.rxjava3.core.Completable saveSerperApiKey(@org.jetbrains.annotations.NotNull
    java.lang.String key) {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.String getSerperApiKey() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final io.reactivex.rxjava3.core.Completable saveGmailTokens(@org.jetbrains.annotations.NotNull
    java.lang.String accessToken, @org.jetbrains.annotations.NotNull
    java.lang.String refreshToken) {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.String getGmailAccessToken() {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.String getGmailRefreshToken() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final io.reactivex.rxjava3.core.Completable clearGmailTokens() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final io.reactivex.rxjava3.core.Completable clearAllApiKeys() {
        return null;
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\u0014\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0010\u000e\n\u0002\b\u0004\b\u0086\u0003\u0018\u00002\u00020\u0001B\u0007\b\u0002\u00a2\u0006\u0002\u0010\u0002R\u000e\u0010\u0003\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0005\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000\u00a8\u0006\b"}, d2 = {"Lcom/jobpilot/JobPilotApplication$Companion;", "", "()V", "GEMINI_API_KEY", "", "GMAIL_OAUTH_TOKEN", "GMAIL_REFRESH_TOKEN", "SERPER_API_KEY", "app_debug"})
    public static final class Companion {
        
        private Companion() {
            super();
        }
    }
}