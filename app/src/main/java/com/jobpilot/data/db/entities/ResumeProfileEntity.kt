package com.jobpilot.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "resume_profiles")
data class ResumeProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val linkedinUrl: String = "",
    val githubUrl: String = "",
    val portfolioUrl: String = "",
    val location: String = "",
    val summary: String = "",
    val educationJson: String = "[]",
    val experienceJson: String = "[]",
    val projectsJson: String = "[]",
    val skillsJson: String = "[]",
    val certificationsJson: String = "[]",
    val achievementsJson: String = "[]",
    val parsedJson: String = "{}",
    val sourceFilePath: String = "",
    val createdAt: Long = Instant.now().toEpochMilli(),
    val updatedAt: Long = Instant.now().toEpochMilli()
) {
    companion object {
        const val TABLE_NAME = "resume_profiles"
    }
}