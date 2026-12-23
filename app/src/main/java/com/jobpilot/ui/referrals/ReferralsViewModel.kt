package com.jobpilot.ui.referrals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.data.repository.ReferralRepository
import com.jobpilot.data.db.entities.ReferralEntity
import com.jobpilot.data.network.GmailOAuthManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReferralsViewModel(
    private val referralRepository: ReferralRepository,
    private val gmailOAuthManager: GmailOAuthManager
) : ViewModel() {

    private val _referralsByStatus = MutableStateFlow<Map<String, List<ReferralEntity>>>(
        mapOf(
            ReferralEntity.STATUS_READY to emptyList(),
            ReferralEntity.STATUS_PROGRESS to emptyList(),
            ReferralEntity.STATUS_SENT to emptyList(),
            ReferralEntity.STATUS_REPLIED to emptyList(),
            ReferralEntity.STATUS_DECLINED to emptyList()
        )
    )
    val referralsByStatus: Flow<Map<String, List<ReferralEntity>>> = _referralsByStatus.asStateFlow()

    val allStatuses = listOf(
        ReferralEntity.STATUS_READY,
        ReferralEntity.STATUS_PROGRESS,
        ReferralEntity.STATUS_SENT,
        ReferralEntity.STATUS_REPLIED,
        ReferralEntity.STATUS_DECLINED
    )

    init {
        loadReferrals()
    }

    private fun loadReferrals() {
        viewModelScope.launch {
            for (status in allStatuses) {
                referralRepository.getReferralsByStatus(status)
                    .collect { referrals ->
                        _referralsByStatus.value = _referralsByStatus.value + (status to referrals)
                    }
            }
        }
    }

    fun getReferralsForStatus(status: String): List<ReferralEntity> {
        return _referralsByStatus.value[status] ?: emptyList()
    }

    fun getReferralCount(status: String): Int {
        return getReferralsForStatus(status).size
    }

    // Add new referral
    fun addReferral(
        initials: String,
        name: String,
        company: String,
        role: String,
        `when`: String,
        body: String
    ) {
        viewModelScope.launch {
            val referral = ReferralEntity(
                initials = initials,
                name = name,
                company = company,
                role = role,
                `when` = `when`,
                status = ReferralEntity.STATUS_READY,
                body = body,
                sentAt = 0
            )
            referralRepository.upsertReferral(referral)
        }
    }

    // Update referral
    fun updateReferral(referral: ReferralEntity) {
        viewModelScope.launch {
            referralRepository.upsertReferral(referral)
        }
    }

    // Send referral
    fun sendReferral(referralId: Long) {
        viewModelScope.launch {
            val result = referralRepository.sendReferral(referralId, gmailOAuthManager)
            result.onSuccess { messageId ->
                // Success - UI updates via Flow
            }
            result.onFailure { error ->
                // Handle error
            }
        }
    }

    // Update referral status
    fun updateReferralStatus(referralId: Long, newStatus: String) {
        viewModelScope.launch {
            referralRepository.updateReferralStatus(referralId, newStatus)
        }
    }

    // Delete referral
    fun deleteReferral(referralId: Long) {
        viewModelScope.launch {
            referralRepository.deleteReferral(referralId)
        }
    }

    // Get remaining daily sends
    fun getRemainingDailySends(): Int {
        return gmailOAuthManager.getRemainingDailySends()
    }
}