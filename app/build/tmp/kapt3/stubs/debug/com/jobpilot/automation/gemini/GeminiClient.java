package com.jobpilot.automation.gemini;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000T\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0010\b\n\u0000\n\u0002\u0018\u0002\n\u0002\b\r\u0018\u00002\u00020\u0001:\u000b#$%&\'()*+,-B\r\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0004J\u0016\u0010\u0016\u001a\u00020\u00172\u0006\u0010\u0018\u001a\u00020\u0019H\u0086@\u00a2\u0006\u0002\u0010\u001aJ\b\u0010\u001b\u001a\u00020\u0006H\u0002J0\u0010\u001c\u001a\u0002H\u001d\"\u0004\b\u0000\u0010\u001d2\u0006\u0010\u001e\u001a\u00020\u001f2\u0012\u0010 \u001a\u000e\u0012\u0004\u0012\u00020\u001f\u0012\u0004\u0012\u0002H\u001d0!H\u0082@\u00a2\u0006\u0002\u0010\"R\u000e\u0010\u0005\u001a\u00020\u0006X\u0082D\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\bX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\nX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\fX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\r\u001a\u00020\u000eX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u001b\u0010\u000f\u001a\u00020\u00068BX\u0082\u0084\u0002\u00a2\u0006\f\n\u0004\b\u0012\u0010\u0013\u001a\u0004\b\u0010\u0010\u0011R\u000e\u0010\u0014\u001a\u00020\u0015X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006."}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient;", "", "context", "Landroid/content/Context;", "(Landroid/content/Context;)V", "baseUrl", "", "gson", "Lcom/google/gson/Gson;", "jsonMediaType", "Lokhttp3/MediaType;", "okHttpClient", "Lokhttp3/OkHttpClient;", "responseSchema", "Lcom/google/gson/JsonObject;", "systemPrompt", "getSystemPrompt", "()Ljava/lang/String;", "systemPrompt$delegate", "Lkotlin/Lazy;", "vault", "Lcom/jobpilot/data/prefs/EncryptedPrefsVault;", "generateTailoredResume", "Lcom/jobpilot/automation/gemini/GeminiClient$ResponsePayload;", "payload", "Lcom/jobpilot/automation/gemini/GeminiClient$RequestPayload;", "(Lcom/jobpilot/automation/gemini/GeminiClient$RequestPayload;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "readSystemPrompt", "withRetry", "T", "maxRetries", "", "block", "Lkotlin/Function1;", "(ILkotlin/jvm/functions/Function1;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "Candidate", "Content", "GeminiError", "GeminiException", "GeminiRequest", "GeminiResponse", "GenerationConfig", "Part", "RequestPayload", "ResponsePayload", "SystemInstruction", "app_debug"})
public final class GeminiClient {
    @org.jetbrains.annotations.NotNull
    private final android.content.Context context = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.prefs.EncryptedPrefsVault vault = null;
    @org.jetbrains.annotations.NotNull
    private final com.google.gson.Gson gson = null;
    @org.jetbrains.annotations.NotNull
    private final okhttp3.OkHttpClient okHttpClient = null;
    @org.jetbrains.annotations.NotNull
    private final okhttp3.MediaType jsonMediaType = null;
    @org.jetbrains.annotations.NotNull
    private final java.lang.String baseUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";
    @org.jetbrains.annotations.NotNull
    private final kotlin.Lazy systemPrompt$delegate = null;
    @org.jetbrains.annotations.NotNull
    private final com.google.gson.JsonObject responseSchema = null;
    
    public GeminiClient(@org.jetbrains.annotations.NotNull
    android.content.Context context) {
        super();
    }
    
    private final java.lang.String getSystemPrompt() {
        return null;
    }
    
    private final java.lang.String readSystemPrompt() {
        return null;
    }
    
    @kotlin.jvm.Throws(exceptionClasses = {java.io.IOException.class, com.jobpilot.automation.gemini.GeminiClient.GeminiException.class})
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object generateTailoredResume(@org.jetbrains.annotations.NotNull
    com.jobpilot.automation.gemini.GeminiClient.RequestPayload payload, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super com.jobpilot.automation.gemini.GeminiClient.ResponsePayload> $completion) {
        return null;
    }
    
    private final <T extends java.lang.Object>java.lang.Object withRetry(int maxRetries, kotlin.jvm.functions.Function1<? super java.lang.Integer, ? extends T> block, kotlin.coroutines.Continuation<? super T> $completion) {
        return null;
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000(\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0002\b\t\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0082\b\u0018\u00002\u00020\u0001B\u0017\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\b\u0010\u0004\u001a\u0004\u0018\u00010\u0005\u00a2\u0006\u0002\u0010\u0006J\t\u0010\u000b\u001a\u00020\u0003H\u00c6\u0003J\u000b\u0010\f\u001a\u0004\u0018\u00010\u0005H\u00c6\u0003J\u001f\u0010\r\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\n\b\u0002\u0010\u0004\u001a\u0004\u0018\u00010\u0005H\u00c6\u0001J\u0013\u0010\u000e\u001a\u00020\u000f2\b\u0010\u0010\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0011\u001a\u00020\u0012H\u00d6\u0001J\t\u0010\u0013\u001a\u00020\u0005H\u00d6\u0001R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0007\u0010\bR\u0013\u0010\u0004\u001a\u0004\u0018\u00010\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\t\u0010\n\u00a8\u0006\u0014"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$Candidate;", "", "content", "Lcom/jobpilot/automation/gemini/GeminiClient$Content;", "finishReason", "", "(Lcom/jobpilot/automation/gemini/GeminiClient$Content;Ljava/lang/String;)V", "getContent", "()Lcom/jobpilot/automation/gemini/GeminiClient$Content;", "getFinishReason", "()Ljava/lang/String;", "component1", "component2", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    static final class Candidate {
        @org.jetbrains.annotations.NotNull
        private final com.jobpilot.automation.gemini.GeminiClient.Content content = null;
        @org.jetbrains.annotations.Nullable
        private final java.lang.String finishReason = null;
        
        public Candidate(@org.jetbrains.annotations.NotNull
        com.jobpilot.automation.gemini.GeminiClient.Content content, @org.jetbrains.annotations.Nullable
        java.lang.String finishReason) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.Content getContent() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final java.lang.String getFinishReason() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.Content component1() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final java.lang.String component2() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.Candidate copy(@org.jetbrains.annotations.NotNull
        com.jobpilot.automation.gemini.GeminiClient.Content content, @org.jetbrains.annotations.Nullable
        java.lang.String finishReason) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0000\b\u0082\b\u0018\u00002\u00020\u0001B\u0013\u0012\f\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\u0002\u0010\u0005J\u000f\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u0019\u0010\t\u001a\u00020\u00002\u000e\b\u0002\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0001J\u0013\u0010\n\u001a\u00020\u000b2\b\u0010\f\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\r\u001a\u00020\u000eH\u00d6\u0001J\t\u0010\u000f\u001a\u00020\u0010H\u00d6\u0001R\u0017\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0006\u0010\u0007\u00a8\u0006\u0011"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$Content;", "", "parts", "", "Lcom/jobpilot/automation/gemini/GeminiClient$Part;", "(Ljava/util/List;)V", "getParts", "()Ljava/util/List;", "component1", "copy", "equals", "", "other", "hashCode", "", "toString", "", "app_debug"})
    static final class Content {
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Part> parts = null;
        
        public Content(@org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.gemini.GeminiClient.Part> parts) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Part> getParts() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Part> component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.Content copy(@org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.gemini.GeminiClient.Part> parts) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000 \n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0002\b\f\n\u0002\u0010\u000b\n\u0002\b\u0004\b\u0082\b\u0018\u00002\u00020\u0001B\u001d\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u0012\u0006\u0010\u0006\u001a\u00020\u0005\u00a2\u0006\u0002\u0010\u0007J\t\u0010\r\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u000e\u001a\u00020\u0005H\u00c6\u0003J\t\u0010\u000f\u001a\u00020\u0005H\u00c6\u0003J\'\u0010\u0010\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00052\b\b\u0002\u0010\u0006\u001a\u00020\u0005H\u00c6\u0001J\u0013\u0010\u0011\u001a\u00020\u00122\b\u0010\u0013\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0014\u001a\u00020\u0003H\u00d6\u0001J\t\u0010\u0015\u001a\u00020\u0005H\u00d6\u0001R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\b\u0010\tR\u0011\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\n\u0010\u000bR\u0011\u0010\u0006\u001a\u00020\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\f\u0010\u000b\u00a8\u0006\u0016"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$GeminiError;", "", "code", "", "message", "", "status", "(ILjava/lang/String;Ljava/lang/String;)V", "getCode", "()I", "getMessage", "()Ljava/lang/String;", "getStatus", "component1", "component2", "component3", "copy", "equals", "", "other", "hashCode", "toString", "app_debug"})
    static final class GeminiError {
        private final int code = 0;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String message = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String status = null;
        
        public GeminiError(int code, @org.jetbrains.annotations.NotNull
        java.lang.String message, @org.jetbrains.annotations.NotNull
        java.lang.String status) {
            super();
        }
        
        public final int getCode() {
            return 0;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getMessage() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getStatus() {
            return null;
        }
        
        public final int component1() {
            return 0;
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
        public final com.jobpilot.automation.gemini.GeminiClient.GeminiError copy(int code, @org.jetbrains.annotations.NotNull
        java.lang.String message, @org.jetbrains.annotations.NotNull
        java.lang.String status) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\u0003\n\u0002\b\u0003\u0018\u00002\u00060\u0001j\u0002`\u0002B#\u0012\u0006\u0010\u0003\u001a\u00020\u0004\u0012\b\b\u0002\u0010\u0005\u001a\u00020\u0006\u0012\n\b\u0002\u0010\u0007\u001a\u0004\u0018\u00010\b\u00a2\u0006\u0002\u0010\tR\u0011\u0010\u0005\u001a\u00020\u0006\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0005\u0010\n\u00a8\u0006\u000b"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$GeminiException;", "Ljava/lang/Exception;", "Lkotlin/Exception;", "message", "", "isRetryable", "", "cause", "", "(Ljava/lang/String;ZLjava/lang/Throwable;)V", "()Z", "app_debug"})
    public static final class GeminiException extends java.lang.Exception {
        private final boolean isRetryable = false;
        
        public GeminiException(@org.jetbrains.annotations.NotNull
        java.lang.String message, boolean isRetryable, @org.jetbrains.annotations.Nullable
        java.lang.Throwable cause) {
            super();
        }
        
        public final boolean isRetryable() {
            return false;
        }
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u00006\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\f\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0000\b\u0082\b\u0018\u00002\u00020\u0001B#\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\f\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00060\u0005\u0012\u0006\u0010\u0007\u001a\u00020\b\u00a2\u0006\u0002\u0010\tJ\t\u0010\u0010\u001a\u00020\u0003H\u00c6\u0003J\u000f\u0010\u0011\u001a\b\u0012\u0004\u0012\u00020\u00060\u0005H\u00c6\u0003J\t\u0010\u0012\u001a\u00020\bH\u00c6\u0003J-\u0010\u0013\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\u000e\b\u0002\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00060\u00052\b\b\u0002\u0010\u0007\u001a\u00020\bH\u00c6\u0001J\u0013\u0010\u0014\u001a\u00020\u00152\b\u0010\u0016\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0017\u001a\u00020\u0018H\u00d6\u0001J\t\u0010\u0019\u001a\u00020\u001aH\u00d6\u0001R\u0017\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00060\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\n\u0010\u000bR\u0011\u0010\u0007\u001a\u00020\b\u00a2\u0006\b\n\u0000\u001a\u0004\b\f\u0010\rR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\u000f\u00a8\u0006\u001b"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$GeminiRequest;", "", "systemInstruction", "Lcom/jobpilot/automation/gemini/GeminiClient$SystemInstruction;", "contents", "", "Lcom/jobpilot/automation/gemini/GeminiClient$Content;", "generationConfig", "Lcom/jobpilot/automation/gemini/GeminiClient$GenerationConfig;", "(Lcom/jobpilot/automation/gemini/GeminiClient$SystemInstruction;Ljava/util/List;Lcom/jobpilot/automation/gemini/GeminiClient$GenerationConfig;)V", "getContents", "()Ljava/util/List;", "getGenerationConfig", "()Lcom/jobpilot/automation/gemini/GeminiClient$GenerationConfig;", "getSystemInstruction", "()Lcom/jobpilot/automation/gemini/GeminiClient$SystemInstruction;", "component1", "component2", "component3", "copy", "equals", "", "other", "hashCode", "", "toString", "", "app_debug"})
    static final class GeminiRequest {
        @org.jetbrains.annotations.NotNull
        private final com.jobpilot.automation.gemini.GeminiClient.SystemInstruction systemInstruction = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Content> contents = null;
        @org.jetbrains.annotations.NotNull
        private final com.jobpilot.automation.gemini.GeminiClient.GenerationConfig generationConfig = null;
        
        public GeminiRequest(@org.jetbrains.annotations.NotNull
        com.jobpilot.automation.gemini.GeminiClient.SystemInstruction systemInstruction, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.gemini.GeminiClient.Content> contents, @org.jetbrains.annotations.NotNull
        com.jobpilot.automation.gemini.GeminiClient.GenerationConfig generationConfig) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.SystemInstruction getSystemInstruction() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Content> getContents() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.GenerationConfig getGenerationConfig() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.SystemInstruction component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Content> component2() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.GenerationConfig component3() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.GeminiRequest copy(@org.jetbrains.annotations.NotNull
        com.jobpilot.automation.gemini.GeminiClient.SystemInstruction systemInstruction, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.gemini.GeminiClient.Content> contents, @org.jetbrains.annotations.NotNull
        com.jobpilot.automation.gemini.GeminiClient.GenerationConfig generationConfig) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u00000\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\t\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0000\b\u0082\b\u0018\u00002\u00020\u0001B\u001f\u0012\u000e\u0010\u0002\u001a\n\u0012\u0004\u0012\u00020\u0004\u0018\u00010\u0003\u0012\b\u0010\u0005\u001a\u0004\u0018\u00010\u0006\u00a2\u0006\u0002\u0010\u0007J\u0011\u0010\f\u001a\n\u0012\u0004\u0012\u00020\u0004\u0018\u00010\u0003H\u00c6\u0003J\u000b\u0010\r\u001a\u0004\u0018\u00010\u0006H\u00c6\u0003J\'\u0010\u000e\u001a\u00020\u00002\u0010\b\u0002\u0010\u0002\u001a\n\u0012\u0004\u0012\u00020\u0004\u0018\u00010\u00032\n\b\u0002\u0010\u0005\u001a\u0004\u0018\u00010\u0006H\u00c6\u0001J\u0013\u0010\u000f\u001a\u00020\u00102\b\u0010\u0011\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0012\u001a\u00020\u0013H\u00d6\u0001J\t\u0010\u0014\u001a\u00020\u0015H\u00d6\u0001R\u0019\u0010\u0002\u001a\n\u0012\u0004\u0012\u00020\u0004\u0018\u00010\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\b\u0010\tR\u0013\u0010\u0005\u001a\u0004\u0018\u00010\u0006\u00a2\u0006\b\n\u0000\u001a\u0004\b\n\u0010\u000b\u00a8\u0006\u0016"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$GeminiResponse;", "", "candidates", "", "Lcom/jobpilot/automation/gemini/GeminiClient$Candidate;", "error", "Lcom/jobpilot/automation/gemini/GeminiClient$GeminiError;", "(Ljava/util/List;Lcom/jobpilot/automation/gemini/GeminiClient$GeminiError;)V", "getCandidates", "()Ljava/util/List;", "getError", "()Lcom/jobpilot/automation/gemini/GeminiClient$GeminiError;", "component1", "component2", "copy", "equals", "", "other", "hashCode", "", "toString", "", "app_debug"})
    static final class GeminiResponse {
        @org.jetbrains.annotations.Nullable
        private final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Candidate> candidates = null;
        @org.jetbrains.annotations.Nullable
        private final com.jobpilot.automation.gemini.GeminiClient.GeminiError error = null;
        
        public GeminiResponse(@org.jetbrains.annotations.Nullable
        java.util.List<com.jobpilot.automation.gemini.GeminiClient.Candidate> candidates, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.gemini.GeminiClient.GeminiError error) {
            super();
        }
        
        @org.jetbrains.annotations.Nullable
        public final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Candidate> getCandidates() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.gemini.GeminiClient.GeminiError getError() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Candidate> component1() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.gemini.GeminiClient.GeminiError component2() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.GeminiResponse copy(@org.jetbrains.annotations.Nullable
        java.util.List<com.jobpilot.automation.gemini.GeminiClient.Candidate> candidates, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.gemini.GeminiClient.GeminiError error) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000,\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0007\n\u0000\n\u0002\u0010\b\n\u0002\b\u000f\n\u0002\u0010\u000b\n\u0002\b\u0004\b\u0082\b\u0018\u00002\u00020\u0001B+\u0012\b\b\u0002\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u0012\b\b\u0002\u0010\u0006\u001a\u00020\u0007\u0012\b\b\u0002\u0010\b\u001a\u00020\t\u00a2\u0006\u0002\u0010\nJ\t\u0010\u0013\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0014\u001a\u00020\u0005H\u00c6\u0003J\t\u0010\u0015\u001a\u00020\u0007H\u00c6\u0003J\t\u0010\u0016\u001a\u00020\tH\u00c6\u0003J1\u0010\u0017\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00052\b\b\u0002\u0010\u0006\u001a\u00020\u00072\b\b\u0002\u0010\b\u001a\u00020\tH\u00c6\u0001J\u0013\u0010\u0018\u001a\u00020\u00192\b\u0010\u001a\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u001b\u001a\u00020\tH\u00d6\u0001J\t\u0010\u001c\u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\b\u001a\u00020\t\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\fR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\r\u0010\u000eR\u0011\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000f\u0010\u0010R\u0011\u0010\u0006\u001a\u00020\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0011\u0010\u0012\u00a8\u0006\u001d"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$GenerationConfig;", "", "responseMimeType", "", "responseSchema", "Lcom/google/gson/JsonObject;", "temperature", "", "maxOutputTokens", "", "(Ljava/lang/String;Lcom/google/gson/JsonObject;FI)V", "getMaxOutputTokens", "()I", "getResponseMimeType", "()Ljava/lang/String;", "getResponseSchema", "()Lcom/google/gson/JsonObject;", "getTemperature", "()F", "component1", "component2", "component3", "component4", "copy", "equals", "", "other", "hashCode", "toString", "app_debug"})
    static final class GenerationConfig {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String responseMimeType = null;
        @org.jetbrains.annotations.NotNull
        private final com.google.gson.JsonObject responseSchema = null;
        private final float temperature = 0.0F;
        private final int maxOutputTokens = 0;
        
        public GenerationConfig(@org.jetbrains.annotations.NotNull
        java.lang.String responseMimeType, @org.jetbrains.annotations.NotNull
        com.google.gson.JsonObject responseSchema, float temperature, int maxOutputTokens) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getResponseMimeType() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.google.gson.JsonObject getResponseSchema() {
            return null;
        }
        
        public final float getTemperature() {
            return 0.0F;
        }
        
        public final int getMaxOutputTokens() {
            return 0;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.google.gson.JsonObject component2() {
            return null;
        }
        
        public final float component3() {
            return 0.0F;
        }
        
        public final int component4() {
            return 0;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.GenerationConfig copy(@org.jetbrains.annotations.NotNull
        java.lang.String responseMimeType, @org.jetbrains.annotations.NotNull
        com.google.gson.JsonObject responseSchema, float temperature, int maxOutputTokens) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0006\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0082\b\u0018\u00002\u00020\u0001B\r\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0004J\t\u0010\u0007\u001a\u00020\u0003H\u00c6\u0003J\u0013\u0010\b\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u0003H\u00c6\u0001J\u0013\u0010\t\u001a\u00020\n2\b\u0010\u000b\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\f\u001a\u00020\rH\u00d6\u0001J\t\u0010\u000e\u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0005\u0010\u0006\u00a8\u0006\u000f"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$Part;", "", "text", "", "(Ljava/lang/String;)V", "getText", "()Ljava/lang/String;", "component1", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    static final class Part {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String text = null;
        
        public Part(@org.jetbrains.annotations.NotNull
        java.lang.String text) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getText() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.Part copy(@org.jetbrains.annotations.NotNull
        java.lang.String text) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u000f\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B%\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u0012\u0006\u0010\u0005\u001a\u00020\u0003\u0012\u0006\u0010\u0006\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0007J\t\u0010\r\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u000e\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u000f\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0010\u001a\u00020\u0003H\u00c6\u0003J1\u0010\u0011\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00032\b\b\u0002\u0010\u0006\u001a\u00020\u0003H\u00c6\u0001J\u0013\u0010\u0012\u001a\u00020\u00132\b\u0010\u0014\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0015\u001a\u00020\u0016H\u00d6\u0001J\t\u0010\u0017\u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\u0005\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\b\u0010\tR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\n\u0010\tR\u0011\u0010\u0006\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\tR\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\f\u0010\t\u00a8\u0006\u0018"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$RequestPayload;", "", "masterResumeJson", "", "targetJD", "benchmarkKeywordsJson", "roleMode", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", "getBenchmarkKeywordsJson", "()Ljava/lang/String;", "getMasterResumeJson", "getRoleMode", "getTargetJD", "component1", "component2", "component3", "component4", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class RequestPayload {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String masterResumeJson = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String targetJD = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String benchmarkKeywordsJson = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String roleMode = null;
        
        public RequestPayload(@org.jetbrains.annotations.NotNull
        java.lang.String masterResumeJson, @org.jetbrains.annotations.NotNull
        java.lang.String targetJD, @org.jetbrains.annotations.NotNull
        java.lang.String benchmarkKeywordsJson, @org.jetbrains.annotations.NotNull
        java.lang.String roleMode) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getMasterResumeJson() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getTargetJD() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getBenchmarkKeywordsJson() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getRoleMode() {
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
        public final java.lang.String component3() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component4() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.RequestPayload copy(@org.jetbrains.annotations.NotNull
        java.lang.String masterResumeJson, @org.jetbrains.annotations.NotNull
        java.lang.String targetJD, @org.jetbrains.annotations.NotNull
        java.lang.String benchmarkKeywordsJson, @org.jetbrains.annotations.NotNull
        java.lang.String roleMode) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0003\n\u0002\u0010 \n\u0002\b\u0016\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001BU\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u0012\u0006\u0010\u0005\u001a\u00020\u0003\u0012\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007\u0012\f\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007\u0012\f\u0010\t\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007\u0012\f\u0010\n\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007\u00a2\u0006\u0002\u0010\u000bJ\t\u0010\u0015\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0016\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0017\u001a\u00020\u0003H\u00c6\u0003J\u000f\u0010\u0018\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007H\u00c6\u0003J\u000f\u0010\u0019\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007H\u00c6\u0003J\u000f\u0010\u001a\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007H\u00c6\u0003J\u000f\u0010\u001b\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007H\u00c6\u0003Jg\u0010\u001c\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00032\u000e\b\u0002\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00030\u00072\u000e\b\u0002\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00030\u00072\u000e\b\u0002\u0010\t\u001a\b\u0012\u0004\u0012\u00020\u00030\u00072\u000e\b\u0002\u0010\n\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007H\u00c6\u0001J\u0013\u0010\u001d\u001a\u00020\u001e2\b\u0010\u001f\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010 \u001a\u00020!H\u00d6\u0001J\t\u0010\"\u001a\u00020\u0003H\u00d6\u0001R\u0017\u0010\t\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\f\u0010\rR\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\u000fR\u0017\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0010\u0010\rR\u0017\u0010\n\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0011\u0010\rR\u0017\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\rR\u0011\u0010\u0005\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0013\u0010\u000fR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0014\u0010\u000f\u00a8\u0006#"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$ResponsePayload;", "", "tailoredResumeJson", "", "coldEmailJson", "referralDraftJson", "keywordsMatched", "", "gaps", "changeLog", "jdRedFlags", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;Ljava/util/List;Ljava/util/List;Ljava/util/List;)V", "getChangeLog", "()Ljava/util/List;", "getColdEmailJson", "()Ljava/lang/String;", "getGaps", "getJdRedFlags", "getKeywordsMatched", "getReferralDraftJson", "getTailoredResumeJson", "component1", "component2", "component3", "component4", "component5", "component6", "component7", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class ResponsePayload {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String tailoredResumeJson = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String coldEmailJson = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String referralDraftJson = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> keywordsMatched = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> gaps = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> changeLog = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> jdRedFlags = null;
        
        public ResponsePayload(@org.jetbrains.annotations.NotNull
        java.lang.String tailoredResumeJson, @org.jetbrains.annotations.NotNull
        java.lang.String coldEmailJson, @org.jetbrains.annotations.NotNull
        java.lang.String referralDraftJson, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> keywordsMatched, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> gaps, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> changeLog, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> jdRedFlags) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getTailoredResumeJson() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getColdEmailJson() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getReferralDraftJson() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getKeywordsMatched() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getGaps() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getChangeLog() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getJdRedFlags() {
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
        public final java.lang.String component3() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> component4() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> component5() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> component6() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> component7() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.ResponsePayload copy(@org.jetbrains.annotations.NotNull
        java.lang.String tailoredResumeJson, @org.jetbrains.annotations.NotNull
        java.lang.String coldEmailJson, @org.jetbrains.annotations.NotNull
        java.lang.String referralDraftJson, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> keywordsMatched, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> gaps, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> changeLog, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> jdRedFlags) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0000\b\u0082\b\u0018\u00002\u00020\u0001B\u0013\u0012\f\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\u0002\u0010\u0005J\u000f\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u0019\u0010\t\u001a\u00020\u00002\u000e\b\u0002\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0001J\u0013\u0010\n\u001a\u00020\u000b2\b\u0010\f\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\r\u001a\u00020\u000eH\u00d6\u0001J\t\u0010\u000f\u001a\u00020\u0010H\u00d6\u0001R\u0017\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0006\u0010\u0007\u00a8\u0006\u0011"}, d2 = {"Lcom/jobpilot/automation/gemini/GeminiClient$SystemInstruction;", "", "parts", "", "Lcom/jobpilot/automation/gemini/GeminiClient$Part;", "(Ljava/util/List;)V", "getParts", "()Ljava/util/List;", "component1", "copy", "equals", "", "other", "hashCode", "", "toString", "", "app_debug"})
    static final class SystemInstruction {
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Part> parts = null;
        
        public SystemInstruction(@org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.gemini.GeminiClient.Part> parts) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Part> getParts() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.gemini.GeminiClient.Part> component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.gemini.GeminiClient.SystemInstruction copy(@org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.gemini.GeminiClient.Part> parts) {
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