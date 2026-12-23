package com.jobpilot.ui.referrals;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000H\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\u0010$\n\u0002\u0010\u000e\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0002\b\b\n\u0002\u0010\t\n\u0000\n\u0002\u0010\b\n\u0002\b\n\u0018\u00002\u00020\u0001B\u0015\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\u0002\u0010\u0006J6\u0010\u0015\u001a\u00020\u00162\u0006\u0010\u0017\u001a\u00020\n2\u0006\u0010\u0018\u001a\u00020\n2\u0006\u0010\u0019\u001a\u00020\n2\u0006\u0010\u001a\u001a\u00020\n2\u0006\u0010\u001b\u001a\u00020\n2\u0006\u0010\u001c\u001a\u00020\nJ\u000e\u0010\u001d\u001a\u00020\u00162\u0006\u0010\u001e\u001a\u00020\u001fJ\u000e\u0010 \u001a\u00020!2\u0006\u0010\"\u001a\u00020\nJ\u0014\u0010#\u001a\b\u0012\u0004\u0012\u00020\f0\u000b2\u0006\u0010\"\u001a\u00020\nJ\u0006\u0010$\u001a\u00020!J\b\u0010%\u001a\u00020\u0016H\u0002J\u000e\u0010&\u001a\u00020\u00162\u0006\u0010\u001e\u001a\u00020\u001fJ\u000e\u0010\'\u001a\u00020\u00162\u0006\u0010(\u001a\u00020\fJ\u0016\u0010)\u001a\u00020\u00162\u0006\u0010\u001e\u001a\u00020\u001f2\u0006\u0010*\u001a\u00020\nR&\u0010\u0007\u001a\u001a\u0012\u0016\u0012\u0014\u0012\u0004\u0012\u00020\n\u0012\n\u0012\b\u0012\u0004\u0012\u00020\f0\u000b0\t0\bX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0017\u0010\r\u001a\b\u0012\u0004\u0012\u00020\n0\u000b\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\u000fR\u0010\u0010\u0004\u001a\u00020\u0005X\u0082\u0004\u00a2\u0006\u0004\n\u0002\u0010\u0010R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000R)\u0010\u0011\u001a\u001a\u0012\u0016\u0012\u0014\u0012\u0004\u0012\u00020\n\u0012\n\u0012\b\u0012\u0004\u0012\u00020\f0\u000b0\t0\u0012\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0013\u0010\u0014\u00a8\u0006+"}, d2 = {"Lcom/jobpilot/ui/referrals/ReferralsViewModel;", "Landroidx/lifecycle/ViewModel;", "referralRepository", "Lcom/jobpilot/data/repository/ReferralRepository;", "gmailOAuthManager", "error/NonExistentClass", "(Lcom/jobpilot/data/repository/ReferralRepository;Lerror/NonExistentClass;)V", "_referralsByStatus", "Lkotlinx/coroutines/flow/MutableStateFlow;", "", "", "", "Lcom/jobpilot/data/db/entities/ReferralEntity;", "allStatuses", "getAllStatuses", "()Ljava/util/List;", "Lerror/NonExistentClass;", "referralsByStatus", "Lkotlinx/coroutines/flow/Flow;", "getReferralsByStatus", "()Lkotlinx/coroutines/flow/Flow;", "addReferral", "", "initials", "name", "company", "role", "when", "body", "deleteReferral", "referralId", "", "getReferralCount", "", "status", "getReferralsForStatus", "getRemainingDailySends", "loadReferrals", "sendReferral", "updateReferral", "referral", "updateReferralStatus", "newStatus", "app_debug"})
public final class ReferralsViewModel extends androidx.lifecycle.ViewModel {
    @org.jetbrains.annotations.NotNull
    private final com.jobpilot.data.repository.ReferralRepository referralRepository = null;
    @org.jetbrains.annotations.NotNull
    private final error.NonExistentClass gmailOAuthManager = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.MutableStateFlow<java.util.Map<java.lang.String, java.util.List<com.jobpilot.data.db.entities.ReferralEntity>>> _referralsByStatus = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.Flow<java.util.Map<java.lang.String, java.util.List<com.jobpilot.data.db.entities.ReferralEntity>>> referralsByStatus = null;
    @org.jetbrains.annotations.NotNull
    private final java.util.List<java.lang.String> allStatuses = null;
    
    public ReferralsViewModel(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.repository.ReferralRepository referralRepository, @org.jetbrains.annotations.NotNull
    error.NonExistentClass gmailOAuthManager) {
        super();
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.Flow<java.util.Map<java.lang.String, java.util.List<com.jobpilot.data.db.entities.ReferralEntity>>> getReferralsByStatus() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.util.List<java.lang.String> getAllStatuses() {
        return null;
    }
    
    private final void loadReferrals() {
    }
    
    @org.jetbrains.annotations.NotNull
    public final java.util.List<com.jobpilot.data.db.entities.ReferralEntity> getReferralsForStatus(@org.jetbrains.annotations.NotNull
    java.lang.String status) {
        return null;
    }
    
    public final int getReferralCount(@org.jetbrains.annotations.NotNull
    java.lang.String status) {
        return 0;
    }
    
    public final void addReferral(@org.jetbrains.annotations.NotNull
    java.lang.String initials, @org.jetbrains.annotations.NotNull
    java.lang.String name, @org.jetbrains.annotations.NotNull
    java.lang.String company, @org.jetbrains.annotations.NotNull
    java.lang.String role, @org.jetbrains.annotations.NotNull
    java.lang.String when, @org.jetbrains.annotations.NotNull
    java.lang.String body) {
    }
    
    public final void updateReferral(@org.jetbrains.annotations.NotNull
    com.jobpilot.data.db.entities.ReferralEntity referral) {
    }
    
    public final void sendReferral(long referralId) {
    }
    
    public final void updateReferralStatus(long referralId, @org.jetbrains.annotations.NotNull
    java.lang.String newStatus) {
    }
    
    public final void deleteReferral(long referralId) {
    }
    
    public final int getRemainingDailySends() {
        return 0;
    }
}