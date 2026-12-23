package com.jobpilot.data.prefs;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000N\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u0001\n\u0002\b\u0005\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0010\u0002\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\n\u0002\u0010\t\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0002\b\u0014\u0018\u00002\u00020\u0001B\r\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0004J\u0006\u0010\u0012\u001a\u00020\u0013J\u0006\u0010\u0014\u001a\u00020\u0013J\u0006\u0010\u0015\u001a\u00020\u0016J\u000e\u0010\u0017\u001a\u00020\u00162\u0006\u0010\u0018\u001a\u00020\u0019J\b\u0010\u001a\u001a\u0004\u0018\u00010\u001bJ\b\u0010\u001c\u001a\u0004\u0018\u00010\u001bJ\b\u0010\u001d\u001a\u0004\u0018\u00010\u001bJ)\u0010\u001e\u001a\u0004\u0018\u0001H\u001f\"\u0004\b\u0000\u0010\u001f2\u0006\u0010 \u001a\u00020\u001b2\f\u0010!\u001a\b\u0012\u0004\u0012\u0002H\u001f0\"\u00a2\u0006\u0002\u0010#J\b\u0010$\u001a\u0004\u0018\u00010\u001bJ\u000e\u0010%\u001a\u00020\u00162\u0006\u0010\u0018\u001a\u00020\u0019J\u000e\u0010&\u001a\u00020\u00132\u0006\u0010\'\u001a\u00020\u0016J\u0016\u0010(\u001a\u00020\u00132\u0006\u0010)\u001a\u00020\u00162\u0006\u0010\u0018\u001a\u00020\u0019J\u000e\u0010*\u001a\u00020\u00132\u0006\u0010+\u001a\u00020\u001bJ\u0016\u0010,\u001a\u00020\u00132\u0006\u0010-\u001a\u00020\u001b2\u0006\u0010.\u001a\u00020\u0019J\u000e\u0010/\u001a\u00020\u00132\u0006\u00100\u001a\u00020\u001bJ!\u00101\u001a\u00020\u0013\"\u0004\b\u0000\u0010\u001f2\u0006\u0010 \u001a\u00020\u001b2\u0006\u00102\u001a\u0002H\u001f\u00a2\u0006\u0002\u00103J\u000e\u00104\u001a\u00020\u00132\u0006\u0010+\u001a\u00020\u001bJ\u000e\u00105\u001a\u00020\u00132\u0006\u0010 \u001a\u00020\u001bR\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u001b\u0010\u0005\u001a\u00020\u00068BX\u0082\u0084\u0002\u00a2\u0006\f\n\u0004\b\t\u0010\n\u001a\u0004\b\u0007\u0010\bR\u000e\u0010\u000b\u001a\u00020\fX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u001b\u0010\r\u001a\u00020\u000e8BX\u0082\u0084\u0002\u00a2\u0006\f\n\u0004\b\u0011\u0010\n\u001a\u0004\b\u000f\u0010\u0010\u00a8\u00066"}, d2 = {"Lcom/jobpilot/data/prefs/EncryptedPrefsVault;", "", "context", "Landroid/content/Context;", "(Landroid/content/Context;)V", "encryptedPrefs", "", "getEncryptedPrefs", "()Ljava/lang/Void;", "encryptedPrefs$delegate", "Lkotlin/Lazy;", "gson", "Lcom/google/gson/Gson;", "masterKey", "Ljavax/crypto/SecretKey;", "getMasterKey", "()Ljavax/crypto/SecretKey;", "masterKey$delegate", "clearAll", "", "clearGmailAccessToken", "getDailyApplyCap", "", "getDailyApplyCount", "date", "", "getGeminiApiKey", "", "getGmailAccessToken", "getGmailRefreshToken", "getObject", "T", "key", "clazz", "Ljava/lang/Class;", "(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Object;", "getSerperApiKey", "incrementDailyApplyCount", "putDailyApplyCap", "cap", "putDailyApplyCount", "count", "putGeminiApiKey", "apiKey", "putGmailAccessToken", "accessToken", "expiresIn", "putGmailRefreshToken", "refreshToken", "putObject", "value", "(Ljava/lang/String;Ljava/lang/Object;)V", "putSerperApiKey", "remove", "app_debug"})
public final class EncryptedPrefsVault {
    @org.jetbrains.annotations.NotNull
    private final android.content.Context context = null;
    @org.jetbrains.annotations.NotNull
    private final kotlin.Lazy masterKey$delegate = null;
    @org.jetbrains.annotations.NotNull
    private final kotlin.Lazy encryptedPrefs$delegate = null;
    @org.jetbrains.annotations.NotNull
    private final com.google.gson.Gson gson = null;
    
    public EncryptedPrefsVault(@org.jetbrains.annotations.NotNull
    android.content.Context context) {
        super();
    }
    
    private final javax.crypto.SecretKey getMasterKey() {
        return null;
    }
    
    private final java.lang.Void getEncryptedPrefs() {
        return null;
    }
    
    public final void putGeminiApiKey(@org.jetbrains.annotations.NotNull
    java.lang.String apiKey) {
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.String getGeminiApiKey() {
        return null;
    }
    
    public final void putSerperApiKey(@org.jetbrains.annotations.NotNull
    java.lang.String apiKey) {
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.String getSerperApiKey() {
        return null;
    }
    
    public final void putGmailRefreshToken(@org.jetbrains.annotations.NotNull
    java.lang.String refreshToken) {
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.String getGmailRefreshToken() {
        return null;
    }
    
    public final void putGmailAccessToken(@org.jetbrains.annotations.NotNull
    java.lang.String accessToken, long expiresIn) {
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.String getGmailAccessToken() {
        return null;
    }
    
    public final void clearGmailAccessToken() {
    }
    
    public final void putDailyApplyCap(int cap) {
    }
    
    public final int getDailyApplyCap() {
        return 0;
    }
    
    public final void putDailyApplyCount(int count, long date) {
    }
    
    public final int getDailyApplyCount(long date) {
        return 0;
    }
    
    public final int incrementDailyApplyCount(long date) {
        return 0;
    }
    
    public final <T extends java.lang.Object>void putObject(@org.jetbrains.annotations.NotNull
    java.lang.String key, T value) {
    }
    
    @org.jetbrains.annotations.Nullable
    public final <T extends java.lang.Object>T getObject(@org.jetbrains.annotations.NotNull
    java.lang.String key, @org.jetbrains.annotations.NotNull
    java.lang.Class<T> clazz) {
        return null;
    }
    
    public final void remove(@org.jetbrains.annotations.NotNull
    java.lang.String key) {
    }
    
    public final void clearAll() {
    }
}