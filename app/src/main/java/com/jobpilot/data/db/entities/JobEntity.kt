package com.jobpilot.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "jobs")
data class JobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val urlHash: String,
    val initial: String = "",
    val title: String = "",
    val company: String = "",
    val city: String = "",
    val stipend: String = "",
    val type: String = "",
    val source: String = "",
    val bannerUrl: String = "",
    val matchNote: String = "",
    val matchedProject: String = "",
    val recruiterEmail: String = "",
    val status: String = "new",
    val referralAsked: Boolean = false,
    val emailSubject: String = "",
    val emailBody: String = "",
    val createdAt: Long = Instant.now().toEpochMilli(),
    val updatedAt: Long = Instant.now().toEpochMilli()
) {
    companion object {
        const val STATUS_NEW = "new"
        const val STATUS_READY = "ready"
        const val STATUS_PROGRESS = "progress"
        const val STATUS_SENT = "sent"
        const val STATUS_REJECTED = "rejected"
        const val STATUS_ARCHIVED = "archived"
    }
}