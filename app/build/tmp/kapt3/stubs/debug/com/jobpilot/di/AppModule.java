package com.jobpilot.di;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000:\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\u0018\u00002\u00020\u0001B\r\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0004J\u0006\u0010\u000b\u001a\u00020\fJ\u0006\u0010\r\u001a\u00020\u000eJ\u0006\u0010\u000f\u001a\u00020\u0010J\u0006\u0010\u0011\u001a\u00020\u0012J\u0006\u0010\u0013\u001a\u00020\u0014J\u0006\u0010\u0015\u001a\u00020\u0006R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u001b\u0010\u0005\u001a\u00020\u00068BX\u0082\u0084\u0002\u00a2\u0006\f\n\u0004\b\t\u0010\n\u001a\u0004\b\u0007\u0010\b\u00a8\u0006\u0016"}, d2 = {"Lcom/jobpilot/di/AppModule;", "", "application", "Lcom/jobpilot/JobPilotApplication;", "(Lcom/jobpilot/JobPilotApplication;)V", "repository", "Lcom/jobpilot/repository/JobPilotRepository;", "getRepository", "()Lcom/jobpilot/repository/JobPilotRepository;", "repository$delegate", "Lkotlin/Lazy;", "provideAppearanceViewModel", "Lcom/jobpilot/ui/theme/AppearanceViewModel;", "provideApplicationsViewModel", "Lcom/jobpilot/ui/applications/ApplicationsViewModel;", "provideHomeViewModel", "Lcom/jobpilot/ui/home/HomeViewModel;", "provideProfileViewModel", "Lcom/jobpilot/ui/profile/ProfileViewModel;", "provideReferralsViewModel", "Lcom/jobpilot/ui/referrals/ReferralsViewModel;", "provideRepository", "app_debug"})
public final class AppModule {
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.JobPilotApplication application = null;
    @org.jetbrains.annotations.NotNull
    private final kotlin.Lazy repository$delegate = null;
    
    public AppModule(@org.jetbrains.annotations.NotNull
    com.jobpilot.JobPilotApplication application) {
        super();
    }
    
    private final com.jobpilot.repository.JobPilotRepository getRepository() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.repository.JobPilotRepository provideRepository() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.ui.home.HomeViewModel provideHomeViewModel() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.ui.applications.ApplicationsViewModel provideApplicationsViewModel() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.ui.referrals.ReferralsViewModel provideReferralsViewModel() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.ui.profile.ProfileViewModel provideProfileViewModel() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final com.jobpilot.ui.theme.AppearanceViewModel provideAppearanceViewModel() {
        return null;
    }
}