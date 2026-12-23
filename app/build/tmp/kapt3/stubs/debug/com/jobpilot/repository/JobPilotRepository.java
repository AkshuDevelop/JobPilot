package com.jobpilot.repository;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000Z\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010 \n\u0002\b\u0004\n\u0002\u0010\u000e\n\u0002\b\n\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0002\b\t\n\u0002\u0018\u0002\n\u0002\b\'\n\u0002\u0010\t\n\u0002\b\u0004\u0018\u00002\u00020\u0001B\r\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0004J\u0006\u0010\r\u001a\u00020\u000eJ\u001f\u0010\u000f\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\b0\u00110\u00102\u0006\u0010\u0012\u001a\u00020\b\u00a2\u0006\u0002\u0010\u0013J\u0012\u0010\u0014\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\b0\u00110\u0010J\b\u0010\u0015\u001a\u0004\u0018\u00010\u0016J\b\u0010\u0017\u001a\u0004\u0018\u00010\u0016J\b\u0010\u0018\u001a\u0004\u0018\u00010\u0016J\f\u0010\u0019\u001a\b\u0012\u0004\u0012\u00020\b0\u0010J\u0012\u0010\u001a\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\b0\u00110\u0010J\u001f\u0010\u001b\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\b0\u00110\u00102\u0006\u0010\u001c\u001a\u00020\b\u00a2\u0006\u0002\u0010\u0013J\f\u0010\u001d\u001a\b\u0012\u0004\u0012\u00020\b0\u0010J\u001f\u0010\u001e\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\b0\u00110\u00102\u0006\u0010\u0012\u001a\u00020\b\u00a2\u0006\u0002\u0010\u0013J\b\u0010\u001f\u001a\u0004\u0018\u00010\u0016J\u0016\u0010 \u001a\n\u0012\u0006\u0012\u0004\u0018\u00010!0\u00102\u0006\u0010\"\u001a\u00020\u0016J\f\u0010#\u001a\b\u0012\u0004\u0012\u00020\b0\u0010J\u001c\u0010$\u001a\u00020%2\f\u0010&\u001a\b\u0012\u0004\u0012\u00020\b0\u0011H\u0086@\u00a2\u0006\u0002\u0010\'J\u001c\u0010(\u001a\u00020%2\f\u0010)\u001a\b\u0012\u0004\u0012\u00020\b0\u0011H\u0086@\u00a2\u0006\u0002\u0010\'J\u001c\u0010*\u001a\u00020%2\f\u0010+\u001a\b\u0012\u0004\u0012\u00020\b0\u0011H\u0086@\u00a2\u0006\u0002\u0010\'J\u001c\u0010,\u001a\u00020%2\f\u0010-\u001a\b\u0012\u0004\u0012\u00020\b0\u0011H\u0086@\u00a2\u0006\u0002\u0010\'J\f\u0010.\u001a\b\u0012\u0004\u0012\u00020/0\u0010J\u000e\u00100\u001a\u00020\u000e2\u0006\u00101\u001a\u00020\u0016J\u0016\u00102\u001a\u00020\u000e2\u0006\u00103\u001a\u00020\u00162\u0006\u00104\u001a\u00020\u0016J\u000e\u00105\u001a\u00020\u000e2\u0006\u00101\u001a\u00020\u0016J\u0016\u00106\u001a\u00020%2\u0006\u00107\u001a\u00020!H\u0086@\u00a2\u0006\u0002\u00108J\u000e\u00109\u001a\u00020\u000e2\u0006\u0010:\u001a\u00020/J\u0015\u0010;\u001a\u00020\b2\u0006\u00107\u001a\u00020\bH\u0002\u00a2\u0006\u0002\u0010<J\u0015\u0010=\u001a\u00020\b2\u0006\u0010>\u001a\u00020\bH\u0002\u00a2\u0006\u0002\u0010<J\u0015\u0010?\u001a\u00020\b2\u0006\u0010>\u001a\u00020\bH\u0002\u00a2\u0006\u0002\u0010<J\u0015\u0010@\u001a\u00020\b2\u0006\u00107\u001a\u00020\bH\u0002\u00a2\u0006\u0002\u0010<J\u0015\u0010A\u001a\u00020\b2\u0006\u0010>\u001a\u00020\bH\u0002\u00a2\u0006\u0002\u0010<J\u0015\u0010B\u001a\u00020\b2\u0006\u0010>\u001a\u00020\bH\u0002\u00a2\u0006\u0002\u0010<J\u0015\u0010C\u001a\u00020\b2\u0006\u0010>\u001a\u00020\bH\u0002\u00a2\u0006\u0002\u0010<J\u0015\u0010D\u001a\u00020\b2\u0006\u00107\u001a\u00020\bH\u0002\u00a2\u0006\u0002\u0010<J\u0015\u0010E\u001a\u00020!2\u0006\u0010>\u001a\u00020\bH\u0002\u00a2\u0006\u0002\u0010FJ\u0015\u0010G\u001a\u00020\b2\u0006\u00107\u001a\u00020!H\u0002\u00a2\u0006\u0002\u0010HJ(\u0010I\u001a\u00020%2\u0006\u0010J\u001a\u00020\u00162\u0006\u0010\u001c\u001a\u00020\b2\b\b\u0002\u0010K\u001a\u00020\bH\u0086@\u00a2\u0006\u0002\u0010LJ\u001e\u0010M\u001a\u00020%2\u0006\u0010J\u001a\u00020\u00162\u0006\u0010\u001c\u001a\u00020\bH\u0086@\u00a2\u0006\u0002\u0010NJ\u0016\u0010O\u001a\u00020%2\u0006\u0010P\u001a\u00020\bH\u0086@\u00a2\u0006\u0002\u0010QJ\u001e\u0010R\u001a\u00020%2\u0006\u0010J\u001a\u00020\u00162\u0006\u0010S\u001a\u00020\u0016H\u0086@\u00a2\u0006\u0002\u0010TJ4\u0010U\u001a\u00020%2\u0006\u0010J\u001a\u00020\u00162\u0006\u0010\u001c\u001a\u00020\b2\n\b\u0002\u0010V\u001a\u0004\u0018\u00010W2\b\b\u0002\u0010K\u001a\u00020\bH\u0086@\u00a2\u0006\u0002\u0010XJ\u0016\u0010Y\u001a\u00020%2\u0006\u0010Z\u001a\u00020\bH\u0086@\u00a2\u0006\u0002\u0010QR\u000e\u0010\u0005\u001a\u00020\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0010\u0010\u0007\u001a\u00020\bX\u0082\u0004\u00a2\u0006\u0004\n\u0002\u0010\tR\u0010\u0010\n\u001a\u00020\bX\u0082\u0004\u00a2\u0006\u0004\n\u0002\u0010\tR\u000e\u0010\u000b\u001a\u00020\fX\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006["}, d2 = {"Lcom/jobpilot/repository/JobPilotRepository;", "", "context", "Landroid/content/Context;", "(Landroid/content/Context;)V", "app", "Lcom/jobpilot/JobPilotApplication;", "dataStore", "error/NonExistentClass", "Lerror/NonExistentClass;", "db", "json", "Lkotlinx/serialization/json/Json;", "clearGmailTokens", "Lio/reactivex/rxjava3/core/Completable;", "getApplicationsBySegment", "Lkotlinx/coroutines/flow/Flow;", "", "segment", "(Lerror/NonExistentClass;)Lkotlinx/coroutines/flow/Flow;", "getChatMessages", "getGeminiApiKey", "", "getGmailAccessToken", "getGmailRefreshToken", "getHeroApplication", "getJobs", "getJobsByStatus", "status", "getProfileStats", "getReferralsBySegment", "getSerperApiKey", "getTailoredPdf", "Lcom/jobpilot/ui/sheets/TailoredPdfData;", "jobId", "getUserSettings", "insertApplications", "", "apps", "(Ljava/util/List;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "insertChatMessages", "messages", "insertJobs", "jobs", "insertReferrals", "referrals", "observeAppearanceMode", "Lcom/jobpilot/ui/theme/AppearanceMode;", "saveGeminiApiKey", "key", "saveGmailTokens", "accessToken", "refreshToken", "saveSerperApiKey", "saveTailoredPdf", "data", "(Lcom/jobpilot/ui/sheets/TailoredPdfData;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "setAppearanceMode", "mode", "toChatEntity", "(Lerror/NonExistentClass;)Lerror/NonExistentClass;", "toChatMessage", "entity", "toJobCardData", "toJobEntity", "toProfileSettings", "toProfileStats", "toReferralData", "toReferralEntity", "toTailoredPdfData", "(Lerror/NonExistentClass;)Lcom/jobpilot/ui/sheets/TailoredPdfData;", "toTailoredPdfEntity", "(Lcom/jobpilot/ui/sheets/TailoredPdfData;)Lerror/NonExistentClass;", "updateApplicationStatus", "id", "deliveryStatus", "(Ljava/lang/String;Lerror/NonExistentClass;Lerror/NonExistentClass;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "updateJobStatus", "(Ljava/lang/String;Lerror/NonExistentClass;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "updateProfileStats", "stats", "(Lerror/NonExistentClass;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "updateReferralEmailDraft", "emailDraft", "(Ljava/lang/String;Ljava/lang/String;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "updateReferralStatus", "sentAt", "", "(Ljava/lang/String;Lerror/NonExistentClass;Ljava/lang/Long;Lerror/NonExistentClass;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "updateUserSettings", "settings", "app_debug"})
public final class JobPilotRepository {
    @org.jetbrains.annotations.NotNull
    private final android.content.Context context = null;
    @org.jetbrains.annotations.NotNull
    private final error.NonExistentClass db = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.JobPilotApplication app = null;
    @org.jetbrains.annotations.NotNull
    private final error.NonExistentClass dataStore = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.serialization.json.Json json = null;
    
    public JobPilotRepository(@org.jetbrains.annotations.NotNull
    android.content.Context context) {
        super();
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.util.List<error.NonExistentClass>> getJobs() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.util.List<error.NonExistentClass>> getJobsByStatus(@org.jetbrains.annotations.NotNull
    error.NonExistentClass status) {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object updateJobStatus(@org.jetbrains.annotations.NotNull
    java.lang.String id, @org.jetbrains.annotations.NotNull
    error.NonExistentClass status, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object insertJobs(@org.jetbrains.annotations.NotNull
    java.util.List<error.NonExistentClass> jobs, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.util.List<error.NonExistentClass>> getApplicationsBySegment(@org.jetbrains.annotations.NotNull
    error.NonExistentClass segment) {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<error.NonExistentClass> getHeroApplication() {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object updateApplicationStatus(@org.jetbrains.annotations.NotNull
    java.lang.String id, @org.jetbrains.annotations.NotNull
    error.NonExistentClass status, @org.jetbrains.annotations.Nullable
    error.NonExistentClass deliveryStatus, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object insertApplications(@org.jetbrains.annotations.NotNull
    java.util.List<error.NonExistentClass> apps, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.util.List<error.NonExistentClass>> getReferralsBySegment(@org.jetbrains.annotations.NotNull
    error.NonExistentClass segment) {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object updateReferralStatus(@org.jetbrains.annotations.NotNull
    java.lang.String id, @org.jetbrains.annotations.NotNull
    error.NonExistentClass status, @org.jetbrains.annotations.Nullable
    java.lang.Long sentAt, @org.jetbrains.annotations.Nullable
    error.NonExistentClass deliveryStatus, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object updateReferralEmailDraft(@org.jetbrains.annotations.NotNull
    java.lang.String id, @org.jetbrains.annotations.NotNull
    java.lang.String emailDraft, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object insertReferrals(@org.jetbrains.annotations.NotNull
    java.util.List<error.NonExistentClass> referrals, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.util.List<error.NonExistentClass>> getChatMessages() {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object insertChatMessages(@org.jetbrains.annotations.NotNull
    java.util.List<error.NonExistentClass> messages, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<error.NonExistentClass> getProfileStats() {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object updateProfileStats(@org.jetbrains.annotations.NotNull
    error.NonExistentClass stats, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<error.NonExistentClass> getUserSettings() {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object updateUserSettings(@org.jetbrains.annotations.NotNull
    error.NonExistentClass settings, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<com.jobpilot.ui.sheets.TailoredPdfData> getTailoredPdf(@org.jetbrains.annotations.NotNull
    java.lang.String jobId) {
        return null;
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object saveTailoredPdf(@org.jetbrains.annotations.NotNull
    com.jobpilot.ui.sheets.TailoredPdfData data, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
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
    public final kotlinx.coroutines.flow.Flow<com.jobpilot.ui.theme.AppearanceMode> observeAppearanceMode() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final io.reactivex.rxjava3.core.Completable setAppearanceMode(@org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.AppearanceMode mode) {
        return null;
    }
    
    private final error.NonExistentClass toJobCardData(error.NonExistentClass entity) {
        return null;
    }
    
    private final error.NonExistentClass toJobEntity(error.NonExistentClass data) {
        return null;
    }
    
    private final error.NonExistentClass toReferralData(error.NonExistentClass entity) {
        return null;
    }
    
    private final error.NonExistentClass toReferralEntity(error.NonExistentClass data) {
        return null;
    }
    
    private final error.NonExistentClass toChatMessage(error.NonExistentClass entity) {
        return null;
    }
    
    private final error.NonExistentClass toChatEntity(error.NonExistentClass data) {
        return null;
    }
    
    private final error.NonExistentClass toProfileStats(error.NonExistentClass entity) {
        return null;
    }
    
    private final error.NonExistentClass toProfileSettings(error.NonExistentClass entity) {
        return null;
    }
    
    private final com.jobpilot.ui.sheets.TailoredPdfData toTailoredPdfData(error.NonExistentClass entity) {
        return null;
    }
    
    private final error.NonExistentClass toTailoredPdfEntity(com.jobpilot.ui.sheets.TailoredPdfData data) {
        return null;
    }
}