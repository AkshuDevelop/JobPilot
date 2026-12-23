package com.jobpilot.ui.home;

@kotlin.Metadata(mv = {1, 9, 0}, k = 2, xi = 48, d1 = {"\u00002\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0002\u001a<\u0010\u0000\u001a\u00020\u00012\b\b\u0002\u0010\u0002\u001a\u00020\u00032\f\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00010\u00052\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00010\u00052\f\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00010\u0005H\u0007\u001a6\u0010\b\u001a\u00020\u00012\u0006\u0010\t\u001a\u00020\n2\f\u0010\u000b\u001a\b\u0012\u0004\u0012\u00020\u00010\u00052\f\u0010\f\u001a\b\u0012\u0004\u0012\u00020\u00010\u00052\b\b\u0002\u0010\r\u001a\u00020\u000eH\u0007\u001a\u001d\u0010\u000f\u001a\u00020\u00102\u0006\u0010\u0011\u001a\u00020\u00122\u0006\u0010\r\u001a\u00020\u000eH\u0002\u00a2\u0006\u0002\u0010\u0013\u00a8\u0006\u0014"}, d2 = {"HomeScreen", "", "viewModel", "Lcom/jobpilot/ui/home/HomeViewModel;", "onNavigateToApplications", "Lkotlin/Function0;", "onNavigateToReferrals", "onNavigateToProfile", "JobCard", "job", "Lcom/jobpilot/data/db/entities/JobEntity;", "onSmartApplyClick", "onReferralClick", "colors", "Lcom/jobpilot/ui/theme/JobPilotColors;", "getStatusColor", "Landroidx/compose/ui/graphics/Color;", "status", "", "(Ljava/lang/String;Lcom/jobpilot/ui/theme/JobPilotColors;)J", "app_debug"})
public final class HomeScreenKt {
    
    @androidx.compose.runtime.Composable
    public static final void HomeScreen(@org.jetbrains.annotations.NotNull
    com.jobpilot.ui.home.HomeViewModel viewModel, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onNavigateToApplications, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onNavigateToReferrals, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onNavigateToProfile) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void JobCard(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.JobEntity job, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onSmartApplyClick, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onReferralClick, @org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.JobPilotColors colors) {
    }
    
    private static final long getStatusColor(java.lang.String status, com.jobpilot.ui.theme.JobPilotColors colors) {
        return 0L;
    }
}