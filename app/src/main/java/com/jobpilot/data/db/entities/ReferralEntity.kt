package com.jobpilot.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "referrals")
data class ReferralEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val initials: String = "",
    val name: String = "",
    val company: String = "",
    val role: String = "",
    val `when`: String = "",
    val status: String = "ready",
    val body: String = "",
    val sentAt: Long = 0
) {
    companion object {
        const val STATUS_READY = "ready"
        const val STATUS_PROGRESS = "progress"
        const val STATUS_SENT = "sent"
        const val STATUS_REPLIED = "replied"
        const val STATUS_DECLINED = "declined"
    }
}