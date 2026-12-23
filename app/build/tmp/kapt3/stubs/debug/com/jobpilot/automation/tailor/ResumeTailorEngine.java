package com.jobpilot.automation.tailor;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000b\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\b\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u0006\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0004\u0018\u00002\u00020\u0001:\u0002$%B%\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u0012\u0006\u0010\u0006\u001a\u00020\u0007\u0012\u0006\u0010\b\u001a\u00020\t\u00a2\u0006\u0002\u0010\nJ\u0010\u0010\u000f\u001a\u00020\u00102\u0006\u0010\u0011\u001a\u00020\u0012H\u0002J\u0018\u0010\u0013\u001a\u00020\u00142\u0006\u0010\u0015\u001a\u00020\u00102\u0006\u0010\u0016\u001a\u00020\u0010H\u0002J\u0010\u0010\u0017\u001a\u00020\u00102\u0006\u0010\u0018\u001a\u00020\u0019H\u0002J\u0018\u0010\u001a\u001a\u00020\u00102\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u0011\u001a\u00020\u0012H\u0002J\u0010\u0010\u001b\u001a\u00020\u001c2\u0006\u0010\u0011\u001a\u00020\u0012H\u0002J\u0010\u0010\u001d\u001a\u00020\u00142\u0006\u0010\u001e\u001a\u00020\u0010H\u0002J\u0016\u0010\u001f\u001a\u00020 2\u0006\u0010!\u001a\u00020\"H\u0086@\u00a2\u0006\u0002\u0010#R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0007X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\fX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\b\u001a\u00020\tX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\r\u001a\u00020\u000eX\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006&"}, d2 = {"Lcom/jobpilot/automation/tailor/ResumeTailorEngine;", "", "context", "Landroid/content/Context;", "keywordBenchmarker", "Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker;", "geminiClient", "Lcom/jobpilot/automation/gemini/GeminiClient;", "pdfBuilder", "Lcom/jobpilot/automation/pdf/PdfBuilder;", "(Landroid/content/Context;Lcom/jobpilot/automation/benchmarker/KeywordBenchmarker;Lcom/jobpilot/automation/gemini/GeminiClient;Lcom/jobpilot/automation/pdf/PdfBuilder;)V", "gson", "Lcom/google/gson/Gson;", "vault", "Lcom/jobpilot/data/prefs/EncryptedPrefsVault;", "buildMasterResumeJson", "", "profile", "Lcom/jobpilot/data/db/entities/ResumeProfileEntity;", "calculateMonthsBetween", "", "start", "end", "detectRoleFamily", "job", "Lcom/jobpilot/data/db/entities/JobEntity;", "detectRoleMode", "estimateExperienceYears", "", "extractMonth", "dateStr", "tailorResume", "Lcom/jobpilot/automation/tailor/ResumeTailorEngine$TailoredResumeResult;", "request", "Lcom/jobpilot/automation/tailor/ResumeTailorEngine$TailorRequest;", "(Lcom/jobpilot/automation/tailor/ResumeTailorEngine$TailorRequest;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "TailorRequest", "TailoredResumeResult", "app_debug"})
public final class ResumeTailorEngine {
    @org.jetbrains.annotations.NotNull
    private final android.content.Context context = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.benchmarker.KeywordBenchmarker keywordBenchmarker = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.gemini.GeminiClient geminiClient = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.automation.pdf.PdfBuilder pdfBuilder = null;
    @org.jetbrains.annotations.NotNull
    private final com.google.gson.Gson gson = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.prefs.EncryptedPrefsVault vault = null;
    
    public ResumeTailorEngine(@org.jetbrains.annotations.NotNull
    android.content.Context context, @org.jetbrains.annotations.NotNull
    com.jobpilot.automation.benchmarker.KeywordBenchmarker keywordBenchmarker, @org.jetbrains.annotations.NotNull
    com.jobpilot.automation.gemini.GeminiClient geminiClient, @org.jetbrains.annotations.NotNull
    com.jobpilot.automation.pdf.PdfBuilder pdfBuilder) {
        super();
    }
    
    @org.jetbrains.annotations.Nullable
    public final java.lang.Object tailorResume(@org.jetbrains.annotations.NotNull
    com.jobpilot.automation.tailor.ResumeTailorEngine.TailorRequest request, @org.jetbrains.annotations.NotNull
    kotlin.coroutines.Continuation<? super com.jobpilot.automation.tailor.ResumeTailorEngine.TailoredResumeResult> $completion) {
        return null;
    }
    
    private final java.lang.String detectRoleFamily(com.jobpilot.data.db.entities.JobEntity job) {
        return null;
    }
    
    private final java.lang.String detectRoleMode(com.jobpilot.data.db.entities.JobEntity job, com.jobpilot.data.db.entities.ResumeProfileEntity profile) {
        return null;
    }
    
    private final double estimateExperienceYears(com.jobpilot.data.db.entities.ResumeProfileEntity profile) {
        return 0.0;
    }
    
    private final int calculateMonthsBetween(java.lang.String start, java.lang.String end) {
        return 0;
    }
    
    private final int extractMonth(java.lang.String dateStr) {
        return 0;
    }
    
    private final java.lang.String buildMasterResumeJson(com.jobpilot.data.db.entities.ResumeProfileEntity profile) {
        return null;
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000,\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\t\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000e\n\u0000\b\u0086\b\u0018\u00002\u00020\u0001B\u0015\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\u0002\u0010\u0006J\t\u0010\u000b\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\f\u001a\u00020\u0005H\u00c6\u0003J\u001d\u0010\r\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u0005H\u00c6\u0001J\u0013\u0010\u000e\u001a\u00020\u000f2\b\u0010\u0010\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0011\u001a\u00020\u0012H\u00d6\u0001J\t\u0010\u0013\u001a\u00020\u0014H\u00d6\u0001R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0007\u0010\bR\u0011\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\t\u0010\n\u00a8\u0006\u0015"}, d2 = {"Lcom/jobpilot/automation/tailor/ResumeTailorEngine$TailorRequest;", "", "job", "Lcom/jobpilot/data/db/entities/JobEntity;", "resumeProfile", "Lcom/jobpilot/data/db/entities/ResumeProfileEntity;", "(Lcom/jobpilot/data/db/entities/JobEntity;Lcom/jobpilot/data/db/entities/ResumeProfileEntity;)V", "getJob", "()Lcom/jobpilot/data/db/entities/JobEntity;", "getResumeProfile", "()Lcom/jobpilot/data/db/entities/ResumeProfileEntity;", "component1", "component2", "copy", "equals", "", "other", "hashCode", "", "toString", "", "app_debug"})
    public static final class TailorRequest {
        @org.jetbrains.annotations.NotNull
        private final com.jobpilot.data.db.entities.JobEntity job = null;
        @org.jetbrains.annotations.NotNull
        private final com.jobpilot.data.db.entities.ResumeProfileEntity resumeProfile = null;
        
        public TailorRequest(@org.jetbrains.annotations.NotNull
        com.jobpilot.data.db.entities.JobEntity job, @org.jetbrains.annotations.NotNull
        com.jobpilot.data.db.entities.ResumeProfileEntity resumeProfile) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.data.db.entities.JobEntity getJob() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.data.db.entities.ResumeProfileEntity getResumeProfile() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.data.db.entities.JobEntity component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.data.db.entities.ResumeProfileEntity component2() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.tailor.ResumeTailorEngine.TailorRequest copy(@org.jetbrains.annotations.NotNull
        com.jobpilot.data.db.entities.JobEntity job, @org.jetbrains.annotations.NotNull
        com.jobpilot.data.db.entities.ResumeProfileEntity resumeProfile) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000(\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010 \n\u0002\b\u001b\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B]\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\f\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005\u0012\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005\u0012\f\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005\u0012\f\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005\u0012\u0006\u0010\t\u001a\u00020\u0003\u0012\u0006\u0010\n\u001a\u00020\u0003\u0012\u0006\u0010\u000b\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\fJ\t\u0010\u0017\u001a\u00020\u0003H\u00c6\u0003J\u000f\u0010\u0018\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005H\u00c6\u0003J\u000f\u0010\u0019\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005H\u00c6\u0003J\u000f\u0010\u001a\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005H\u00c6\u0003J\u000f\u0010\u001b\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005H\u00c6\u0003J\t\u0010\u001c\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u001d\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u001e\u001a\u00020\u0003H\u00c6\u0003Jq\u0010\u001f\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\u000e\b\u0002\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00030\u00052\u000e\b\u0002\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00030\u00052\u000e\b\u0002\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00030\u00052\u000e\b\u0002\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00030\u00052\b\b\u0002\u0010\t\u001a\u00020\u00032\b\b\u0002\u0010\n\u001a\u00020\u00032\b\b\u0002\u0010\u000b\u001a\u00020\u0003H\u00c6\u0001J\u0013\u0010 \u001a\u00020!2\b\u0010\"\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010#\u001a\u00020$H\u00d6\u0001J\t\u0010%\u001a\u00020\u0003H\u00d6\u0001R\u0017\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\r\u0010\u000eR\u0011\u0010\t\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000f\u0010\u0010R\u0017\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0011\u0010\u000eR\u0017\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\u000eR\u0017\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00030\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0013\u0010\u000eR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0014\u0010\u0010R\u0011\u0010\n\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0015\u0010\u0010R\u0011\u0010\u000b\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0016\u0010\u0010\u00a8\u0006&"}, d2 = {"Lcom/jobpilot/automation/tailor/ResumeTailorEngine$TailoredResumeResult;", "", "pdfPath", "", "keywordsMatched", "", "gaps", "changeLog", "jdRedFlags", "coldEmail", "referralDraft", "tailoredResumeJson", "(Ljava/lang/String;Ljava/util/List;Ljava/util/List;Ljava/util/List;Ljava/util/List;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", "getChangeLog", "()Ljava/util/List;", "getColdEmail", "()Ljava/lang/String;", "getGaps", "getJdRedFlags", "getKeywordsMatched", "getPdfPath", "getReferralDraft", "getTailoredResumeJson", "component1", "component2", "component3", "component4", "component5", "component6", "component7", "component8", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class TailoredResumeResult {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String pdfPath = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> keywordsMatched = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> gaps = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> changeLog = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> jdRedFlags = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String coldEmail = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String referralDraft = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String tailoredResumeJson = null;
        
        public TailoredResumeResult(@org.jetbrains.annotations.NotNull
        java.lang.String pdfPath, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> keywordsMatched, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> gaps, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> changeLog, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> jdRedFlags, @org.jetbrains.annotations.NotNull
        java.lang.String coldEmail, @org.jetbrains.annotations.NotNull
        java.lang.String referralDraft, @org.jetbrains.annotations.NotNull
        java.lang.String tailoredResumeJson) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getPdfPath() {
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
        public final java.lang.String getColdEmail() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getReferralDraft() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getTailoredResumeJson() {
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
        public final java.util.List<java.lang.String> component3() {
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
        public final com.jobpilot.automation.tailor.ResumeTailorEngine.TailoredResumeResult copy(@org.jetbrains.annotations.NotNull
        java.lang.String pdfPath, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> keywordsMatched, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> gaps, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> changeLog, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> jdRedFlags, @org.jetbrains.annotations.NotNull
        java.lang.String coldEmail, @org.jetbrains.annotations.NotNull
        java.lang.String referralDraft, @org.jetbrains.annotations.NotNull
        java.lang.String tailoredResumeJson) {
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