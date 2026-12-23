package com.jobpilot.data.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(
    tableName = "applications",
    foreignKeys = [
        ForeignKey(
            entity = JobEntity::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("jobId")]
)
data class ApplicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobId: Long,
    val segment: String = "ready",
    val subject: String = "",
    val body: String = "",
    val sentAt: Long = 0,
    val deliveryStatus: String = "",
    val updatedAt: Long = 0
) {
    companion object {
        const val SEGMENT_READY = "ready"
        const val SEGMENT_PROGRESS = "progress"
        const val SEGMENT_SENT = "sent"
        const val DELIVERY_PENDING = "pending"
        const val DELIVERY_SENT = "sent"
        const val DELIVERY_FAILED = "failed"
        const val DELIVERY_BOUNCED = "bounced"
    }
}