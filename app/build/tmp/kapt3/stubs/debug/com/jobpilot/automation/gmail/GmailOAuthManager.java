package com.jobpilot.automation.gmail;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000t\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010 \n\u0002\u0010\u000e\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0007\n\u0002\u0018\u0002\n\u0002\b\t\n\u0002\u0010\b\n\u0002\b\u0003\n\u0002\u0010\u000b\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u000e\u0018\u0000 <2\u00020\u0001:\u0004;<=>B\u0015\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\u0002\u0010\u0006J9\u0010\u001a\u001a\u00020\u001b2\u0006\u0010\u001c\u001a\u00020\t2\u0006\u0010\u001d\u001a\u00020\t2\u0006\u0010\u001e\u001a\u00020\t2\b\u0010\u001f\u001a\u0004\u0018\u00010\t2\b\u0010 \u001a\u0004\u0018\u00010!H\u0002\u00a2\u0006\u0002\u0010\"J\u0015\u0010#\u001a\u00020\t2\u0006\u0010$\u001a\u00020\u001bH\u0002\u00a2\u0006\u0002\u0010%J\u0010\u0010&\u001a\u00020\u00172\u0006\u0010\'\u001a\u00020\tH\u0002J\b\u0010(\u001a\u00020\tH\u0002J\b\u0010)\u001a\u00020\tH\u0002J\u0006\u0010*\u001a\u00020+J\u0006\u0010,\u001a\u00020+J\u0006\u0010-\u001a\u00020\tJ\u0010\u0010.\u001a\u00020/2\b\u00100\u001a\u0004\u0018\u000101J\u0006\u00102\u001a\u00020/J\b\u00103\u001a\u00020\tH\u0002J@\u00104\u001a\u00020\t2\u0006\u0010\u001c\u001a\u00020\t2\u0006\u0010\u001d\u001a\u00020\t2\u0006\u0010\u001e\u001a\u00020\t2\n\b\u0002\u0010\u001f\u001a\u0004\u0018\u00010\t2\n\b\u0002\u0010 \u001a\u0004\u0018\u00010!2\b\b\u0002\u00105\u001a\u00020/J\u000e\u00106\u001a\u00020\u00172\u0006\u00107\u001a\u00020+J \u00108\u001a\u00020\u00172\u0018\u00109\u001a\u0014\u0012\n\u0012\b\u0012\u0004\u0012\u00020\u00160\u0015\u0012\u0004\u0012\u00020\u00170\u0014J\u0006\u0010:\u001a\u00020\u0017R\u0014\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\t0\bX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\n\u001a\u00020\tX\u0082D\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0010\u0010\u000b\u001a\u0004\u0018\u00010\fX\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u000e\u0010\r\u001a\u00020\u000eX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000f\u001a\u00020\u0010X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0011\u001a\u00020\u0012X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\"\u0010\u0013\u001a\u0016\u0012\n\u0012\b\u0012\u0004\u0012\u00020\u00160\u0015\u0012\u0004\u0012\u00020\u0017\u0018\u00010\u0014X\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0018\u001a\u00020\u0019X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006?"}, d2 = {"Lcom/jobpilot/automation/gmail/GmailOAuthManager;", "", "context", "Landroid/content/Context;", "activity", "Landroid/app/Activity;", "(Landroid/content/Context;Landroid/app/Activity;)V", "SCOPES", "", "", "TOKEN_URL", "googleSignInClient", "Lcom/google/android/gms/auth/api/signin/GoogleSignInClient;", "gson", "Lcom/google/gson/Gson;", "jsonMediaType", "Lokhttp3/MediaType;", "okHttpClient", "Lokhttp3/OkHttpClient;", "signInCallback", "Lkotlin/Function1;", "Lcom/jobpilot/automation/gmail/GmailOAuthManager$Result;", "Lcom/google/android/gms/auth/api/signin/GoogleSignInAccount;", "", "vault", "Lcom/jobpilot/data/prefs/EncryptedPrefsVault;", "buildMimeMessage", "error/NonExistentClass", "to", "subject", "bodyText", "bodyHtml", "attachment", "Lcom/jobpilot/automation/gmail/GmailOAuthManager$Attachment;", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Lcom/jobpilot/automation/gmail/GmailOAuthManager$Attachment;)Lerror/NonExistentClass;", "encodeMimeMessage", "mimeMessage", "(Lerror/NonExistentClass;)Ljava/lang/String;", "exchangeAuthCodeForTokens", "authCode", "getClientId", "getClientSecret", "getDailyApplyCap", "", "getDailyApplyCount", "getValidAccessToken", "handleSignInResult", "", "data", "Landroid/content/Intent;", "isSignedIn", "refreshAccessToken", "sendEmail", "isReferral", "setDailyApplyCap", "cap", "signIn", "callback", "signOut", "Attachment", "Companion", "DailyCapExceededException", "Result", "app_debug"})
public final class GmailOAuthManager {
    @org.jetbrains.annotations.NotNull
    private final android.content.Context context = null;
    @org.jetbrains.annotations.NotNull
    private final android.app.Activity activity = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.prefs.EncryptedPrefsVault vault = null;
    @org.jetbrains.annotations.NotNull
    private final com.google.gson.Gson gson = null;
    @org.jetbrains.annotations.NotNull
    private final java.util.List<java.lang.String> SCOPES = null;
    @org.jetbrains.annotations.NotNull
    private final java.lang.String TOKEN_URL = "https://oauth2.googleapis.com/token";
    @org.jetbrains.annotations.NotNull
    private final okhttp3.MediaType jsonMediaType = null;
    @org.jetbrains.annotations.NotNull
    private final okhttp3.OkHttpClient okHttpClient = null;
    @org.jetbrains.annotations.Nullable
    private com.google.android.gms.auth.api.signin.GoogleSignInClient googleSignInClient;
    @org.jetbrains.annotations.Nullable
    private kotlin.jvm.functions.Function1<? super com.jobpilot.automation.gmail.GmailOAuthManager.Result<? extends com.google.android.gms.auth.api.signin.GoogleSignInAccount>, kotlin.Unit> signInCallback;
    public static final int RC_SIGN_IN = 9001;
    @org.jetbrains.annotations.NotNull
    public static final com.jobpilot.automation.gmail.GmailOAuthManager.Companion Companion = null;
    
    public GmailOAuthManager(@org.jetbrains.annotations.NotNull
    android.content.Context context, @org.jetbrains.annotations.NotNull
    android.app.Activity activity) {
        super();
    }
    
    private final java.lang.String getClientId() {
        return null;
    }
    
    private final java.lang.String getClientSecret() {
        return null;
    }
    
    public final boolean isSignedIn() {
        return false;
    }
    
    public final void signIn(@org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super com.jobpilot.automation.gmail.GmailOAuthManager.Result<? extends com.google.android.gms.auth.api.signin.GoogleSignInAccount>, kotlin.Unit> callback) {
    }
    
    public final boolean handleSignInResult(@org.jetbrains.annotations.Nullable
    android.content.Intent data) {
        return false;
    }
    
    private final void exchangeAuthCodeForTokens(java.lang.String authCode) {
    }
    
    private final java.lang.String refreshAccessToken() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.lang.String getValidAccessToken() {
        return null;
    }
    
    @kotlin.jvm.Throws(exceptionClasses = {java.lang.Exception.class})
    @org.jetbrains.annotations.NotNull
    public final java.lang.String sendEmail(@org.jetbrains.annotations.NotNull
    java.lang.String to, @org.jetbrains.annotations.NotNull
    java.lang.String subject, @org.jetbrains.annotations.NotNull
    java.lang.String bodyText, @org.jetbrains.annotations.Nullable
    java.lang.String bodyHtml, @org.jetbrains.annotations.Nullable
    com.jobpilot.automation.gmail.GmailOAuthManager.Attachment attachment, boolean isReferral) throws java.lang.Exception {
        return null;
    }
    
    private final error.NonExistentClass buildMimeMessage(java.lang.String to, java.lang.String subject, java.lang.String bodyText, java.lang.String bodyHtml, com.jobpilot.automation.gmail.GmailOAuthManager.Attachment attachment) {
        return null;
    }
    
    private final java.lang.String encodeMimeMessage(error.NonExistentClass mimeMessage) {
        return null;
    }
    
    public final void signOut() {
    }
    
    public final int getDailyApplyCount() {
        return 0;
    }
    
    public final int getDailyApplyCap() {
        return 0;
    }
    
    public final void setDailyApplyCap(int cap) {
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000(\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u0012\n\u0000\n\u0002\u0010\u000e\n\u0002\b\f\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B\u001d\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u0012\u0006\u0010\u0006\u001a\u00020\u0005\u00a2\u0006\u0002\u0010\u0007J\t\u0010\r\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u000e\u001a\u00020\u0005H\u00c6\u0003J\t\u0010\u000f\u001a\u00020\u0005H\u00c6\u0003J\'\u0010\u0010\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00052\b\b\u0002\u0010\u0006\u001a\u00020\u0005H\u00c6\u0001J\u0013\u0010\u0011\u001a\u00020\u00122\b\u0010\u0013\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0014\u001a\u00020\u0015H\u00d6\u0001J\t\u0010\u0016\u001a\u00020\u0005H\u00d6\u0001R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\b\u0010\tR\u0011\u0010\u0006\u001a\u00020\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\n\u0010\u000bR\u0011\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\f\u0010\u000b\u00a8\u0006\u0017"}, d2 = {"Lcom/jobpilot/automation/gmail/GmailOAuthManager$Attachment;", "", "data", "", "mimeType", "", "fileName", "([BLjava/lang/String;Ljava/lang/String;)V", "getData", "()[B", "getFileName", "()Ljava/lang/String;", "getMimeType", "component1", "component2", "component3", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class Attachment {
        @org.jetbrains.annotations.NotNull
        private final byte[] data = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String mimeType = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String fileName = null;
        
        public Attachment(@org.jetbrains.annotations.NotNull
        byte[] data, @org.jetbrains.annotations.NotNull
        java.lang.String mimeType, @org.jetbrains.annotations.NotNull
        java.lang.String fileName) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final byte[] getData() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getMimeType() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getFileName() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final byte[] component1() {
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
        public final com.jobpilot.automation.gmail.GmailOAuthManager.Attachment copy(@org.jetbrains.annotations.NotNull
        byte[] data, @org.jetbrains.annotations.NotNull
        java.lang.String mimeType, @org.jetbrains.annotations.NotNull
        java.lang.String fileName) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\u0012\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0010\b\n\u0000\b\u0086\u0003\u0018\u00002\u00020\u0001B\u0007\b\u0002\u00a2\u0006\u0002\u0010\u0002R\u000e\u0010\u0003\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000\u00a8\u0006\u0005"}, d2 = {"Lcom/jobpilot/automation/gmail/GmailOAuthManager$Companion;", "", "()V", "RC_SIGN_IN", "", "app_debug"})
    public static final class Companion {
        
        private Companion() {
            super();
        }
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\u0016\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0002\u0018\u00002\u00060\u0001j\u0002`\u0002B\r\u0012\u0006\u0010\u0003\u001a\u00020\u0004\u00a2\u0006\u0002\u0010\u0005\u00a8\u0006\u0006"}, d2 = {"Lcom/jobpilot/automation/gmail/GmailOAuthManager$DailyCapExceededException;", "Ljava/lang/Exception;", "Lkotlin/Exception;", "message", "", "(Ljava/lang/String;)V", "app_debug"})
    public static final class DailyCapExceededException extends java.lang.Exception {
        
        public DailyCapExceededException(@org.jetbrains.annotations.NotNull
        java.lang.String message) {
            super();
        }
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\u0018\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\b6\u0018\u0000*\u0006\b\u0000\u0010\u0001 \u00012\u00020\u0002:\u0002\u0004\u0005B\u0007\b\u0004\u00a2\u0006\u0002\u0010\u0003\u0082\u0001\u0002\u0006\u0007\u00a8\u0006\b"}, d2 = {"Lcom/jobpilot/automation/gmail/GmailOAuthManager$Result;", "T", "", "()V", "Failure", "Success", "Lcom/jobpilot/automation/gmail/GmailOAuthManager$Result$Failure;", "Lcom/jobpilot/automation/gmail/GmailOAuthManager$Result$Success;", "app_debug"})
    public static abstract class Result<T extends java.lang.Object> {
        
        private Result() {
            super();
        }
        
        @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u00002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0010\u0001\n\u0000\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0000\b\u0086\b\u0018\u00002\b\u0012\u0004\u0012\u00020\u00020\u0001B\u0011\u0012\n\u0010\u0003\u001a\u00060\u0004j\u0002`\u0005\u00a2\u0006\u0002\u0010\u0006J\r\u0010\t\u001a\u00060\u0004j\u0002`\u0005H\u00c6\u0003J\u0017\u0010\n\u001a\u00020\u00002\f\b\u0002\u0010\u0003\u001a\u00060\u0004j\u0002`\u0005H\u00c6\u0001J\u0013\u0010\u000b\u001a\u00020\f2\b\u0010\r\u001a\u0004\u0018\u00010\u000eH\u00d6\u0003J\t\u0010\u000f\u001a\u00020\u0010H\u00d6\u0001J\t\u0010\u0011\u001a\u00020\u0012H\u00d6\u0001R\u0015\u0010\u0003\u001a\u00060\u0004j\u0002`\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0007\u0010\b\u00a8\u0006\u0013"}, d2 = {"Lcom/jobpilot/automation/gmail/GmailOAuthManager$Result$Failure;", "Lcom/jobpilot/automation/gmail/GmailOAuthManager$Result;", "", "exception", "Ljava/lang/Exception;", "Lkotlin/Exception;", "(Ljava/lang/Exception;)V", "getException", "()Ljava/lang/Exception;", "component1", "copy", "equals", "", "other", "", "hashCode", "", "toString", "", "app_debug"})
        public static final class Failure extends com.jobpilot.automation.gmail.GmailOAuthManager.Result {
            @org.jetbrains.annotations.NotNull
            private final java.lang.Exception exception = null;
            
            public Failure(@org.jetbrains.annotations.NotNull
            java.lang.Exception exception) {
            }
            
            @org.jetbrains.annotations.NotNull
            public final java.lang.Exception getException() {
                return null;
            }
            
            @org.jetbrains.annotations.NotNull
            public final java.lang.Exception component1() {
                return null;
            }
            
            @org.jetbrains.annotations.NotNull
            public final com.jobpilot.automation.gmail.GmailOAuthManager.Result.Failure copy(@org.jetbrains.annotations.NotNull
            java.lang.Exception exception) {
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
        
        @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000&\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\t\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0000\b\u0086\b\u0018\u0000*\u0006\b\u0001\u0010\u0001 \u00012\b\u0012\u0004\u0012\u0002H\u00010\u0002B\r\u0012\u0006\u0010\u0003\u001a\u00028\u0001\u00a2\u0006\u0002\u0010\u0004J\u000e\u0010\b\u001a\u00028\u0001H\u00c6\u0003\u00a2\u0006\u0002\u0010\u0006J\u001e\u0010\t\u001a\b\u0012\u0004\u0012\u00028\u00010\u00002\b\b\u0002\u0010\u0003\u001a\u00028\u0001H\u00c6\u0001\u00a2\u0006\u0002\u0010\nJ\u0013\u0010\u000b\u001a\u00020\f2\b\u0010\r\u001a\u0004\u0018\u00010\u000eH\u00d6\u0003J\t\u0010\u000f\u001a\u00020\u0010H\u00d6\u0001J\t\u0010\u0011\u001a\u00020\u0012H\u00d6\u0001R\u0013\u0010\u0003\u001a\u00028\u0001\u00a2\u0006\n\n\u0002\u0010\u0007\u001a\u0004\b\u0005\u0010\u0006\u00a8\u0006\u0013"}, d2 = {"Lcom/jobpilot/automation/gmail/GmailOAuthManager$Result$Success;", "T", "Lcom/jobpilot/automation/gmail/GmailOAuthManager$Result;", "value", "(Ljava/lang/Object;)V", "getValue", "()Ljava/lang/Object;", "Ljava/lang/Object;", "component1", "copy", "(Ljava/lang/Object;)Lcom/jobpilot/automation/gmail/GmailOAuthManager$Result$Success;", "equals", "", "other", "", "hashCode", "", "toString", "", "app_debug"})
        public static final class Success<T extends java.lang.Object> extends com.jobpilot.automation.gmail.GmailOAuthManager.Result<T> {
            private final T value = null;
            
            public Success(T value) {
            }
            
            public final T getValue() {
                return null;
            }
            
            public final T component1() {
                return null;
            }
            
            @org.jetbrains.annotations.NotNull
            public final com.jobpilot.automation.gmail.GmailOAuthManager.Result.Success<T> copy(T value) {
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
}