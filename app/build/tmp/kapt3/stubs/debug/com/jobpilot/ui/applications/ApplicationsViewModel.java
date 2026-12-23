package com.jobpilot.ui.applications;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000T\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u000e\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0002\b\t\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\t\n\u0000\n\u0002\u0010\b\n\u0002\b\f\u0018\u00002\u00020\u0001B\u001d\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u0012\u0006\u0010\u0006\u001a\u00020\u0007\u00a2\u0006\u0002\u0010\bJ\u000e\u0010\u001f\u001a\u00020 2\u0006\u0010!\u001a\u00020\"J\u000e\u0010#\u001a\u00020 2\u0006\u0010$\u001a\u00020%J\u000e\u0010&\u001a\u00020\'2\u0006\u0010(\u001a\u00020\u000fJ\u001a\u0010)\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\f0\u000b0\u00162\u0006\u0010(\u001a\u00020\u000fJ\u0006\u0010*\u001a\u00020\'J\b\u0010+\u001a\u00020 H\u0002J\u0016\u0010,\u001a\u00020 2\u0006\u0010$\u001a\u00020%2\u0006\u0010-\u001a\u00020\u000fJ\u0006\u0010.\u001a\u00020 J\u000e\u0010/\u001a\u00020 2\u0006\u0010(\u001a\u00020\u000fJ\u001e\u00100\u001a\u00020 2\u0006\u0010$\u001a\u00020%2\u0006\u00101\u001a\u00020\u000f2\u0006\u00102\u001a\u00020\u000fR\u001a\u0010\t\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\f0\u000b0\nX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u001a\u0010\r\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\f0\u000b0\nX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0014\u0010\u000e\u001a\b\u0012\u0004\u0012\u00020\u000f0\nX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u001a\u0010\u0010\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\f0\u000b0\nX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0017\u0010\u0011\u001a\b\u0012\u0004\u0012\u00020\u000f0\u000b\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\u0013R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0010\u0010\u0006\u001a\u00020\u0007X\u0082\u0004\u00a2\u0006\u0004\n\u0002\u0010\u0014R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u001d\u0010\u0015\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\f0\u000b0\u0016\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0017\u0010\u0018R\u001d\u0010\u0019\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\f0\u000b0\u0016\u00a2\u0006\b\n\u0000\u001a\u0004\b\u001a\u0010\u0018R\u0017\u0010\u001b\u001a\b\u0012\u0004\u0012\u00020\u000f0\u0016\u00a2\u0006\b\n\u0000\u001a\u0004\b\u001c\u0010\u0018R\u001d\u0010\u001d\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\f0\u000b0\u0016\u00a2\u0006\b\n\u0000\u001a\u0004\b\u001e\u0010\u0018\u00a8\u00063"}, d2 = {"Lcom/jobpilot/ui/applications/ApplicationsViewModel;", "Landroidx/lifecycle/ViewModel;", "applicationRepository", "Lcom/jobpilot/data/repository/ApplicationRepository;", "jobRepository", "Lcom/jobpilot/data/repository/JobRepository;", "gmailOAuthManager", "error/NonExistentClass", "(Lcom/jobpilot/data/repository/ApplicationRepository;Lcom/jobpilot/data/repository/JobRepository;Lerror/NonExistentClass;)V", "_progressApplications", "Lkotlinx/coroutines/flow/MutableStateFlow;", "", "Lcom/jobpilot/ui/applications/ApplicationWithJob;", "_readyApplications", "_selectedSegment", "", "_sentApplications", "allSegments", "getAllSegments", "()Ljava/util/List;", "Lerror/NonExistentClass;", "progressApplications", "Lkotlinx/coroutines/flow/Flow;", "getProgressApplications", "()Lkotlinx/coroutines/flow/Flow;", "readyApplications", "getReadyApplications", "selectedSegment", "getSelectedSegment", "sentApplications", "getSentApplications", "createApplicationFromJob", "", "job", "Lcom/jobpilot/data/db/entities/JobEntity;", "deleteApplication", "applicationId", "", "getApplicationCount", "", "segment", "getApplicationsForSegment", "getRemainingDailySends", "loadApplications", "moveApplication", "newSegment", "sendAllInSelectedSegment", "setSelectedSegment", "updateApplication", "subject", "body", "app_debug"})
public final class ApplicationsViewModel extends androidx.lifecycle.ViewModel {
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.repository.ApplicationRepository applicationRepository = null;
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.repository.JobRepository jobRepository = null;
    @org.jetbrains.annotations.NotNull
    private final error.NonExistentClass gmailOAuthManager = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.MutableStateFlow<java.lang.String> _selectedSegment = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.Flow<java.lang.String> selectedSegment = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.MutableStateFlow<java.util.List<com.jobpilot.ui.applications.ApplicationWithJob>> _readyApplications = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.MutableStateFlow<java.util.List<com.jobpilot.ui.applications.ApplicationWithJob>> _progressApplications = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.MutableStateFlow<java.util.List<com.jobpilot.ui.applications.ApplicationWithJob>> _sentApplications = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.ui.applications.ApplicationWithJob>> readyApplications = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.ui.applications.ApplicationWithJob>> progressApplications = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.ui.applications.ApplicationWithJob>> sentApplications = null;
    @org.jetbrains.annotations.NotNull
    private final java.util.List<java.lang.String> allSegments = null;
    
    public ApplicationsViewModel(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.repository.ApplicationRepository applicationRepository, @org.jetbrains.annotations.NotNull
    com.jobpilot.data.repository.JobRepository jobRepository, @org.jetbrains.annotations.NotNull
    error.NonExistentClass gmailOAuthManager) {
        super();
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.lang.String> getSelectedSegment() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.ui.applications.ApplicationWithJob>> getReadyApplications() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.ui.applications.ApplicationWithJob>> getProgressApplications() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.ui.applications.ApplicationWithJob>> getSentApplications() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.util.List<java.lang.String> getAllSegments() {
        return null;
    }
    
    private final void loadApplications() {
    }
    
    public final void setSelectedSegment(@org.jetbrains.annotations.NotNull
    java.lang.String segment) {
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.util.List<com.jobpilot.ui.applications.ApplicationWithJob>> getApplicationsForSegment(@org.jetbrains.annotations.NotNull
    java.lang.String segment) {
        return null;
    }
    
    public final int getApplicationCount(@org.jetbrains.annotations.NotNull
    java.lang.String segment) {
        return 0;
    }
    
    public final void sendAllInSelectedSegment() {
    }
    
    public final void moveApplication(long applicationId, @org.jetbrains.annotations.NotNull
    java.lang.String newSegment) {
    }
    
    public final void updateApplication(long applicationId, @org.jetbrains.annotations.NotNull
    java.lang.String subject, @org.jetbrains.annotations.NotNull
    java.lang.String body) {
    }
    
    public final void deleteApplication(long applicationId) {
    }
    
    public final void createApplicationFromJob(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.JobEntity job) {
    }
    
    public final int getRemainingDailySends() {
        return 0;
    }
}