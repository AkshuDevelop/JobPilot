package com.jobpilot.automation.webview;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000~\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u000e\n\u0002\b\b\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\b\n\u0002\u0010 \n\u0002\b\u000f\u0018\u00002\u00020\u0001:\u0005?@ABCB-\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u0012\u0006\u0010\u0006\u001a\u00020\u0007\u0012\u0006\u0010\b\u001a\u00020\t\u0012\u0006\u0010\n\u001a\u00020\u000b\u00a2\u0006\u0002\u0010\fJ\u0010\u0010\u001c\u001a\u00020\u00182\u0006\u0010\u001d\u001a\u00020\u001eH\u0002J\u000e\u0010\u001f\u001a\u00020\u00182\u0006\u0010 \u001a\u00020!J\b\u0010\"\u001a\u00020!H\u0002J\b\u0010#\u001a\u00020!H\u0002J\u0018\u0010$\u001a\u00020!2\u0006\u0010%\u001a\u00020\u000e2\u0006\u0010 \u001a\u00020!H\u0002J\u0010\u0010&\u001a\u00020!2\u0006\u0010\u001d\u001a\u00020\u001eH\u0002J\b\u0010\'\u001a\u00020!H\u0002J\u0006\u0010(\u001a\u00020\u001bJ\u0010\u0010)\u001a\u00020*2\u0006\u0010+\u001a\u00020,H\u0002J\u001e\u0010-\u001a\u00020\u001e2\u0006\u0010%\u001a\u00020\u000e2\u0006\u0010 \u001a\u00020!H\u0082@\u00a2\u0006\u0002\u0010.J\u0010\u0010/\u001a\u00020!2\u0006\u0010 \u001a\u00020!H\u0002J\b\u00100\u001a\u00020\u0018H\u0002J\u000e\u00101\u001a\u00020\u00182\u0006\u00102\u001a\u00020!J\u0016\u00103\u001a\u00020\u000e2\f\u00104\u001a\b\u0012\u0004\u0012\u00020,05H\u0002J\u0010\u00106\u001a\u00020\u00182\u0006\u00107\u001a\u00020!H\u0002J\u000e\u00108\u001a\u00020!2\u0006\u00109\u001a\u00020!J\u001a\u0010:\u001a\u00020\u00182\u0012\u0010;\u001a\u000e\u0012\u0004\u0012\u00020\u0015\u0012\u0004\u0012\u00020\u00180\u0017J\u001a\u0010<\u001a\u00020\u00182\u0012\u0010;\u001a\u000e\u0012\u0004\u0012\u00020\u000e\u0012\u0004\u0012\u00020\u00180\u0017J\u001a\u0010=\u001a\u00020\u00182\u0012\u0010;\u001a\u000e\u0012\u0004\u0012\u00020\u001b\u0012\u0004\u0012\u00020\u00180\u0017J\b\u0010>\u001a\u00020\u0018H\u0002R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0010\u0010\r\u001a\u0004\u0018\u00010\u000eX\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u0016\u0010\u000f\u001a\n \u0011*\u0004\u0018\u00010\u00100\u0010X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\b\u001a\u00020\tX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0012\u001a\u00020\u0013X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0014\u001a\u00020\u0015X\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u001c\u0010\u0016\u001a\u0010\u0012\u0004\u0012\u00020\u0015\u0012\u0004\u0012\u00020\u0018\u0018\u00010\u0017X\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u001c\u0010\u0019\u001a\u0010\u0012\u0004\u0012\u00020\u000e\u0012\u0004\u0012\u00020\u0018\u0018\u00010\u0017X\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u001c\u0010\u001a\u001a\u0010\u0012\u0004\u0012\u00020\u001b\u0012\u0004\u0012\u00020\u0018\u0018\u00010\u0017X\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u000e\u0010\n\u001a\u00020\u000bX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0007X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006D"}, d2 = {"Lcom/jobpilot/automation/webview/SmartApplyWebView;", "", "context", "Landroid/content/Context;", "activity", "Landroid/app/Activity;", "webView", "Landroid/webkit/WebView;", "geminiClient", "Lcom/jobpilot/automation/gemini/GeminiClient;", "resumeProfile", "Lcom/jobpilot/data/db/entities/ResumeProfileEntity;", "(Landroid/content/Context;Landroid/app/Activity;Landroid/webkit/WebView;Lcom/jobpilot/automation/gemini/GeminiClient;Lcom/jobpilot/data/db/entities/ResumeProfileEntity;)V", "currentFormFields", "Lcom/jobpilot/automation/webview/SmartApplyWebView$FormFields;", "executor", "Ljava/util/concurrent/ExecutorService;", "kotlin.jvm.PlatformType", "gson", "Lcom/google/gson/Gson;", "isFilling", "", "onFillComplete", "Lkotlin/Function1;", "", "onFormDetected", "onScreenshotReady", "Landroid/graphics/Bitmap;", "applyFilledFields", "filled", "Lcom/jobpilot/automation/webview/SmartApplyWebView$FilledFormFields;", "autoFillWithAI", "jobDescription", "", "buildEducationText", "buildExperienceText", "buildFieldFillPrompt", "formFields", "buildFillScript", "buildSkillsText", "captureScreenshot", "classifyField", "Lcom/jobpilot/automation/webview/SmartApplyWebView$FieldType;", "field", "Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;", "fillFieldsWithAI", "(Lcom/jobpilot/automation/webview/SmartApplyWebView$FormFields;Ljava/lang/String;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "generateCoverLetter", "injectFieldDetectionScript", "loadUrl", "url", "mapFieldsToResumeData", "fields", "", "parseFieldDetectionResult", "jsonResult", "saveAsPdf", "fileName", "setOnFillComplete", "listener", "setOnFormDetected", "setOnScreenshotReady", "setupWebView", "DetectedField", "FieldType", "FilledFormFields", "FormFields", "WebAppInterface", "app_debug"})
public final class SmartApplyWebView {
    @org.jetbrains.annotations.NotNull
    private final android.content.Context context = null;
    @org.jetbrains.annotations.NotNull
    private final android.app.Activity activity = null;
    @org.jetbrains.annotations.NotNull
    private final android.webkit.WebView webView = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.gemini.GeminiClient geminiClient = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.db.entities.ResumeProfileEntity resumeProfile = null;
    @org.jetbrains.annotations.NotNull
    private final com.google.gson.Gson gson = null;
    private final java.util.concurrent.ExecutorService executor = null;
    @org.jetbrains.annotations.Nullable
    private kotlin.jvm.functions.Function1<? super com.jobpilot.automation.webview.SmartApplyWebView.FormFields, kotlin.Unit> onFormDetected;
    @org.jetbrains.annotations.Nullable
    private kotlin.jvm.functions.Function1<? super java.lang.Boolean, kotlin.Unit> onFillComplete;
    @org.jetbrains.annotations.Nullable
    private kotlin.jvm.functions.Function1<? super android.graphics.Bitmap, kotlin.Unit> onScreenshotReady;
    @org.jetbrains.annotations.Nullable
    private com.jobpilot.automation.webview.SmartApplyWebView.FormFields currentFormFields;
    private boolean isFilling = false;
    
    public SmartApplyWebView(@org.jetbrains.annotations.NotNull
    android.content.Context context, @org.jetbrains.annotations.NotNull
    android.app.Activity activity, @org.jetbrains.annotations.NotNull
    android.webkit.WebView webView, @org.jetbrains.annotations.NotNull
    com.jobpilot.automation.gemini.GeminiClient geminiClient, @org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.ResumeProfileEntity resumeProfile) {
        super();
    }
    
    private final void setupWebView() {
    }
    
    public final void loadUrl(@org.jetbrains.annotations.NotNull
    java.lang.String url) {
    }
    
    public final void setOnFormDetected(@org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super com.jobpilot.automation.webview.SmartApplyWebView.FormFields, kotlin.Unit> listener) {
    }
    
    public final void setOnFillComplete(@org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super java.lang.Boolean, kotlin.Unit> listener) {
    }
    
    public final void setOnScreenshotReady(@org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super android.graphics.Bitmap, kotlin.Unit> listener) {
    }
    
    private final void injectFieldDetectionScript() {
    }
    
    private final void parseFieldDetectionResult(java.lang.String jsonResult) {
    }
    
    private final com.jobpilot.automation.webview.SmartApplyWebView.FormFields mapFieldsToResumeData(java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> fields) {
        return null;
    }
    
    private final com.jobpilot.automation.webview.SmartApplyWebView.FieldType classifyField(com.jobpilot.automation.webview.SmartApplyWebView.DetectedField field) {
        return null;
    }
    
    public final void autoFillWithAI(@org.jetbrains.annotations.NotNull
    java.lang.String jobDescription) {
    }
    
    private final java.lang.Object fillFieldsWithAI(com.jobpilot.automation.webview.SmartApplyWebView.FormFields formFields, java.lang.String jobDescription, kotlin.coroutines.Continuation<? super com.jobpilot.automation.webview.SmartApplyWebView.FilledFormFields> $completion) {
        return null;
    }
    
    private final java.lang.String buildFieldFillPrompt(com.jobpilot.automation.webview.SmartApplyWebView.FormFields formFields, java.lang.String jobDescription) {
        return null;
    }
    
    private final java.lang.String buildEducationText() {
        return null;
    }
    
    private final java.lang.String buildExperienceText() {
        return null;
    }
    
    private final java.lang.String buildSkillsText() {
        return null;
    }
    
    private final java.lang.String generateCoverLetter(java.lang.String jobDescription) {
        return null;
    }
    
    private final void applyFilledFields(com.jobpilot.automation.webview.SmartApplyWebView.FilledFormFields filled) {
    }
    
    private final java.lang.String buildFillScript(com.jobpilot.automation.webview.SmartApplyWebView.FilledFormFields filled) {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final android.graphics.Bitmap captureScreenshot() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.lang.String saveAsPdf(@org.jetbrains.annotations.NotNull
    java.lang.String fileName) {
        return null;
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\b\n\u0002\u0010\u000b\n\u0002\b\u001f\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B]\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u0012\u0006\u0010\u0005\u001a\u00020\u0003\u0012\u0006\u0010\u0006\u001a\u00020\u0003\u0012\u0006\u0010\u0007\u001a\u00020\u0003\u0012\u0006\u0010\b\u001a\u00020\u0003\u0012\u0006\u0010\t\u001a\u00020\u0003\u0012\u0006\u0010\n\u001a\u00020\u0003\u0012\u0006\u0010\u000b\u001a\u00020\f\u0012\u0006\u0010\r\u001a\u00020\f\u0012\u0006\u0010\u000e\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u000fJ\t\u0010\u001d\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u001e\u001a\u00020\fH\u00c6\u0003J\t\u0010\u001f\u001a\u00020\u0003H\u00c6\u0003J\t\u0010 \u001a\u00020\u0003H\u00c6\u0003J\t\u0010!\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\"\u001a\u00020\u0003H\u00c6\u0003J\t\u0010#\u001a\u00020\u0003H\u00c6\u0003J\t\u0010$\u001a\u00020\u0003H\u00c6\u0003J\t\u0010%\u001a\u00020\u0003H\u00c6\u0003J\t\u0010&\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\'\u001a\u00020\fH\u00c6\u0003Jw\u0010(\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00032\b\b\u0002\u0010\u0006\u001a\u00020\u00032\b\b\u0002\u0010\u0007\u001a\u00020\u00032\b\b\u0002\u0010\b\u001a\u00020\u00032\b\b\u0002\u0010\t\u001a\u00020\u00032\b\b\u0002\u0010\n\u001a\u00020\u00032\b\b\u0002\u0010\u000b\u001a\u00020\f2\b\b\u0002\u0010\r\u001a\u00020\f2\b\b\u0002\u0010\u000e\u001a\u00020\u0003H\u00c6\u0001J\u0013\u0010)\u001a\u00020\f2\b\u0010*\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010+\u001a\u00020,H\u00d6\u0001J\t\u0010-\u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\t\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0010\u0010\u0011R\u0011\u0010\u0005\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\u0011R\u0011\u0010\b\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0013\u0010\u0011R\u0011\u0010\u0006\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0014\u0010\u0011R\u0011\u0010\u0007\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0015\u0010\u0011R\u0011\u0010\u000b\u001a\u00020\f\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0016\u0010\u0017R\u0011\u0010\u000e\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0018\u0010\u0011R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0019\u0010\u0011R\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u001a\u0010\u0011R\u0011\u0010\n\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u001b\u0010\u0011R\u0011\u0010\r\u001a\u00020\f\u00a2\u0006\b\n\u0000\u001a\u0004\b\u001c\u0010\u0017\u00a8\u0006."}, d2 = {"Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;", "", "tag", "", "type", "id", "name", "placeholder", "label", "ariaLabel", "value", "required", "", "visible", "selector", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ZZLjava/lang/String;)V", "getAriaLabel", "()Ljava/lang/String;", "getId", "getLabel", "getName", "getPlaceholder", "getRequired", "()Z", "getSelector", "getTag", "getType", "getValue", "getVisible", "component1", "component10", "component11", "component2", "component3", "component4", "component5", "component6", "component7", "component8", "component9", "copy", "equals", "other", "hashCode", "", "toString", "app_debug"})
    public static final class DetectedField {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String tag = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String type = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String id = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String name = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String placeholder = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String label = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String ariaLabel = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String value = null;
        private final boolean required = false;
        private final boolean visible = false;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String selector = null;
        
        public DetectedField(@org.jetbrains.annotations.NotNull
        java.lang.String tag, @org.jetbrains.annotations.NotNull
        java.lang.String type, @org.jetbrains.annotations.NotNull
        java.lang.String id, @org.jetbrains.annotations.NotNull
        java.lang.String name, @org.jetbrains.annotations.NotNull
        java.lang.String placeholder, @org.jetbrains.annotations.NotNull
        java.lang.String label, @org.jetbrains.annotations.NotNull
        java.lang.String ariaLabel, @org.jetbrains.annotations.NotNull
        java.lang.String value, boolean required, boolean visible, @org.jetbrains.annotations.NotNull
        java.lang.String selector) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getTag() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getType() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getId() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getName() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getPlaceholder() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getLabel() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getAriaLabel() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getValue() {
            return null;
        }
        
        public final boolean getRequired() {
            return false;
        }
        
        public final boolean getVisible() {
            return false;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getSelector() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component1() {
            return null;
        }
        
        public final boolean component10() {
            return false;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component11() {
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
        public final java.lang.String component5() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component6() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component7() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component8() {
            return null;
        }
        
        public final boolean component9() {
            return false;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField copy(@org.jetbrains.annotations.NotNull
        java.lang.String tag, @org.jetbrains.annotations.NotNull
        java.lang.String type, @org.jetbrains.annotations.NotNull
        java.lang.String id, @org.jetbrains.annotations.NotNull
        java.lang.String name, @org.jetbrains.annotations.NotNull
        java.lang.String placeholder, @org.jetbrains.annotations.NotNull
        java.lang.String label, @org.jetbrains.annotations.NotNull
        java.lang.String ariaLabel, @org.jetbrains.annotations.NotNull
        java.lang.String value, boolean required, boolean visible, @org.jetbrains.annotations.NotNull
        java.lang.String selector) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\f\n\u0002\u0018\u0002\n\u0002\u0010\u0010\n\u0002\b\u000f\b\u0086\u0081\u0002\u0018\u00002\b\u0012\u0004\u0012\u00020\u00000\u0001B\u0007\b\u0002\u00a2\u0006\u0002\u0010\u0002j\u0002\b\u0003j\u0002\b\u0004j\u0002\b\u0005j\u0002\b\u0006j\u0002\b\u0007j\u0002\b\bj\u0002\b\tj\u0002\b\nj\u0002\b\u000bj\u0002\b\fj\u0002\b\rj\u0002\b\u000ej\u0002\b\u000f\u00a8\u0006\u0010"}, d2 = {"Lcom/jobpilot/automation/webview/SmartApplyWebView$FieldType;", "", "(Ljava/lang/String;I)V", "NAME", "EMAIL", "PHONE", "LINKEDIN", "GITHUB", "PORTFOLIO", "LOCATION", "EDUCATION", "EXPERIENCE", "SKILLS", "COVER_LETTER", "RESUME_UPLOAD", "OTHER", "app_debug"})
    public static enum FieldType {
        /*public static final*/ NAME /* = new NAME() */,
        /*public static final*/ EMAIL /* = new EMAIL() */,
        /*public static final*/ PHONE /* = new PHONE() */,
        /*public static final*/ LINKEDIN /* = new LINKEDIN() */,
        /*public static final*/ GITHUB /* = new GITHUB() */,
        /*public static final*/ PORTFOLIO /* = new PORTFOLIO() */,
        /*public static final*/ LOCATION /* = new LOCATION() */,
        /*public static final*/ EDUCATION /* = new EDUCATION() */,
        /*public static final*/ EXPERIENCE /* = new EXPERIENCE() */,
        /*public static final*/ SKILLS /* = new SKILLS() */,
        /*public static final*/ COVER_LETTER /* = new COVER_LETTER() */,
        /*public static final*/ RESUME_UPLOAD /* = new RESUME_UPLOAD() */,
        /*public static final*/ OTHER /* = new OTHER() */;
        
        FieldType() {
        }
        
        @org.jetbrains.annotations.NotNull
        public static kotlin.enums.EnumEntries<com.jobpilot.automation.webview.SmartApplyWebView.FieldType> getEntries() {
            return null;
        }
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b$\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B]\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u0012\u0006\u0010\u0005\u001a\u00020\u0003\u0012\u0006\u0010\u0006\u001a\u00020\u0003\u0012\u0006\u0010\u0007\u001a\u00020\u0003\u0012\u0006\u0010\b\u001a\u00020\u0003\u0012\u0006\u0010\t\u001a\u00020\u0003\u0012\u0006\u0010\n\u001a\u00020\u0003\u0012\u0006\u0010\u000b\u001a\u00020\u0003\u0012\u0006\u0010\f\u001a\u00020\u0003\u0012\u0006\u0010\r\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u000eJ\t\u0010\u001b\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u001c\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u001d\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u001e\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u001f\u001a\u00020\u0003H\u00c6\u0003J\t\u0010 \u001a\u00020\u0003H\u00c6\u0003J\t\u0010!\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\"\u001a\u00020\u0003H\u00c6\u0003J\t\u0010#\u001a\u00020\u0003H\u00c6\u0003J\t\u0010$\u001a\u00020\u0003H\u00c6\u0003J\t\u0010%\u001a\u00020\u0003H\u00c6\u0003Jw\u0010&\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00032\b\b\u0002\u0010\u0006\u001a\u00020\u00032\b\b\u0002\u0010\u0007\u001a\u00020\u00032\b\b\u0002\u0010\b\u001a\u00020\u00032\b\b\u0002\u0010\t\u001a\u00020\u00032\b\b\u0002\u0010\n\u001a\u00020\u00032\b\b\u0002\u0010\u000b\u001a\u00020\u00032\b\b\u0002\u0010\f\u001a\u00020\u00032\b\b\u0002\u0010\r\u001a\u00020\u0003H\u00c6\u0001J\u0013\u0010\'\u001a\u00020(2\b\u0010)\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010*\u001a\u00020+H\u00d6\u0001J\t\u0010,\u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\r\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000f\u0010\u0010R\u0011\u0010\n\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0011\u0010\u0010R\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\u0010R\u0011\u0010\u000b\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0013\u0010\u0010R\u0011\u0010\u0007\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0014\u0010\u0010R\u0011\u0010\u0006\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0015\u0010\u0010R\u0011\u0010\t\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0016\u0010\u0010R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0017\u0010\u0010R\u0011\u0010\u0005\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0018\u0010\u0010R\u0011\u0010\b\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0019\u0010\u0010R\u0011\u0010\f\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u001a\u0010\u0010\u00a8\u0006-"}, d2 = {"Lcom/jobpilot/automation/webview/SmartApplyWebView$FilledFormFields;", "", "name", "", "email", "phone", "linkedin", "github", "portfolio", "location", "education", "experience", "skills", "coverLetter", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", "getCoverLetter", "()Ljava/lang/String;", "getEducation", "getEmail", "getExperience", "getGithub", "getLinkedin", "getLocation", "getName", "getPhone", "getPortfolio", "getSkills", "component1", "component10", "component11", "component2", "component3", "component4", "component5", "component6", "component7", "component8", "component9", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class FilledFormFields {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String name = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String email = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String phone = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String linkedin = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String github = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String portfolio = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String location = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String education = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String experience = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String skills = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String coverLetter = null;
        
        public FilledFormFields(@org.jetbrains.annotations.NotNull
        java.lang.String name, @org.jetbrains.annotations.NotNull
        java.lang.String email, @org.jetbrains.annotations.NotNull
        java.lang.String phone, @org.jetbrains.annotations.NotNull
        java.lang.String linkedin, @org.jetbrains.annotations.NotNull
        java.lang.String github, @org.jetbrains.annotations.NotNull
        java.lang.String portfolio, @org.jetbrains.annotations.NotNull
        java.lang.String location, @org.jetbrains.annotations.NotNull
        java.lang.String education, @org.jetbrains.annotations.NotNull
        java.lang.String experience, @org.jetbrains.annotations.NotNull
        java.lang.String skills, @org.jetbrains.annotations.NotNull
        java.lang.String coverLetter) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getName() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getEmail() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getPhone() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getLinkedin() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getGithub() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getPortfolio() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getLocation() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getEducation() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getExperience() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getSkills() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getCoverLetter() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component10() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component11() {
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
        public final java.lang.String component5() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component6() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component7() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component8() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component9() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.webview.SmartApplyWebView.FilledFormFields copy(@org.jetbrains.annotations.NotNull
        java.lang.String name, @org.jetbrains.annotations.NotNull
        java.lang.String email, @org.jetbrains.annotations.NotNull
        java.lang.String phone, @org.jetbrains.annotations.NotNull
        java.lang.String linkedin, @org.jetbrains.annotations.NotNull
        java.lang.String github, @org.jetbrains.annotations.NotNull
        java.lang.String portfolio, @org.jetbrains.annotations.NotNull
        java.lang.String location, @org.jetbrains.annotations.NotNull
        java.lang.String education, @org.jetbrains.annotations.NotNull
        java.lang.String experience, @org.jetbrains.annotations.NotNull
        java.lang.String skills, @org.jetbrains.annotations.NotNull
        java.lang.String coverLetter) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000.\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0007\n\u0002\u0010!\n\u0002\b.\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B\u00b1\u0001\u0012\n\b\u0002\u0010\u0002\u001a\u0004\u0018\u00010\u0003\u0012\n\b\u0002\u0010\u0004\u001a\u0004\u0018\u00010\u0003\u0012\n\b\u0002\u0010\u0005\u001a\u0004\u0018\u00010\u0003\u0012\n\b\u0002\u0010\u0006\u001a\u0004\u0018\u00010\u0003\u0012\n\b\u0002\u0010\u0007\u001a\u0004\u0018\u00010\u0003\u0012\n\b\u0002\u0010\b\u001a\u0004\u0018\u00010\u0003\u0012\n\b\u0002\u0010\t\u001a\u0004\u0018\u00010\u0003\u0012\u000e\b\u0002\u0010\n\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b\u0012\u000e\b\u0002\u0010\f\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b\u0012\u000e\b\u0002\u0010\r\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b\u0012\n\b\u0002\u0010\u000e\u001a\u0004\u0018\u00010\u0003\u0012\n\b\u0002\u0010\u000f\u001a\u0004\u0018\u00010\u0003\u0012\u000e\b\u0002\u0010\u0010\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b\u00a2\u0006\u0002\u0010\u0011J\u000b\u0010+\u001a\u0004\u0018\u00010\u0003H\u00c6\u0003J\u000f\u0010,\u001a\b\u0012\u0004\u0012\u00020\u00030\u000bH\u00c6\u0003J\u000b\u0010-\u001a\u0004\u0018\u00010\u0003H\u00c6\u0003J\u000b\u0010.\u001a\u0004\u0018\u00010\u0003H\u00c6\u0003J\u000f\u0010/\u001a\b\u0012\u0004\u0012\u00020\u00030\u000bH\u00c6\u0003J\u000b\u00100\u001a\u0004\u0018\u00010\u0003H\u00c6\u0003J\u000b\u00101\u001a\u0004\u0018\u00010\u0003H\u00c6\u0003J\u000b\u00102\u001a\u0004\u0018\u00010\u0003H\u00c6\u0003J\u000b\u00103\u001a\u0004\u0018\u00010\u0003H\u00c6\u0003J\u000b\u00104\u001a\u0004\u0018\u00010\u0003H\u00c6\u0003J\u000b\u00105\u001a\u0004\u0018\u00010\u0003H\u00c6\u0003J\u000f\u00106\u001a\b\u0012\u0004\u0012\u00020\u00030\u000bH\u00c6\u0003J\u000f\u00107\u001a\b\u0012\u0004\u0012\u00020\u00030\u000bH\u00c6\u0003J\u00b5\u0001\u00108\u001a\u00020\u00002\n\b\u0002\u0010\u0002\u001a\u0004\u0018\u00010\u00032\n\b\u0002\u0010\u0004\u001a\u0004\u0018\u00010\u00032\n\b\u0002\u0010\u0005\u001a\u0004\u0018\u00010\u00032\n\b\u0002\u0010\u0006\u001a\u0004\u0018\u00010\u00032\n\b\u0002\u0010\u0007\u001a\u0004\u0018\u00010\u00032\n\b\u0002\u0010\b\u001a\u0004\u0018\u00010\u00032\n\b\u0002\u0010\t\u001a\u0004\u0018\u00010\u00032\u000e\b\u0002\u0010\n\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b2\u000e\b\u0002\u0010\f\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b2\u000e\b\u0002\u0010\r\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b2\n\b\u0002\u0010\u000e\u001a\u0004\u0018\u00010\u00032\n\b\u0002\u0010\u000f\u001a\u0004\u0018\u00010\u00032\u000e\b\u0002\u0010\u0010\u001a\b\u0012\u0004\u0012\u00020\u00030\u000bH\u00c6\u0001J\u0013\u00109\u001a\u00020:2\b\u0010\u0010\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010;\u001a\u00020<H\u00d6\u0001J\u0006\u0010=\u001a\u00020>J\t\u0010?\u001a\u00020>H\u00d6\u0001R\u001c\u0010\u000e\u001a\u0004\u0018\u00010\u0003X\u0086\u000e\u00a2\u0006\u000e\n\u0000\u001a\u0004\b\u0012\u0010\u0013\"\u0004\b\u0014\u0010\u0015R\u0017\u0010\n\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0016\u0010\u0017R\u001c\u0010\u0004\u001a\u0004\u0018\u00010\u0003X\u0086\u000e\u00a2\u0006\u000e\n\u0000\u001a\u0004\b\u0018\u0010\u0013\"\u0004\b\u0019\u0010\u0015R\u0017\u0010\f\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b\u00a2\u0006\b\n\u0000\u001a\u0004\b\u001a\u0010\u0017R\u001c\u0010\u0007\u001a\u0004\u0018\u00010\u0003X\u0086\u000e\u00a2\u0006\u000e\n\u0000\u001a\u0004\b\u001b\u0010\u0013\"\u0004\b\u001c\u0010\u0015R\u001c\u0010\u0006\u001a\u0004\u0018\u00010\u0003X\u0086\u000e\u00a2\u0006\u000e\n\u0000\u001a\u0004\b\u001d\u0010\u0013\"\u0004\b\u001e\u0010\u0015R\u001c\u0010\t\u001a\u0004\u0018\u00010\u0003X\u0086\u000e\u00a2\u0006\u000e\n\u0000\u001a\u0004\b\u001f\u0010\u0013\"\u0004\b \u0010\u0015R\u001c\u0010\u0002\u001a\u0004\u0018\u00010\u0003X\u0086\u000e\u00a2\u0006\u000e\n\u0000\u001a\u0004\b!\u0010\u0013\"\u0004\b\"\u0010\u0015R\u0017\u0010\u0010\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b\u00a2\u0006\b\n\u0000\u001a\u0004\b#\u0010\u0017R\u001c\u0010\u0005\u001a\u0004\u0018\u00010\u0003X\u0086\u000e\u00a2\u0006\u000e\n\u0000\u001a\u0004\b$\u0010\u0013\"\u0004\b%\u0010\u0015R\u001c\u0010\b\u001a\u0004\u0018\u00010\u0003X\u0086\u000e\u00a2\u0006\u000e\n\u0000\u001a\u0004\b&\u0010\u0013\"\u0004\b\'\u0010\u0015R\u001c\u0010\u000f\u001a\u0004\u0018\u00010\u0003X\u0086\u000e\u00a2\u0006\u000e\n\u0000\u001a\u0004\b(\u0010\u0013\"\u0004\b)\u0010\u0015R\u0017\u0010\r\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b\u00a2\u0006\b\n\u0000\u001a\u0004\b*\u0010\u0017\u00a8\u0006@"}, d2 = {"Lcom/jobpilot/automation/webview/SmartApplyWebView$FormFields;", "", "name", "Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;", "email", "phone", "linkedin", "github", "portfolio", "location", "education", "", "experience", "skills", "coverLetter", "resumeUpload", "other", "(Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;Ljava/util/List;Ljava/util/List;Ljava/util/List;Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;Ljava/util/List;)V", "getCoverLetter", "()Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;", "setCoverLetter", "(Lcom/jobpilot/automation/webview/SmartApplyWebView$DetectedField;)V", "getEducation", "()Ljava/util/List;", "getEmail", "setEmail", "getExperience", "getGithub", "setGithub", "getLinkedin", "setLinkedin", "getLocation", "setLocation", "getName", "setName", "getOther", "getPhone", "setPhone", "getPortfolio", "setPortfolio", "getResumeUpload", "setResumeUpload", "getSkills", "component1", "component10", "component11", "component12", "component13", "component2", "component3", "component4", "component5", "component6", "component7", "component8", "component9", "copy", "equals", "", "hashCode", "", "toJson", "", "toString", "app_debug"})
    public static final class FormFields {
        @org.jetbrains.annotations.Nullable
        private com.jobpilot.automation.webview.SmartApplyWebView.DetectedField name;
        @org.jetbrains.annotations.Nullable
        private com.jobpilot.automation.webview.SmartApplyWebView.DetectedField email;
        @org.jetbrains.annotations.Nullable
        private com.jobpilot.automation.webview.SmartApplyWebView.DetectedField phone;
        @org.jetbrains.annotations.Nullable
        private com.jobpilot.automation.webview.SmartApplyWebView.DetectedField linkedin;
        @org.jetbrains.annotations.Nullable
        private com.jobpilot.automation.webview.SmartApplyWebView.DetectedField github;
        @org.jetbrains.annotations.Nullable
        private com.jobpilot.automation.webview.SmartApplyWebView.DetectedField portfolio;
        @org.jetbrains.annotations.Nullable
        private com.jobpilot.automation.webview.SmartApplyWebView.DetectedField location;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> education = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> experience = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> skills = null;
        @org.jetbrains.annotations.Nullable
        private com.jobpilot.automation.webview.SmartApplyWebView.DetectedField coverLetter;
        @org.jetbrains.annotations.Nullable
        private com.jobpilot.automation.webview.SmartApplyWebView.DetectedField resumeUpload;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> other = null;
        
        public FormFields(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField name, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField email, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField phone, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField linkedin, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField github, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField portfolio, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField location, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> education, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> experience, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> skills, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField coverLetter, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField resumeUpload, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> other) {
            super();
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField getName() {
            return null;
        }
        
        public final void setName(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField p0) {
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField getEmail() {
            return null;
        }
        
        public final void setEmail(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField p0) {
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField getPhone() {
            return null;
        }
        
        public final void setPhone(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField p0) {
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField getLinkedin() {
            return null;
        }
        
        public final void setLinkedin(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField p0) {
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField getGithub() {
            return null;
        }
        
        public final void setGithub(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField p0) {
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField getPortfolio() {
            return null;
        }
        
        public final void setPortfolio(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField p0) {
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField getLocation() {
            return null;
        }
        
        public final void setLocation(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField p0) {
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> getEducation() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> getExperience() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> getSkills() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField getCoverLetter() {
            return null;
        }
        
        public final void setCoverLetter(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField p0) {
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField getResumeUpload() {
            return null;
        }
        
        public final void setResumeUpload(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField p0) {
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> getOther() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String toJson() {
            return null;
        }
        
        public FormFields() {
            super();
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> component10() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField component11() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField component12() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> component13() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField component2() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField component3() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField component4() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField component5() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField component6() {
            return null;
        }
        
        @org.jetbrains.annotations.Nullable
        public final com.jobpilot.automation.webview.SmartApplyWebView.DetectedField component7() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> component8() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> component9() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.webview.SmartApplyWebView.FormFields copy(@org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField name, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField email, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField phone, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField linkedin, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField github, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField portfolio, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField location, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> education, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> experience, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> skills, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField coverLetter, @org.jetbrains.annotations.Nullable
        com.jobpilot.automation.webview.SmartApplyWebView.DetectedField resumeUpload, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.webview.SmartApplyWebView.DetectedField> other) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\u0018\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0010\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\b\u0086\u0004\u0018\u00002\u00020\u0001B\u0005\u00a2\u0006\u0002\u0010\u0002J\u0010\u0010\u0003\u001a\u00020\u00042\u0006\u0010\u0005\u001a\u00020\u0006H\u0007\u00a8\u0006\u0007"}, d2 = {"Lcom/jobpilot/automation/webview/SmartApplyWebView$WebAppInterface;", "", "(Lcom/jobpilot/automation/webview/SmartApplyWebView;)V", "postMessage", "", "message", "", "app_debug"})
    public final class WebAppInterface {
        
        public WebAppInterface() {
            super();
        }
        
        @android.webkit.JavascriptInterface
        public final void postMessage(@org.jetbrains.annotations.NotNull
        java.lang.String message) {
        }
    }
}