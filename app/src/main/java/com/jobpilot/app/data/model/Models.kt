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
    REPLIED("Replied"),
    REPLIED_IN_SPAM("Replied (Spam)"),
    BOUNCED("Bounced"),
    AUTO_REPLY("Auto Reply"),
    FOLLOW_UP_DUE("Follow Up Due"),
    DISMISSED("Dismissed");

    companion object {
        fun fromString(value: String?): ReferralStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PENDING
        }

        /** Statuses that indicate a real human reply (not an auto-reply/bounce). */
        fun isHumanReply(status: String): Boolean =
            status.equals(REPLIED.name, ignoreCase = true) ||
                status.equals(REPLIED_IN_SPAM.name, ignoreCase = true)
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
enum class AiProviderType(val label: String) {
    NVIDIA_NIM("NVIDIA NIM"),
    GEMINI("Google Gemini");

    companion object {
        fun fromString(value: String?): AiProviderType {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NVIDIA_NIM
        }
    }
}

@Serializable
enum class PortalType(
    val label: String,
    val loginUrl: String,
    val logoutUrl: String,
    val cookieDomains: List<String>,
    val authCookieNames: List<String>
) {
    LINKEDIN(
        label = "LinkedIn",
        loginUrl = "https://www.linkedin.com/login",
        logoutUrl = "https://www.linkedin.com/m/logout/",
        cookieDomains = listOf("https://www.linkedin.com", "https://linkedin.com"),
        authCookieNames = listOf("li_at")
    ),
    INTERNSHALA(
        label = "Internshala",
        loginUrl = "https://internshala.com/login/student",
        logoutUrl = "https://internshala.com/logout",
        cookieDomains = listOf("https://internshala.com"),
        authCookieNames = listOf("PHPSESSID", "is_logged_in", "l")
    ),
    NAUKRI(
        label = "Naukri",
        loginUrl = "https://www.naukri.com/nlogin/login",
        logoutUrl = "https://www.naukri.com/nlogin/logout",
        cookieDomains = listOf("https://www.naukri.com", "https://naukri.com"),
        authCookieNames = listOf("nauk_at", "MYNAUKRI")
    ),
    WELLFOUND(
        label = "Wellfound",
        loginUrl = "https://wellfound.com/login",
        logoutUrl = "https://wellfound.com/logout",
        cookieDomains = listOf("https://wellfound.com"),
        authCookieNames = listOf("_wellfound_session", "remember_user_token")
    ),
    INSTAHYRE(
        label = "Instahyre",
        loginUrl = "https://www.instahyre.com/login/",
        logoutUrl = "https://www.instahyre.com/logout/",
        cookieDomains = listOf("https://www.instahyre.com", "https://instahyre.com"),
        authCookieNames = listOf("sessionid", "csrftoken")
    ),
    UNSTOP(
        label = "Unstop",
        loginUrl = "https://unstop.com/auth/login",
        logoutUrl = "https://unstop.com/logout",
        cookieDomains = listOf("https://unstop.com"),
        authCookieNames = listOf("auth_token", "unstop_session", "laravel_session")
    ),
    INDEED(
        label = "Indeed",
        loginUrl = "https://secure.indeed.com/auth",
        logoutUrl = "https://secure.indeed.com/account/logout",
        cookieDomains = listOf("https://in.indeed.com", "https://www.indeed.com", "https://indeed.com"),
        authCookieNames = listOf("PPID", "CTK", "INDEED_CSRF_TOKEN", "SOCK")
    );

    companion object {
        fun fromString(value: String?): PortalType? {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        }
    }
}

data class SourceDescriptor(
    val id: String,
    val label: String,
    val portalType: PortalType? = null
)

object FilterCatalog {
    val JOB_TYPES = listOf("Internship", "Full-Time", "Part-Time", "Contract / Freelance")

    val SENIORITY_LEVELS = listOf(
        "Student / Intern",
        "Fresher (0–1 yr)",
        "Junior (1–3 yrs)",
        "Mid-Level (3–5 yrs)",
        "Senior (5+ yrs)"
    )

    val TECH_DOMAINS = listOf(
        "Full Stack",
        "Frontend",
        "Backend",
        "Android / Mobile",
        "iOS",
        "AI / ML",
        "AI Automation / Agents",
        "Data Science & Analytics",
        "DevOps / Cloud",
        "Cybersecurity",
        "QA / Testing",
        "UI/UX & Product Design",
        "Product Management"
    )

    val BUSINESS_DOMAINS = listOf(
        "Marketing & Growth",
        "Content & Video",
        "Business & Operations",
        "Finance",
        "Sales / BD",
        "HR / Recruiting"
    )

    val ALL_DOMAINS = TECH_DOMAINS + BUSINESS_DOMAINS

    val ALL_SOURCES: List<SourceDescriptor> = listOf(
        SourceDescriptor("Greenhouse", "Greenhouse"),
        SourceDescriptor("Lever", "Lever"),
        SourceDescriptor("Ashby", "Ashby"),
        SourceDescriptor("Y Combinator", "Y Combinator"),
        SourceDescriptor("Remotive", "Remotive"),
        SourceDescriptor("Jobicy", "Jobicy"),
        SourceDescriptor("RemoteOK", "RemoteOK"),
        SourceDescriptor("Arbeitnow", "Arbeitnow"),
        SourceDescriptor("Google Forms", "Google Forms"),
        SourceDescriptor("LinkedIn", "LinkedIn", PortalType.LINKEDIN),
        SourceDescriptor("Internshala", "Internshala", PortalType.INTERNSHALA),
        SourceDescriptor("Naukri", "Naukri", PortalType.NAUKRI),
        SourceDescriptor("Wellfound", "Wellfound", PortalType.WELLFOUND),
        SourceDescriptor("Instahyre", "Instahyre", PortalType.INSTAHYRE),
        SourceDescriptor("Unstop", "Unstop", PortalType.UNSTOP),
        SourceDescriptor("Indeed", "Indeed", PortalType.INDEED),
        SourceDescriptor("Serper Dorks", "Serper Dorks")
    )

    val ALL_SOURCE_IDS: Set<String> = ALL_SOURCES.map { it.id }.toSet()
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
    val contactName: String = "",
    /** True when the portal card / JD indicates a paid role (stipend or salary). */
    val isPaid: Boolean = true,
    /** Minimum monthly stipend/salary in INR parsed from the card or JD text (0 = unknown/unfiltered). */
    val minStipendMonthlyInr: Int = 0,
    /** Maximum monthly stipend/salary in INR parsed from the card or JD text. */
    val maxStipendMonthlyInr: Int = 0,
    /** Human-readable compensation label from the portal card (e.g. "₹15,000/month", "Unpaid"). */
    val compensationLabel: String = "",
    /** Epoch milliseconds when the posting was first seen / posted, when available. */
    val postedAtMillis: Long = 0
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
data class PortalCrawlReport(
    val jobs: List<DiscoveredJob> = emptyList(),
    val portalsNeedingLogin: List<String> = emptyList()
)

@Serializable
data class ScanSummary(
    val fetchedCount: Int = 0,
    val insertedCount: Int = 0,
    val duplicateCount: Int = 0,
    val sourcesSucceeded: List<String> = emptyList(),
    val errors: List<String> = emptyList(),
    val insertedJobIds: List<Long> = emptyList(),
    val portalsNeedingLogin: List<String> = emptyList()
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
