package com.jobpilot.automation.pdf;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\u008e\u0001\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0007\n\u0000\n\u0002\u0018\u0002\n\u0002\b\f\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u000e\n\u0002\b\u0002\n\u0002\u0010\u0006\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010 \n\u0002\b\u0002\n\u0002\u0010!\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0011\u0018\u00002\u00020\u0001:\u0007KLMNOPQB\r\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0004J#\u0010\u0016\u001a\u00020\u00172\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u0010\u001c\u001a\u00020\u001d\u00a2\u0006\u0002\u0010\u001eJ\u0010\u0010\u001f\u001a\u00020 2\u0006\u0010\u0018\u001a\u00020\u0019H\u0002J\u0018\u0010!\u001a\u00020\"2\u0006\u0010#\u001a\u00020$2\u0006\u0010\u0018\u001a\u00020\u0019H\u0002J4\u0010%\u001a\u00020\b2\u0006\u0010&\u001a\u00020\'2\f\u0010(\u001a\b\u0012\u0004\u0012\u00020\u001d0)2\u0006\u0010*\u001a\u00020\b2\f\u0010+\u001a\b\u0012\u0004\u0012\u00020\u001d0,H\u0002JN\u0010-\u001a\u00020\b2\u0006\u0010&\u001a\u00020\'2\f\u0010.\u001a\b\u0012\u0004\u0012\u00020\u001d0)2\u0006\u0010/\u001a\u0002002\u0006\u0010\u0005\u001a\u00020\u00062\u0006\u0010\f\u001a\u00020\u00062\u0006\u00101\u001a\u00020\b2\u0006\u0010*\u001a\u00020\b2\u0006\u00102\u001a\u00020\bH\u0002J4\u00103\u001a\u00020\b2\u0006\u0010&\u001a\u00020\'2\f\u00104\u001a\b\u0012\u0004\u0012\u0002050)2\u0006\u0010*\u001a\u00020\b2\f\u0010+\u001a\b\u0012\u0004\u0012\u00020\u001d0,H\u0002J4\u00106\u001a\u00020\b2\u0006\u0010&\u001a\u00020\'2\f\u00107\u001a\b\u0012\u0004\u0012\u0002080)2\u0006\u0010*\u001a\u00020\b2\f\u0010+\u001a\b\u0012\u0004\u0012\u00020\u001d0,H\u0002J\u0018\u00109\u001a\u00020\b2\u0006\u0010&\u001a\u00020\'2\u0006\u0010*\u001a\u00020\bH\u0002J4\u0010:\u001a\u00020\b2\u0006\u0010&\u001a\u00020\'2\f\u0010;\u001a\b\u0012\u0004\u0012\u00020<0)2\u0006\u0010*\u001a\u00020\b2\f\u0010+\u001a\b\u0012\u0004\u0012\u00020\u001d0,H\u0002J \u0010=\u001a\u00020\b2\u0006\u0010&\u001a\u00020\'2\u0006\u0010>\u001a\u00020\u001d2\u0006\u0010*\u001a\u00020\bH\u0002J.\u0010?\u001a\u00020\b2\u0006\u0010&\u001a\u00020\'2\u0006\u0010@\u001a\u00020A2\u0006\u0010*\u001a\u00020\b2\f\u0010+\u001a\b\u0012\u0004\u0012\u00020\u001d0,H\u0002J.\u0010B\u001a\u00020\b2\u0006\u0010&\u001a\u00020\'2\u0006\u0010C\u001a\u00020\u001d2\u0006\u0010*\u001a\u00020\b2\f\u0010+\u001a\b\u0012\u0004\u0012\u00020\u001d0,H\u0002J8\u0010D\u001a\u00020\b2\u0006\u0010&\u001a\u00020\'2\u0006\u0010E\u001a\u00020\u001d2\u0006\u0010F\u001a\u00020\u00062\u0006\u00101\u001a\u00020\b2\u0006\u0010*\u001a\u00020\b2\u0006\u00102\u001a\u00020\bH\u0002J\u0010\u0010G\u001a\u00020\u001d2\u0006\u0010H\u001a\u00020\u001dH\u0002J\u0018\u0010I\u001a\u00020\u001d2\u0006\u0010J\u001a\u00020\u001d2\u0006\u0010\u001c\u001a\u00020\u001dH\u0002R\u000e\u0010\u0005\u001a\u00020\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\bX\u0082D\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\nX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\f\u001a\u00020\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\r\u001a\u00020\bX\u0082D\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000e\u001a\u00020\bX\u0082D\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000f\u001a\u00020\bX\u0082D\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0010\u001a\u00020\bX\u0082D\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0011\u001a\u00020\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0012\u001a\u00020\bX\u0082D\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0013\u001a\u00020\bX\u0082D\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0014\u001a\u00020\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0015\u001a\u00020\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006R"}, d2 = {"Lcom/jobpilot/automation/pdf/PdfBuilder;", "", "context", "Landroid/content/Context;", "(Landroid/content/Context;)V", "bodyPaint", "Landroid/text/TextPaint;", "contentWidth", "", "dateFormat", "Ljava/text/SimpleDateFormat;", "headingPaint", "linkPaint", "marginBottom", "marginLeft", "marginRight", "marginTop", "namePaint", "pageHeight", "pageWidth", "smallPaint", "subheadingPaint", "buildResumePdf", "Ljava/io/File;", "profile", "Lcom/jobpilot/data/db/entities/ResumeProfileEntity;", "result", "error/NonExistentClass", "targetRole", "", "(Lcom/jobpilot/data/db/entities/ResumeProfileEntity;Lerror/NonExistentClass;Ljava/lang/String;)Ljava/io/File;", "calculateExperienceYears", "", "detectRoleMode", "Lcom/jobpilot/automation/pdf/PdfBuilder$RoleMode;", "tailored", "Lcom/jobpilot/automation/pdf/PdfBuilder$TailoredResumeData;", "drawCertificationsSection", "canvas", "Landroid/graphics/Canvas;", "certifications", "", "y", "changeLog", "", "drawContactLine", "parts", "contact", "Lcom/jobpilot/automation/pdf/PdfBuilder$ContactInfo;", "x", "maxWidth", "drawEducationSection", "education", "Lcom/jobpilot/automation/pdf/PdfBuilder$EducationItem;", "drawExperienceSection", "experience", "Lcom/jobpilot/automation/pdf/PdfBuilder$ExperienceItem;", "drawHorizontalRule", "drawProjectsSection", "projects", "Lcom/jobpilot/automation/pdf/PdfBuilder$ProjectItem;", "drawSectionHeader", "title", "drawSkillsSection", "skills", "Lcom/jobpilot/automation/pdf/PdfBuilder$SkillsData;", "drawSummarySection", "summary", "drawText", "text", "paint", "formatDate", "dateStr", "generateFileName", "fullName", "ContactInfo", "EducationItem", "ExperienceItem", "ProjectItem", "RoleMode", "SkillsData", "TailoredResumeData", "app_debug"})
public final class PdfBuilder {
    @org.jetbrains.annotations.NotNull
    private final android.content.Context context = null;
    private final float pageWidth = 595.28F;
    private final float pageHeight = 841.89F;
    private final float marginLeft = 43.2F;
    private final float marginRight = 43.2F;
    private final float marginTop = 43.2F;
    private final float marginBottom = 43.2F;
    private final float contentWidth = 0.0F;
    @org.jetbrains.annotations.NotNull
    private final android.text.TextPaint namePaint = null;
    @org.jetbrains.annotations.NotNull
    private final android.text.TextPaint headingPaint = null;
    @org.jetbrains.annotations.NotNull
    private final android.text.TextPaint subheadingPaint = null;
    @org.jetbrains.annotations.NotNull
    private final android.text.TextPaint bodyPaint = null;
    @org.jetbrains.annotations.NotNull
    private final android.text.TextPaint linkPaint = null;
    @org.jetbrains.annotations.NotNull
    private final android.text.TextPaint smallPaint = null;
    @org.jetbrains.annotations.NotNull
    private final java.text.SimpleDateFormat dateFormat = null;
    
    public PdfBuilder(@org.jetbrains.annotations.NotNull
    android.content.Context context) {
        super();
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.io.File buildResumePdf(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.ResumeProfileEntity profile, @org.jetbrains.annotations.NotNull
    error.NonExistentClass result, @org.jetbrains.annotations.NotNull
    java.lang.String targetRole) {
        return null;
    }
    
    private final float drawText(android.graphics.Canvas canvas, java.lang.String text, android.text.TextPaint paint, float x, float y, float maxWidth) {
        return 0.0F;
    }
    
    private final float drawContactLine(android.graphics.Canvas canvas, java.util.List<java.lang.String> parts, com.jobpilot.automation.pdf.PdfBuilder.ContactInfo contact, android.text.TextPaint bodyPaint, android.text.TextPaint linkPaint, float x, float y, float maxWidth) {
        return 0.0F;
    }
    
    private final float drawHorizontalRule(android.graphics.Canvas canvas, float y) {
        return 0.0F;
    }
    
    private final float drawSectionHeader(android.graphics.Canvas canvas, java.lang.String title, float y) {
        return 0.0F;
    }
    
    private final float drawSummarySection(android.graphics.Canvas canvas, java.lang.String summary, float y, java.util.List<java.lang.String> changeLog) {
        return 0.0F;
    }
    
    private final float drawEducationSection(android.graphics.Canvas canvas, java.util.List<com.jobpilot.automation.pdf.PdfBuilder.EducationItem> education, float y, java.util.List<java.lang.String> changeLog) {
        return 0.0F;
    }
    
    private final float drawExperienceSection(android.graphics.Canvas canvas, java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ExperienceItem> experience, float y, java.util.List<java.lang.String> changeLog) {
        return 0.0F;
    }
    
    private final float drawProjectsSection(android.graphics.Canvas canvas, java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ProjectItem> projects, float y, java.util.List<java.lang.String> changeLog) {
        return 0.0F;
    }
    
    private final float drawSkillsSection(android.graphics.Canvas canvas, com.jobpilot.automation.pdf.PdfBuilder.SkillsData skills, float y, java.util.List<java.lang.String> changeLog) {
        return 0.0F;
    }
    
    private final float drawCertificationsSection(android.graphics.Canvas canvas, java.util.List<java.lang.String> certifications, float y, java.util.List<java.lang.String> changeLog) {
        return 0.0F;
    }
    
    private final java.lang.String formatDate(java.lang.String dateStr) {
        return null;
    }
    
    private final java.lang.String generateFileName(java.lang.String fullName, java.lang.String targetRole) {
        return null;
    }
    
    private final com.jobpilot.automation.pdf.PdfBuilder.RoleMode detectRoleMode(com.jobpilot.automation.pdf.PdfBuilder.TailoredResumeData tailored, com.jobpilot.data.db.entities.ResumeProfileEntity profile) {
        return null;
    }
    
    private final double calculateExperienceYears(com.jobpilot.data.db.entities.ResumeProfileEntity profile) {
        return 0.0;
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0018\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B=\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u0012\u0006\u0010\u0005\u001a\u00020\u0003\u0012\u0006\u0010\u0006\u001a\u00020\u0003\u0012\u0006\u0010\u0007\u001a\u00020\u0003\u0012\u0006\u0010\b\u001a\u00020\u0003\u0012\u0006\u0010\t\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\nJ\t\u0010\u0013\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0014\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0015\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0016\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0017\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0018\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0019\u001a\u00020\u0003H\u00c6\u0003JO\u0010\u001a\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00032\b\b\u0002\u0010\u0006\u001a\u00020\u00032\b\b\u0002\u0010\u0007\u001a\u00020\u00032\b\b\u0002\u0010\b\u001a\u00020\u00032\b\b\u0002\u0010\t\u001a\u00020\u0003H\u00c6\u0001J\u0013\u0010\u001b\u001a\u00020\u001c2\b\u0010\u001d\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u001e\u001a\u00020\u001fH\u00d6\u0001J\t\u0010 \u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\fR\u0011\u0010\b\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\r\u0010\fR\u0011\u0010\u0007\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\fR\u0011\u0010\u0006\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000f\u0010\fR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0010\u0010\fR\u0011\u0010\u0005\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0011\u0010\fR\u0011\u0010\t\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\f\u00a8\u0006!"}, d2 = {"Lcom/jobpilot/automation/pdf/PdfBuilder$ContactInfo;", "", "name", "", "email", "phone", "location", "linkedin", "github", "portfolio", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", "getEmail", "()Ljava/lang/String;", "getGithub", "getLinkedin", "getLocation", "getName", "getPhone", "getPortfolio", "component1", "component2", "component3", "component4", "component5", "component6", "component7", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class ContactInfo {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String name = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String email = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String phone = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String location = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String linkedin = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String github = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String portfolio = null;
        
        public ContactInfo(@org.jetbrains.annotations.NotNull
        java.lang.String name, @org.jetbrains.annotations.NotNull
        java.lang.String email, @org.jetbrains.annotations.NotNull
        java.lang.String phone, @org.jetbrains.annotations.NotNull
        java.lang.String location, @org.jetbrains.annotations.NotNull
        java.lang.String linkedin, @org.jetbrains.annotations.NotNull
        java.lang.String github, @org.jetbrains.annotations.NotNull
        java.lang.String portfolio) {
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
        public final java.lang.String getLocation() {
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
        public final com.jobpilot.automation.pdf.PdfBuilder.ContactInfo copy(@org.jetbrains.annotations.NotNull
        java.lang.String name, @org.jetbrains.annotations.NotNull
        java.lang.String email, @org.jetbrains.annotations.NotNull
        java.lang.String phone, @org.jetbrains.annotations.NotNull
        java.lang.String location, @org.jetbrains.annotations.NotNull
        java.lang.String linkedin, @org.jetbrains.annotations.NotNull
        java.lang.String github, @org.jetbrains.annotations.NotNull
        java.lang.String portfolio) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0015\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B5\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u0012\u0006\u0010\u0005\u001a\u00020\u0003\u0012\u0006\u0010\u0006\u001a\u00020\u0003\u0012\u0006\u0010\u0007\u001a\u00020\u0003\u0012\u0006\u0010\b\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\tJ\t\u0010\u0011\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0012\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0013\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0014\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0015\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0016\u001a\u00020\u0003H\u00c6\u0003JE\u0010\u0017\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00032\b\b\u0002\u0010\u0006\u001a\u00020\u00032\b\b\u0002\u0010\u0007\u001a\u00020\u00032\b\b\u0002\u0010\b\u001a\u00020\u0003H\u00c6\u0001J\u0013\u0010\u0018\u001a\u00020\u00192\b\u0010\u001a\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u001b\u001a\u00020\u001cH\u00d6\u0001J\t\u0010\u001d\u001a\u00020\u0003H\u00d6\u0001R\u0011\u0010\b\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\n\u0010\u000bR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\f\u0010\u000bR\u0011\u0010\u0007\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\r\u0010\u000bR\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\u000bR\u0011\u0010\u0005\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000f\u0010\u000bR\u0011\u0010\u0006\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0010\u0010\u000b\u00a8\u0006\u001e"}, d2 = {"Lcom/jobpilot/automation/pdf/PdfBuilder$EducationItem;", "", "degree", "", "field", "institution", "startDate", "endDate", "cgpa", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", "getCgpa", "()Ljava/lang/String;", "getDegree", "getEndDate", "getField", "getInstitution", "getStartDate", "component1", "component2", "component3", "component4", "component5", "component6", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class EducationItem {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String degree = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String field = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String institution = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String startDate = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String endDate = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String cgpa = null;
        
        public EducationItem(@org.jetbrains.annotations.NotNull
        java.lang.String degree, @org.jetbrains.annotations.NotNull
        java.lang.String field, @org.jetbrains.annotations.NotNull
        java.lang.String institution, @org.jetbrains.annotations.NotNull
        java.lang.String startDate, @org.jetbrains.annotations.NotNull
        java.lang.String endDate, @org.jetbrains.annotations.NotNull
        java.lang.String cgpa) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getDegree() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getField() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getInstitution() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getStartDate() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getEndDate() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getCgpa() {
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
        public final java.lang.String component5() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component6() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.pdf.PdfBuilder.EducationItem copy(@org.jetbrains.annotations.NotNull
        java.lang.String degree, @org.jetbrains.annotations.NotNull
        java.lang.String field, @org.jetbrains.annotations.NotNull
        java.lang.String institution, @org.jetbrains.annotations.NotNull
        java.lang.String startDate, @org.jetbrains.annotations.NotNull
        java.lang.String endDate, @org.jetbrains.annotations.NotNull
        java.lang.String cgpa) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0004\n\u0002\u0010 \n\u0002\b\u000f\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B3\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u0012\u0006\u0010\u0005\u001a\u00020\u0003\u0012\u0006\u0010\u0006\u001a\u00020\u0003\u0012\f\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00030\b\u00a2\u0006\u0002\u0010\tJ\t\u0010\u0011\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0012\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0013\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0014\u001a\u00020\u0003H\u00c6\u0003J\u000f\u0010\u0015\u001a\b\u0012\u0004\u0012\u00020\u00030\bH\u00c6\u0003JA\u0010\u0016\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00032\b\b\u0002\u0010\u0006\u001a\u00020\u00032\u000e\b\u0002\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00030\bH\u00c6\u0001J\u0013\u0010\u0017\u001a\u00020\u00182\b\u0010\u0019\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u001a\u001a\u00020\u001bH\u00d6\u0001J\t\u0010\u001c\u001a\u00020\u0003H\u00d6\u0001R\u0017\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00030\b\u00a2\u0006\b\n\u0000\u001a\u0004\b\n\u0010\u000bR\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\f\u0010\rR\u0011\u0010\u0006\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\rR\u0011\u0010\u0005\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000f\u0010\rR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0010\u0010\r\u00a8\u0006\u001d"}, d2 = {"Lcom/jobpilot/automation/pdf/PdfBuilder$ExperienceItem;", "", "title", "", "company", "startDate", "endDate", "bullets", "", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;)V", "getBullets", "()Ljava/util/List;", "getCompany", "()Ljava/lang/String;", "getEndDate", "getStartDate", "getTitle", "component1", "component2", "component3", "component4", "component5", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class ExperienceItem {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String title = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String company = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String startDate = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String endDate = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> bullets = null;
        
        public ExperienceItem(@org.jetbrains.annotations.NotNull
        java.lang.String title, @org.jetbrains.annotations.NotNull
        java.lang.String company, @org.jetbrains.annotations.NotNull
        java.lang.String startDate, @org.jetbrains.annotations.NotNull
        java.lang.String endDate, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> bullets) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getTitle() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getCompany() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getStartDate() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getEndDate() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getBullets() {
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
        public final java.util.List<java.lang.String> component5() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.pdf.PdfBuilder.ExperienceItem copy(@org.jetbrains.annotations.NotNull
        java.lang.String title, @org.jetbrains.annotations.NotNull
        java.lang.String company, @org.jetbrains.annotations.NotNull
        java.lang.String startDate, @org.jetbrains.annotations.NotNull
        java.lang.String endDate, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> bullets) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0003\n\u0002\u0010 \n\u0002\b\r\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B+\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u0012\u0006\u0010\u0005\u001a\u00020\u0003\u0012\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007\u00a2\u0006\u0002\u0010\bJ\t\u0010\u000f\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0010\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u0011\u001a\u00020\u0003H\u00c6\u0003J\u000f\u0010\u0012\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007H\u00c6\u0003J7\u0010\u0013\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00032\u000e\b\u0002\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007H\u00c6\u0001J\u0013\u0010\u0014\u001a\u00020\u00152\b\u0010\u0016\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0017\u001a\u00020\u0018H\u00d6\u0001J\t\u0010\u0019\u001a\u00020\u0003H\u00d6\u0001R\u0017\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00030\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\t\u0010\nR\u0011\u0010\u0005\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\fR\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\r\u0010\fR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\f\u00a8\u0006\u001a"}, d2 = {"Lcom/jobpilot/automation/pdf/PdfBuilder$ProjectItem;", "", "title", "", "techStack", "link", "bullets", "", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;)V", "getBullets", "()Ljava/util/List;", "getLink", "()Ljava/lang/String;", "getTechStack", "getTitle", "component1", "component2", "component3", "component4", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class ProjectItem {
        @org.jetbrains.annotations.NotNull
        private final java.lang.String title = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String techStack = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String link = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> bullets = null;
        
        public ProjectItem(@org.jetbrains.annotations.NotNull
        java.lang.String title, @org.jetbrains.annotations.NotNull
        java.lang.String techStack, @org.jetbrains.annotations.NotNull
        java.lang.String link, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> bullets) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getTitle() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getTechStack() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getLink() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getBullets() {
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
        public final com.jobpilot.automation.pdf.PdfBuilder.ProjectItem copy(@org.jetbrains.annotations.NotNull
        java.lang.String title, @org.jetbrains.annotations.NotNull
        java.lang.String techStack, @org.jetbrains.annotations.NotNull
        java.lang.String link, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> bullets) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000\f\n\u0002\u0018\u0002\n\u0002\u0010\u0010\n\u0002\b\u0005\b\u0082\u0081\u0002\u0018\u00002\b\u0012\u0004\u0012\u00020\u00000\u0001B\u0007\b\u0002\u00a2\u0006\u0002\u0010\u0002j\u0002\b\u0003j\u0002\b\u0004j\u0002\b\u0005\u00a8\u0006\u0006"}, d2 = {"Lcom/jobpilot/automation/pdf/PdfBuilder$RoleMode;", "", "(Ljava/lang/String;I)V", "INTERN_FRESHER", "FULL_TIME", "AI_ML_DATA", "app_debug"})
    static enum RoleMode {
        /*public static final*/ INTERN_FRESHER /* = new INTERN_FRESHER() */,
        /*public static final*/ FULL_TIME /* = new FULL_TIME() */,
        /*public static final*/ AI_ML_DATA /* = new AI_ML_DATA() */;
        
        RoleMode() {
        }
        
        @org.jetbrains.annotations.NotNull
        public static kotlin.enums.EnumEntries<com.jobpilot.automation.pdf.PdfBuilder.RoleMode> getEntries() {
            return null;
        }
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000&\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010 \n\u0002\u0010\u000e\n\u0002\b\u000f\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B=\u0012\f\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u0012\f\u0010\u0005\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u0012\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u0012\f\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\u0002\u0010\bJ\u000f\u0010\u000e\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u000f\u0010\u000f\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u000f\u0010\u0010\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003J\u000f\u0010\u0011\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0003JI\u0010\u0012\u001a\u00020\u00002\u000e\b\u0002\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u00032\u000e\b\u0002\u0010\u0005\u001a\b\u0012\u0004\u0012\u00020\u00040\u00032\u000e\b\u0002\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00040\u00032\u000e\b\u0002\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003H\u00c6\u0001J\u0013\u0010\u0013\u001a\u00020\u00142\b\u0010\u0015\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0016\u001a\u00020\u0017H\u00d6\u0001J\t\u0010\u0018\u001a\u00020\u0004H\u00d6\u0001R\u0017\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\t\u0010\nR\u0017\u0010\u0005\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\nR\u0017\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\f\u0010\nR\u0017\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00040\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\r\u0010\n\u00a8\u0006\u0019"}, d2 = {"Lcom/jobpilot/automation/pdf/PdfBuilder$SkillsData;", "", "languages", "", "", "frameworks", "tools", "aiData", "(Ljava/util/List;Ljava/util/List;Ljava/util/List;Ljava/util/List;)V", "getAiData", "()Ljava/util/List;", "getFrameworks", "getLanguages", "getTools", "component1", "component2", "component3", "component4", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class SkillsData {
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> languages = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> frameworks = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> tools = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> aiData = null;
        
        public SkillsData(@org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> languages, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> frameworks, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> tools, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> aiData) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getLanguages() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getFrameworks() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getTools() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getAiData() {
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
        public final com.jobpilot.automation.pdf.PdfBuilder.SkillsData copy(@org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> languages, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> frameworks, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> tools, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> aiData) {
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
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000D\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0016\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001BU\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u0012\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\b0\u0007\u0012\f\u0010\t\u001a\b\u0012\u0004\u0012\u00020\n0\u0007\u0012\f\u0010\u000b\u001a\b\u0012\u0004\u0012\u00020\f0\u0007\u0012\u0006\u0010\r\u001a\u00020\u000e\u0012\f\u0010\u000f\u001a\b\u0012\u0004\u0012\u00020\u00050\u0007\u00a2\u0006\u0002\u0010\u0010J\t\u0010\u001c\u001a\u00020\u0003H\u00c6\u0003J\t\u0010\u001d\u001a\u00020\u0005H\u00c6\u0003J\u000f\u0010\u001e\u001a\b\u0012\u0004\u0012\u00020\b0\u0007H\u00c6\u0003J\u000f\u0010\u001f\u001a\b\u0012\u0004\u0012\u00020\n0\u0007H\u00c6\u0003J\u000f\u0010 \u001a\b\u0012\u0004\u0012\u00020\f0\u0007H\u00c6\u0003J\t\u0010!\u001a\u00020\u000eH\u00c6\u0003J\u000f\u0010\"\u001a\b\u0012\u0004\u0012\u00020\u00050\u0007H\u00c6\u0003Jg\u0010#\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00052\u000e\b\u0002\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\b0\u00072\u000e\b\u0002\u0010\t\u001a\b\u0012\u0004\u0012\u00020\n0\u00072\u000e\b\u0002\u0010\u000b\u001a\b\u0012\u0004\u0012\u00020\f0\u00072\b\b\u0002\u0010\r\u001a\u00020\u000e2\u000e\b\u0002\u0010\u000f\u001a\b\u0012\u0004\u0012\u00020\u00050\u0007H\u00c6\u0001J\u0013\u0010$\u001a\u00020%2\b\u0010&\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\'\u001a\u00020(H\u00d6\u0001J\t\u0010)\u001a\u00020\u0005H\u00d6\u0001R\u0017\u0010\u000f\u001a\b\u0012\u0004\u0012\u00020\u00050\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0011\u0010\u0012R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0013\u0010\u0014R\u0017\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\b0\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0015\u0010\u0012R\u0017\u0010\t\u001a\b\u0012\u0004\u0012\u00020\n0\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0016\u0010\u0012R\u0017\u0010\u000b\u001a\b\u0012\u0004\u0012\u00020\f0\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0017\u0010\u0012R\u0011\u0010\r\u001a\u00020\u000e\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0018\u0010\u0019R\u0011\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\u001a\u0010\u001b\u00a8\u0006*"}, d2 = {"Lcom/jobpilot/automation/pdf/PdfBuilder$TailoredResumeData;", "", "contact", "Lcom/jobpilot/automation/pdf/PdfBuilder$ContactInfo;", "summary", "", "education", "", "Lcom/jobpilot/automation/pdf/PdfBuilder$EducationItem;", "experience", "Lcom/jobpilot/automation/pdf/PdfBuilder$ExperienceItem;", "projects", "Lcom/jobpilot/automation/pdf/PdfBuilder$ProjectItem;", "skills", "Lcom/jobpilot/automation/pdf/PdfBuilder$SkillsData;", "certifications", "(Lcom/jobpilot/automation/pdf/PdfBuilder$ContactInfo;Ljava/lang/String;Ljava/util/List;Ljava/util/List;Ljava/util/List;Lcom/jobpilot/automation/pdf/PdfBuilder$SkillsData;Ljava/util/List;)V", "getCertifications", "()Ljava/util/List;", "getContact", "()Lcom/jobpilot/automation/pdf/PdfBuilder$ContactInfo;", "getEducation", "getExperience", "getProjects", "getSkills", "()Lcom/jobpilot/automation/pdf/PdfBuilder$SkillsData;", "getSummary", "()Ljava/lang/String;", "component1", "component2", "component3", "component4", "component5", "component6", "component7", "copy", "equals", "", "other", "hashCode", "", "toString", "app_debug"})
    public static final class TailoredResumeData {
        @org.jetbrains.annotations.NotNull
        private final com.jobpilot.automation.pdf.PdfBuilder.ContactInfo contact = null;
        @org.jetbrains.annotations.NotNull
        private final java.lang.String summary = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.pdf.PdfBuilder.EducationItem> education = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ExperienceItem> experience = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ProjectItem> projects = null;
        @org.jetbrains.annotations.NotNull
        private final com.jobpilot.automation.pdf.PdfBuilder.SkillsData skills = null;
        @org.jetbrains.annotations.NotNull
        private final java.util.List<java.lang.String> certifications = null;
        
        public TailoredResumeData(@org.jetbrains.annotations.NotNull
        com.jobpilot.automation.pdf.PdfBuilder.ContactInfo contact, @org.jetbrains.annotations.NotNull
        java.lang.String summary, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.pdf.PdfBuilder.EducationItem> education, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ExperienceItem> experience, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ProjectItem> projects, @org.jetbrains.annotations.NotNull
        com.jobpilot.automation.pdf.PdfBuilder.SkillsData skills, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> certifications) {
            super();
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.pdf.PdfBuilder.ContactInfo getContact() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String getSummary() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.pdf.PdfBuilder.EducationItem> getEducation() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ExperienceItem> getExperience() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ProjectItem> getProjects() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.pdf.PdfBuilder.SkillsData getSkills() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> getCertifications() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.pdf.PdfBuilder.ContactInfo component1() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.lang.String component2() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.pdf.PdfBuilder.EducationItem> component3() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ExperienceItem> component4() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ProjectItem> component5() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.pdf.PdfBuilder.SkillsData component6() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final java.util.List<java.lang.String> component7() {
            return null;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.jobpilot.automation.pdf.PdfBuilder.TailoredResumeData copy(@org.jetbrains.annotations.NotNull
        com.jobpilot.automation.pdf.PdfBuilder.ContactInfo contact, @org.jetbrains.annotations.NotNull
        java.lang.String summary, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.pdf.PdfBuilder.EducationItem> education, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ExperienceItem> experience, @org.jetbrains.annotations.NotNull
        java.util.List<com.jobpilot.automation.pdf.PdfBuilder.ProjectItem> projects, @org.jetbrains.annotations.NotNull
        com.jobpilot.automation.pdf.PdfBuilder.SkillsData skills, @org.jetbrains.annotations.NotNull
        java.util.List<java.lang.String> certifications) {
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