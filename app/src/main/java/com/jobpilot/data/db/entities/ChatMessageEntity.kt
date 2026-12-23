package com.jobpilot.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val text: String,
    val timestamp: Long = Instant.now().toEpochMilli()
) {
    companion object {
        const val SENDER_USER = "user"
        const val SENDER_BOT = "bot"
    }
}