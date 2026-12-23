package com.jobpilot.ui.components;

@kotlin.Metadata(mv = {1, 9, 0}, k = 2, xi = 48, d1 = {"\u0000F\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0005\n\u0002\u0010\u000b\n\u0002\b\t\u001a>\u0010\u0000\u001a\u00020\u00012\f\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00010\u00032\u0012\u0010\u0004\u001a\u000e\u0012\u0004\u0012\u00020\u0006\u0012\u0004\u0012\u00020\u00010\u00052\b\b\u0002\u0010\u0007\u001a\u00020\b2\b\b\u0002\u0010\t\u001a\u00020\nH\u0007\u001a8\u0010\u000b\u001a\u00020\u00012\u0011\u0010\f\u001a\r\u0012\u0004\u0012\u00020\u00010\u0003\u00a2\u0006\u0002\b\r2\u0011\u0010\u000e\u001a\r\u0012\u0004\u0012\u00020\u00010\u0003\u00a2\u0006\u0002\b\r2\b\b\u0002\u0010\u0007\u001a\u00020\bH\u0007\u001aB\u0010\u000f\u001a\u00020\u00012\u0006\u0010\u0010\u001a\u00020\u00112\u0012\u0010\u0012\u001a\u000e\u0012\u0004\u0012\u00020\u0011\u0012\u0004\u0012\u00020\u00010\u00052\b\b\u0002\u0010\u0013\u001a\u00020\u00142\b\b\u0002\u0010\u0007\u001a\u00020\b2\b\b\u0002\u0010\t\u001a\u00020\nH\u0007\u001a$\u0010\u0015\u001a\u00020\u00012\u0006\u0010\u0016\u001a\u00020\u00142\b\b\u0002\u0010\u0007\u001a\u00020\b2\b\b\u0002\u0010\t\u001a\u00020\nH\u0007\u001a:\u0010\u0017\u001a\u00020\u00012\u0006\u0010\u0018\u001a\u00020\u00112\u0006\u0010\u0019\u001a\u00020\u001a2\b\b\u0002\u0010\u001b\u001a\u00020\u00142\f\u0010\u001c\u001a\b\u0012\u0004\u0012\u00020\u00010\u00032\b\b\u0002\u0010\t\u001a\u00020\nH\u0007\u001aN\u0010\u001d\u001a\u00020\u00012\b\b\u0002\u0010\u001e\u001a\u00020\u00062\b\b\u0002\u0010\u001f\u001a\u00020\u00062\b\b\u0002\u0010 \u001a\u00020\u001a2\b\b\u0002\u0010!\u001a\u00020\u00062\b\b\u0002\u0010\"\u001a\u00020\u00062\b\b\u0002\u0010\u0007\u001a\u00020\b2\b\b\u0002\u0010\t\u001a\u00020\nH\u0007\u00a8\u0006#"}, d2 = {"ChatComposer", "", "onScanClick", "Lkotlin/Function0;", "onSendMessage", "Lkotlin/Function1;", "", "modifier", "Landroidx/compose/ui/Modifier;", "colors", "Lcom/jobpilot/ui/theme/JobPilotColors;", "DockLayer", "content", "Landroidx/compose/runtime/Composable;", "bottomBar", "FloatingBottomBar", "selectedTab", "Lcom/jobpilot/ui/components/NavTab;", "onTabSelected", "applicationsBadgeCount", "", "NavBadge", "count", "NavItem", "tab", "isSelected", "", "badgeCount", "onClick", "StatusBar", "time", "fluidPillText", "isFluidActive", "signal", "battery", "app_debug"})
public final class BottomBarKt {
    
    @androidx.compose.runtime.Composable
    public static final void NavBadge(int count, @org.jetbrains.annotations.NotNull
    androidx.compose.ui.Modifier modifier, @org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.JobPilotColors colors) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void NavItem(@org.jetbrains.annotations.NotNull
    com.jobpilot.ui.components.NavTab tab, boolean isSelected, int badgeCount, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onClick, @org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.JobPilotColors colors) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void FloatingBottomBar(@org.jetbrains.annotations.NotNull
    com.jobpilot.ui.components.NavTab selectedTab, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super com.jobpilot.ui.components.NavTab, kotlin.Unit> onTabSelected, int applicationsBadgeCount, @org.jetbrains.annotations.NotNull
    androidx.compose.ui.Modifier modifier, @org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.JobPilotColors colors) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void DockLayer(@org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> content, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> bottomBar, @org.jetbrains.annotations.NotNull
    androidx.compose.ui.Modifier modifier) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void ChatComposer(@org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onScanClick, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super java.lang.String, kotlin.Unit> onSendMessage, @org.jetbrains.annotations.NotNull
    androidx.compose.ui.Modifier modifier, @org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.JobPilotColors colors) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void StatusBar(@org.jetbrains.annotations.NotNull
    java.lang.String time, @org.jetbrains.annotations.NotNull
    java.lang.String fluidPillText, boolean isFluidActive, @org.jetbrains.annotations.NotNull
    java.lang.String signal, @org.jetbrains.annotations.NotNull
    java.lang.String battery, @org.jetbrains.annotations.NotNull
    androidx.compose.ui.Modifier modifier, @org.jetbrains.annotations.NotNull
    com.jobpilot.ui.theme.JobPilotColors colors) {
    }
}