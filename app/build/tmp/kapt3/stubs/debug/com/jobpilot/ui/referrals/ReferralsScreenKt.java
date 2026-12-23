package com.jobpilot.ui.referrals;

@kotlin.Metadata(mv = {1, 9, 0}, k = 2, xi = 48, d1 = {"\u0000D\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0002\u001aX\u0010\u0000\u001a\u00020\u00012\u0006\u0010\u0002\u001a\u00020\u00032\f\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00010\u00052\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00010\u00052\f\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00010\u00052\u0012\u0010\b\u001a\u000e\u0012\u0004\u0012\u00020\n\u0012\u0004\u0012\u00020\u00010\t2\b\b\u0002\u0010\u000b\u001a\u00020\fH\u0007\u001a~\u0010\r\u001a\u00020\u00012\u0006\u0010\u000e\u001a\u00020\n2\f\u0010\u000f\u001a\b\u0012\u0004\u0012\u00020\u00030\u00102\u0012\u0010\u0004\u001a\u000e\u0012\u0004\u0012\u00020\u0003\u0012\u0004\u0012\u00020\u00010\t2\u0012\u0010\u0006\u001a\u000e\u0012\u0004\u0012\u00020\u0003\u0012\u0004\u0012\u00020\u00010\t2\u0012\u0010\u0007\u001a\u000e\u0012\u0004\u0012\u00020\u0003\u0012\u0004\u0012\u00020\u00010\t2\u0018\u0010\b\u001a\u0014\u0012\u0004\u0012\u00020\u0003\u0012\u0004\u0012\u00020\n\u0012\u0004\u0012\u00020\u00010\u00112\b\b\u0002\u0010\u000b\u001a\u00020\fH\u0007\u001a<\u0010\u0012\u001a\u00020\u00012\b\b\u0002\u0010\u0013\u001a\u00020\u00142\f\u0010\u0015\u001a\b\u0012\u0004\u0012\u00020\u00010\u00052\f\u0010\u0016\u001a\b\u0012\u0004\u0012\u00020\u00010\u00052\f\u0010\u0017\u001a\b\u0012\u0004\u0012\u00020\u00010\u0005H\u0007\u001a\u001d\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u000e\u001a\u00020\n2\u0006\u0010\u000b\u001a\u00020\fH\u0002\u00a2\u0006\u0002\u0010\u001a\u00a8\u0006\u001b"}, d2 = {"ReferralCard", "", "referral", "Lcom/jobpilot/data/db/entities/ReferralEntity;", "onSendClick", "Lkotlin/Function0;", "onEditClick", "onDeleteClick", "onStatusChange", "Lkotlin/Function1;", "", "colors", "Lcom/jobpilot/ui/theme/JobPilotColors;", "ReferralStatusSection", "status", "referrals", "", "Lkotlin/Function2;", "ReferralsScreen", "viewModel", "Lcom/jobpilot/ui/referrals/ReferralsViewModel;", "onNavigateToHome", "onNavigateToApplications", "onNavigateToProfile", "getStatusColor", "Landroidx/compose/ui/graphics/Color;", "(Ljava/lang/String;Lcom/jobpilot/ui/theme/JobPilotColors;)J", "app_debug"})
public final class ReferralsScreenKt {
    
    @androidx.compose.runtime.Composable
    public static final void ReferralsScreen(@org.jetbrains.annotations.NotNull
    com.jobpilot.ui.referrals.ReferralsViewModel viewModel, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onNavigateToHome, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onNavigateToApplications, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onNavigateToProfile) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void ReferralStatusSection(@org.jetbrains.annotations.NotNull
    java.lang.String status, @org.jetbrains.annotations.NotNull
    java.util.List<com.jobpilot.data.db.entities.ReferralEntity> referrals, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super com.jobpilot.data.db.entities.ReferralEntity, kotlin.Unit> onSendClick, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super com.jobpilot.data.db.entities.ReferralEntity, kotlin.Unit> onEditClick, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super com.jobpilot.data.db.entities.ReferralEntity, kotlin.Unit> onDeleteClick, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function2<? super com.jobpilot.data.db.entities.ReferralEntity, ? super java.lang.String, kotlin.Unit> onStatusChange, @org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.JobPilotColors colors) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void ReferralCard(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.ReferralEntity referral, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onSendClick, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onEditClick, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onDeleteClick, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super java.lang.String, kotlin.Unit> onStatusChange, @org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.JobPilotColors colors) {
    }
    
    private static final long getStatusColor(java.lang.String status, com.jobpilot.ui.theme.JobPilotColors colors) {
        return 0L;
    }
}