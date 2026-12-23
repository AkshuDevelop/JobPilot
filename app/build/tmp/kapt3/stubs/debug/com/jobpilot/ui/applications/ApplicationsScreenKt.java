package com.jobpilot.ui.applications;

@kotlin.Metadata(mv = {1, 9, 0}, k = 2, xi = 48, d1 = {"\u0000F\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0007\n\u0002\u0010\b\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0003\u001aT\u0010\u0000\u001a\u00020\u00012\u0006\u0010\u0002\u001a\u00020\u00032\b\u0010\u0004\u001a\u0004\u0018\u00010\u00052\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00010\u00072\f\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00010\u00072\u0012\u0010\t\u001a\u000e\u0012\u0004\u0012\u00020\u000b\u0012\u0004\u0012\u00020\u00010\n2\b\b\u0002\u0010\f\u001a\u00020\rH\u0007\u001a<\u0010\u000e\u001a\u00020\u00012\b\b\u0002\u0010\u000f\u001a\u00020\u00102\f\u0010\u0011\u001a\b\u0012\u0004\u0012\u00020\u00010\u00072\f\u0010\u0012\u001a\b\u0012\u0004\u0012\u00020\u00010\u00072\f\u0010\u0013\u001a\b\u0012\u0004\u0012\u00020\u00010\u0007H\u0007\u001aF\u0010\u0014\u001a\u00020\u00012\u0006\u0010\u0015\u001a\u00020\u000b2\u0012\u0010\u0016\u001a\u000e\u0012\u0004\u0012\u00020\u000b\u0012\u0004\u0012\u00020\u00010\n2\u0006\u0010\u0017\u001a\u00020\u00182\u0006\u0010\u0019\u001a\u00020\u00182\u0006\u0010\u001a\u001a\u00020\u00182\b\b\u0002\u0010\f\u001a\u00020\rH\u0007\u001a\u001d\u0010\u001b\u001a\u00020\u001c2\u0006\u0010\u001d\u001a\u00020\u000b2\u0006\u0010\f\u001a\u00020\rH\u0002\u00a2\u0006\u0002\u0010\u001e\u00a8\u0006\u001f"}, d2 = {"ApplicationCard", "", "application", "Lcom/jobpilot/data/db/entities/ApplicationEntity;", "job", "Lcom/jobpilot/data/db/entities/JobEntity;", "onEditClick", "Lkotlin/Function0;", "onDeleteClick", "onMoveClick", "Lkotlin/Function1;", "", "colors", "Lcom/jobpilot/ui/theme/JobPilotColors;", "ApplicationsScreen", "viewModel", "Lcom/jobpilot/ui/applications/ApplicationsViewModel;", "onNavigateToHome", "onNavigateToReferrals", "onNavigateToProfile", "SegmentTabs", "selectedSegment", "onSegmentSelected", "readyCount", "", "progressCount", "sentCount", "getSegmentColor", "Landroidx/compose/ui/graphics/Color;", "segment", "(Ljava/lang/String;Lcom/jobpilot/ui/theme/JobPilotColors;)J", "app_debug"})
public final class ApplicationsScreenKt {
    
    @androidx.compose.runtime.Composable
    public static final void ApplicationsScreen(@org.jetbrains.annotations.NotNull
    com.jobpilot.ui.applications.ApplicationsViewModel viewModel, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onNavigateToHome, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onNavigateToReferrals, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onNavigateToProfile) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void SegmentTabs(@org.jetbrains.annotations.NotNull
    java.lang.String selectedSegment, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super java.lang.String, kotlin.Unit> onSegmentSelected, int readyCount, int progressCount, int sentCount, @org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.JobPilotColors colors) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void ApplicationCard(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.ApplicationEntity application, @org.jetbrains.annotations.Nullable
    com.jobpilot.data.db.entities.JobEntity job, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onEditClick, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onDeleteClick, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super java.lang.String, kotlin.Unit> onMoveClick, @org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.JobPilotColors colors) {
    }
    
    private static final long getSegmentColor(java.lang.String segment, com.jobpilot.ui.theme.JobPilotColors colors) {
        return 0L;
    }
}