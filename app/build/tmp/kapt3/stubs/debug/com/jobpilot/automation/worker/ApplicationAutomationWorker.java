package com.jobpilot.automation.worker;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000n\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\t\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\u000b\n\u0002\b\u0005\u0018\u0000 \'2\u00020\u0001:\u0001\'B\u0015\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\u0002\u0010\u0006J\u000e\u0010\u0011\u001a\u00020\u0012H\u0096@\u00a2\u0006\u0002\u0010\u0013J\u0012\u0010\u0014\u001a\u0004\u0018\u00010\u00152\u0006\u0010\u0016\u001a\u00020\u0017H\u0002J\u0012\u0010\u0018\u001a\u0004\u0018\u00010\u00192\u0006\u0010\u001a\u001a\u00020\u0017H\u0002J.\u0010\u001b\u001a\u00020\u001c2\u0006\u0010\u001d\u001a\u00020\u00152\u0006\u0010\u001e\u001a\u00020\u001f2\u0006\u0010 \u001a\u00020!2\u0006\u0010\"\u001a\u00020#H\u0082@\u00a2\u0006\u0002\u0010$J\u0018\u0010%\u001a\u00020\u001c2\u0006\u0010\u0016\u001a\u00020\u00172\u0006\u0010&\u001a\u00020!H\u0002R\u000e\u0010\u0007\u001a\u00020\bX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\nX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\fX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\r\u001a\u00020\u000eX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000f\u001a\u00020\u0010X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006("}, d2 = {"Lcom/jobpilot/automation/worker/ApplicationAutomationWorker;", "Landroidx/work/CoroutineWorker;", "context", "Landroid/content/Context;", "params", "Landroidx/work/WorkerParameters;", "(Landroid/content/Context;Landroidx/work/WorkerParameters;)V", "geminiClient", "Lcom/jobpilot/automation/gemini/GeminiClient;", "keywordBenchmarker", "Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker;", "pdfBuilder", "Lcom/jobpilot/automation/pdf/PdfBuilder;", "resumeTailorEngine", "Lcom/jobpilot/automation/tailor/ResumeTailorEngine;", "vault", "Lcom/jobpilot/data/prefs/EncryptedPrefsVault;", "doWork", "Landroidx/work/ListenableWorker$Result;", "(Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "loadJobEntity", "Lcom/jobpilot/data/db/entities/JobEntity;", "jobId", "", "loadResumeProfileEntity", "Lcom/jobpilot/data/db/entities/ResumeProfileEntity;", "profileId", "sendEmailApplication", "", "job", "tailorResult", "Lcom/jobpilot/automation/tailor/ResumeTailorEngine$TailoredResumeResult;", "recruiterEmail", "", "isReferral", "", "(Lcom/jobpilot/data/db/entities/JobEntity;Lcom/jobpilot/automation/tailor/ResumeTailorEngine$TailoredResumeResult;Ljava/lang/String;ZLkotlin/coroutines/Continuation;)Ljava/lang/Object;", "updateApplicationStatus", "segment", "Companion", "app_debug"})
public final class ApplicationAutomationWorker extends androidx.work.CoroutineWorker {
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.prefs.EncryptedPrefsVault vault = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.gemini.GeminiClient geminiClient = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.benchmarker.KeywordBenchmarker keywordBenchmarker = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.pdf.PdfBuilder pdfBuilder = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.tailor.ResumeTailorEngine resumeTailorEngine = null;
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String WORK_NAME = "application_automation";
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String INPUT_JOB_ID = "job_id";
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String INPUT_RESUME_PROFILE_ID = "resume_profile_id";
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String INPUT_APPLY_METHOD = "apply_method";
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String INPUT_RECRUITER_EMAIL = "recruiter_email";
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String INPUT_APPLICATION_URL = "application_url";
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String INPUT_IS_REFERRAL = "is_referral";
    @org.jetbrains.annotations.NotNull
    public static final java.lang.String OUTPUT_PDF_PATH = "pdf_path";
    @org.jetbrains.annotations.NotNull
    private static final java.lang.String OUTPUT_KEYWORDS_MATCHED = "keywords_matched";
    @org.jetbrains.annotations.NotNull
    private static final java.lang.String OUTPUT_GAPS = "gaps";
    @org.jetbrains.annotations.NotNull
    private static final java.lang.String OUTPUT_CHANGE_LOG = "change_log";
    @org.jetbrains.annotations.NotNull
    private static final java.lang.String OUTPUT_JD_RED_FLAGS = "jd_red_flags";
    @org.jetbrains.annotations.NotNull
    private static final java.lang.String OUTPUT_COLD_EMAIL = "cold_email";
    @org.jetbrains.annotations.NotNull
    private static final java.lang.String OUTPUT_REFERRAL_DRAFT = "referral_draft";
    @org.jetbrains.annotations.NotNull
    private static final java.lang.String OUTPUT_RESULT = "result";
    @org.jetbrains.annotations.NotNull
    private static final java.lang.String OUTPUT_ERROR = "error";
    @org.jetbrains.annotations.NotNull
    public static final com.jobpilot.automation.worker.ApplicationAutomationWorker.Companion Companion = null;
    
    public ApplicationAutomationWorker(@org.jetbrains.annotations.NotNull
    android.content.Context context, @org.jetbrains.annotations.NotNull
    androidx.work.WorkerParameters params) {
        super(null, null);
    }
    
    @java.lang.Override
    @org.jetbrains.annotations.Nullable
    public java.lang.Object doWork(@org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super androidx.work.ListenableWorker.Result> $completion) {
        return null;
    }
    
    private final java.lang.Object sendEmailApplication(com.jobpilot.data.db.entities.JobEntity job, com.jobpilot.automation.tailor.ResumeTailorEngine.TailoredResumeResult tailorResult, java.lang.String recruiterEmail, boolean isReferral, kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    private final com.jobpilot.data.db.entities.JobEntity loadJobEntity(long jobId) {
        return null;
    }
    
    private final com.jobpilot.data.db.entities.ResumeProfileEntity loadResumeProfileEntity(long profileId) {
        return null;
    }
    
    private final void updateApplicationStatus(long jobId, java.lang.String segment) {
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000.\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0010\u000e\n\u0002\b\u0019\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\t\n\u0002\b\u0005\n\u0002\u0010\u000b\n\u0000\b\u0086\u0003\u0018\u00002\u00020\u0001B\u0007\b\u0002\u00a2\u0006\u0002\u0010\u0002JH\u0010\u001d\u001a\u00020\u001e2\u0006\u0010\u001f\u001a\u00020 2\u0006\u0010!\u001a\u00020\"2\u0006\u0010#\u001a\u00020\"2\u0006\u0010$\u001a\u00020\u00042\n\b\u0002\u0010%\u001a\u0004\u0018\u00010\u00042\n\b\u0002\u0010&\u001a\u0004\u0018\u00010\u00042\b\b\u0002\u0010\'\u001a\u00020(R\u000e\u0010\u0003\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0005\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\b\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u0014\u0010\n\u001a\u00020\u0004X\u0086D\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\fR\u0014\u0010\r\u001a\u00020\u0004X\u0086D\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\fR\u0014\u0010\u000f\u001a\u00020\u0004X\u0086D\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0010\u0010\fR\u0014\u0010\u0011\u001a\u00020\u0004X\u0086D\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\fR\u0014\u0010\u0013\u001a\u00020\u0004X\u0086D\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0014\u0010\fR\u0014\u0010\u0015\u001a\u00020\u0004X\u0086D\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0016\u0010\fR\u000e\u0010\u0017\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000R\u0014\u0010\u0018\u001a\u00020\u0004X\u0086D\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0019\u0010\fR\u0014\u0010\u001a\u001a\u00020\u0004X\u0086D\u00a2\u0006\b\n\u0000\u001a\u0004\b\u001b\u0010\fR\u000e\u0010\u001c\u001a\u00020\u0004X\u0086T\u00a2\u0006\u0002\n\u0000\u00a8\u0006)"}, d2 = {"Lcom/jobpilot/automation/worker/ApplicationAutomationWorker$Companion;", "", "()V", "INPUT_APPLICATION_URL", "", "INPUT_APPLY_METHOD", "INPUT_IS_REFERRAL", "INPUT_JOB_ID", "INPUT_RECRUITER_EMAIL", "INPUT_RESUME_PROFILE_ID", "OUTPUT_CHANGE_LOG", "getOUTPUT_CHANGE_LOG", "()Ljava/lang/String;", "OUTPUT_COLD_EMAIL", "getOUTPUT_COLD_EMAIL", "OUTPUT_ERROR", "getOUTPUT_ERROR", "OUTPUT_GAPS", "getOUTPUT_GAPS", "OUTPUT_JD_RED_FLAGS", "getOUTPUT_JD_RED_FLAGS", "OUTPUT_KEYWORDS_MATCHED", "getOUTPUT_KEYWORDS_MATCHED", "OUTPUT_PDF_PATH", "OUTPUT_REFERRAL_DRAFT", "getOUTPUT_REFERRAL_DRAFT", "OUTPUT_RESULT", "getOUTPUT_RESULT", "WORK_NAME", "enqueue", "", "context", "Landroid/content/Context;", "jobId", "", "resumeProfileId", "applyMethod", "recruiterEmail", "applicationUrl", "isReferral", "", "app_debug"})
    public static final class Companion {
        
        private Companion() {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getOUTPUT_KEYWORDS_MATCHED() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getOUTPUT_GAPS() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getOUTPUT_CHANGE_LOG() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getOUTPUT_JD_RED_FLAGS() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getOUTPUT_COLD_EMAIL() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getOUTPUT_REFERRAL_DRAFT() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getOUTPUT_RESULT() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getOUTPUT_ERROR() {
            return null;
        }
        
        public final void enqueue(@org.jetbrains.annotations.NotNull
        android.content.Context context, long jobId, long resumeProfileId, @org.jetbrains.annotations.NotNull
        java.lang.String applyMethod, @org.jetbrains.annotations.Nullable
        java.lang.String recruiterEmail, @org.jetbrains.annotations.Nullable
        java.lang.String applicationUrl, boolean isReferral) {
        }
    }
}