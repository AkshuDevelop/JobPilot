package com.jobpilot.app.data.model

import com.jobpilot.app.data.db.ApplicationEntity
import com.jobpilot.app.data.db.JobEntity
import kotlinx.serialization.Serializable

@Serializable
enum class JobStage(val label: String) {
    READY("Ready"),
    PROGRESS("In Progress"),
    SENT("Sent");

    companion object {
        fun fromString(value: String?): JobStage {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: READY
        }
    }
}

@Serializable
enum class ReferralStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    SENT("Sent"),
    DISMISSED("Dismissed");

    companion object {
        fun fromString(value: String?): ReferralStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PENDING
        }
    }
}

@Serializable
enum class RoleMode(val label: String) {
    INTERN_FRESHER("Intern / Fresher"),
    FULL_TIME("Full-Time"),
    AI_ML("AI / ML");

    companion object {
        fun fromString(value: String?): RoleMode {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: FULL_TIME
        }
    }
}

@Serializable
enum class AppearanceMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromString(value: String?): AppearanceMode {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
        }
    }
}

@Serializable
enum class JobValidityStatus(val label: String) {
    VERIFIED("Verified"),
    CAUTION("Caution"),
    LIKELY_SCAM("Likely Scam");

    companion object {
        fun fromString(value: String?): JobValidityStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CAUTION
        }
    }
}

@Serializable
data class ReferralCandidate(
    val name: String = "",
    val title: String = "",
    val company: String = "",
    val linkedInUrl: String = "",
    val email: String = "",
    val source: String = "",
    val snippet: String = ""
)

@Serializable
data class EducationEntry(
    val institution: String = "",
    val degree: String = "",
    val location: String = "",
    val dateRange: String = "",
    val gpa: String = "",
    val highlights: List<String> = emptyList()
)

@Serializable
data class ExperienceEntry(
    val role: String = "",
    val company: String = "",
    val location: String = "",
    val dateRange: String = "",
    val bullets: List<String> = emptyList()
)

@Serializable
data class ProjectEntry(
    val title: String = "",
    val techStack: String = "",
    val link: String = "",
    val dateRange: String = "",
    val bullets: List<String> = emptyList()
)

@Serializable
data class CertificationEntry(
    val name: String = "",
    val issuer: String = "",
    val date: String = "",
    val credentialUrl: String = ""
)

@Serializable
data class ResumeProfileData(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val linkedIn: String = "",
    val github: String = "",
    val portfolio: String = "",
    val summary: String = "",
    val education: List<EducationEntry> = emptyList(),
    val experiences: List<ExperienceEntry> = emptyList(),
    val projects: List<ProjectEntry> = emptyList(),
    val skills: List<SkillCategoryLine> = emptyList(),
    val certifications: List<CertificationEntry> = emptyList()
)

@Serializable
data class SkillCategoryLine(
    val category: String = "",
    val skills: String = ""
)

@Serializable
data class TailoredProject(
    val title: String = "",
    val techStack: String = "",
    val link: String = "",
    val bullets: List<String> = emptyList()
)

@Serializable
data class TailoredExperience(
    val role: String = "",
    val company: String = "",
    val location: String = "",
    val dateRange: String = "",
    val bullets: List<String> = emptyList()
)

@Serializable
data class TailoredResumeOutput(
    val fullName: String = "",
    val contactLine: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val linkedIn: String = "",
    val github: String = "",
    val portfolio: String = "",
    val roleMode: RoleMode = RoleMode.FULL_TIME,
    val summary: String = "",
    val education: List<EducationEntry> = emptyList(),
    val experiences: List<TailoredExperience> = emptyList(),
    val projects: List<TailoredProject> = emptyList(),
    val skillLines: List<SkillCategoryLine> = emptyList(),
    val certifications: List<CertificationEntry> = emptyList(),
    val antiSlopNotes: List<String> = emptyList()
)

@Serializable
data class KeywordAnalysis(
    val mustHaveMatched: List<String> = emptyList(),
    val preferredMatched: List<String> = emptyList(),
    val verbPhrasesMatched: List<String> = emptyList(),
    val genuineGaps: List<String> = emptyList(),
    val benchmarkSources: List<String> = emptyList()
)

@Serializable
data class GeminiEvaluationResult(
    val matchScore: Int = 0,
    val matchRationale: String = "",
    val roleMode: RoleMode = RoleMode.FULL_TIME,
    val isRemote: Boolean = false,
    val isNcr: Boolean = false,
    val redFlags: List<String> = emptyList(),
    val keywordAnalysis: KeywordAnalysis = KeywordAnalysis(),
    val tailoredResume: TailoredResumeOutput = TailoredResumeOutput(),
    val changeLog: List<String> = emptyList(),
    val emailSubject: String = "",
    val emailBody: String = "",
    val emailTo: String = "",
    val contactName: String = "",
    val referralDraftSubject: String = "",
    val referralDraftBody: String = ""
)

@Serializable
data class ParsedPostInfo(
    val title: String = "",
    val company: String = "",
    val location: String = "",
    val url: String = "",
    val description: String = "",
    val contactEmail: String = "",
    val contactName: String = "",
    val isRemote: Boolean = false,
    val isNcr: Boolean = false,
    val source: String = "Manual Paste"
)

data class JobWithApplication(
    val job: JobEntity,
    val application: ApplicationEntity?
)

@Serializable
data class DiscoveredJob(
    val title: String,
    val company: String = "",
    val location: String = "",
    val source: String = "",
    val url: String = "",
    val description: String = "",
    val isRemote: Boolean = false,
    val isNcr: Boolean = false,
    val contactEmail: String = "",
    val contactName: String = ""
)

@Serializable
data class DashboardStats(
    val jobsScanned: Int = 0,
    val readyToSend: Int = 0,
    val applicationsSent: Int = 0,
    val referralsSent: Int = 0,
    val emailsSentToday: Int = 0,
    val dailyEmailCap: Int = 25
)

@Serializable
data class ScanSummary(
    val fetchedCount: Int = 0,
    val insertedCount: Int = 0,
    val duplicateCount: Int = 0,
    val sourcesSucceeded: List<String> = emptyList(),
    val errors: List<String> = emptyList(),
    val insertedJobIds: List<Long> = emptyList()
)

@Serializable
data class ApplicantProfile(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val currentLocation: String = "",
    val willingToRelocate: String = "Yes",
    val linkedInUrl: String = "",
    val githubUrl: String = "",
    val portfolioUrl: String = "",
    val college: String = "",
    val degree: String = "",
    val branch: String = "",
    val graduationYear: String = "",
    val cgpa: String = "",
    val twelfthSchool: String = "",
    val twelfthPercentage: String = "",
    val tenthSchool: String = "",
    val tenthPercentage: String = "",
    val currentRole: String = "",
    val yearsExperience: String = "",
    val availability: String = "",
    val workAuthorization: String = "Indian Citizen",
    val expectedCtcOrStipend: String = "",
    val skillsSummary: String = "",
    val bioPitch: String = ""
) {
    val firstName: String
        get() = fullName.trim().substringBefore(' ', "").trim()

    val lastName: String
        get() {
            val trimmed = fullName.trim()
            return if (' ' in trimmed) trimmed.substringAfter(' ').trim() else ""
        }
}
