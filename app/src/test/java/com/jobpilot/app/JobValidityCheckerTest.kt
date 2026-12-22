package com.jobpilot.app

import com.jobpilot.app.data.db.ResumeProfileEntity
import com.jobpilot.app.data.model.JobValidityChecker
import com.jobpilot.app.data.model.JobValidityStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JobValidityCheckerTest {

    @Test
    fun scamPost_withFeeBondAndWhatsapp_isFlaggedLikelyScam() {
        val result = JobValidityChecker.evaluate(
            title = "Android Intern",
            company = "",
            location = "Remote",
            url = "https://bit.ly/fakejob",
            source = "Manual Paste",
            description = "Unpaid internship with training bond of 2 years. Pay registration fee of Rs 500. Ping on WhatsApp only.",
            contactEmail = "recruiter123@gmail.com",
            isRemote = true
        )

        assertEquals(JobValidityStatus.LIKELY_SCAM.name, result.status)
        assertTrue(result.redFlags.any { it.contains("fee", ignoreCase = true) })
        assertTrue(result.redFlags.any { it.contains("bond", ignoreCase = true) })
        assertTrue(result.redFlags.any { it.contains("Unpaid", ignoreCase = true) })
        assertTrue(result.redFlags.any { it.contains("WhatsApp", ignoreCase = true) })
        assertTrue(result.redFlags.any { it.contains("shortened URL", ignoreCase = true) })
        assertTrue(result.redFlags.any { it.contains("Missing company", ignoreCase = true) })
        assertTrue(result.matchScore < 40)
    }

    @Test
    fun unpaidOnlyPost_isCautionNotVerified() {
        val result = JobValidityChecker.evaluate(
            title = "AI ML Intern",
            company = "Small Startup",
            location = "Bangalore",
            url = "https://boards.greenhouse.io/smallstartup/jobs/101",
            source = "Greenhouse",
            description = "This is an unpaid internship focused on Python and machine learning models.",
            contactEmail = "hr@smallstartup.io",
            isRemote = false
        )

        assertEquals(JobValidityStatus.CAUTION.name, result.status)
        assertTrue(result.redFlags.any { it.contains("Unpaid", ignoreCase = true) })
    }

    @Test
    fun verifiedAtsPost_scoresHighAgainstResumeAndLocation() {
        val resume = ResumeProfileEntity(
            id = 1,
            fullName = "Aarav Sharma",
            rawText = "Kotlin Jetpack Compose Room WorkManager OkHttp Coroutines Android SQL Python PyTorch LLM",
            parsedJson = """{"skills":[{"category":"Android","skills":"Kotlin, Jetpack Compose, Room"}]}""",
            updatedAt = 0L
        )

        val result = JobValidityChecker.evaluate(
            title = "Android Developer Intern",
            company = "Acme Tech",
            location = "Noida, India",
            url = "https://boards.greenhouse.io/acmetech/jobs/4567",
            source = "Greenhouse",
            description = "Build modern Android apps using Kotlin, Jetpack Compose, Room, OkHttp, WorkManager, and Coroutines. You will collaborate on offline-first mobile features, write unit tests, and ship reliable releases to users across India.",
            contactEmail = "talent@acmetech.io",
            isRemote = false,
            resume = resume,
            targetRoles = listOf("Android Developer", "Software Engineer Intern"),
            preferredLocations = listOf("Delhi", "Bangalore"),
            expandNearby = true,
            includeRemote = true
        )

        assertEquals(JobValidityStatus.VERIFIED.name, result.status)
        assertTrue(result.redFlags.isEmpty())
        assertTrue("Expected high match score, got ${result.matchScore}", result.matchScore >= 75)
        assertTrue(result.matchRationale.contains("Strong role match"))
        assertTrue(result.matchRationale.contains("Preferred location"))
    }

    @Test
    fun isRelevantToTargetRoles_blocksMarketingAndExecutiveMismatches() {
        val roles = listOf("AI/ML Intern", "Android Developer", "Software Engineer Intern", "SDE Fresher")

        assertTrue(
            !JobValidityChecker.isRelevantToTargetRoles(
                title = "Head of Marketing and Communications",
                description = "Lead brand strategy, PR campaigns, and social media.",
                targetRoles = roles
            )
        )
        assertTrue(
            !JobValidityChecker.isRelevantToTargetRoles(
                title = "Senior HR Manager",
                description = "Own people ops, payroll, and employee engagement.",
                targetRoles = roles
            )
        )
        assertTrue(
            !JobValidityChecker.isRelevantToTargetRoles(
                title = "VP of Engineering",
                description = "Lead 200+ engineers across global offices.",
                targetRoles = roles
            )
        )
        assertTrue(
            JobValidityChecker.isRelevantToTargetRoles(
                title = "AI/ML Intern",
                description = "Build LLM pipelines with Python and PyTorch.",
                targetRoles = roles
            )
        )
        assertTrue(
            JobValidityChecker.isRelevantToTargetRoles(
                title = "Android Developer",
                description = "Work on Kotlin and Jetpack Compose.",
                targetRoles = roles
            )
        )
        assertTrue(
            JobValidityChecker.isRelevantToTargetRoles(
                title = "Software Engineer Intern",
                description = "Backend and mobile systems.",
                targetRoles = roles
            )
        )
    }

    @Test
    fun isRelevantToTargetRoles_strictlyBlocksSeniorLeadStaffAndHighExpForEarlyCareer() {
        val earlyCareerRoles = listOf("Software Engineer Intern", "Android Developer Fresher", "AI/ML Intern")

        val rejectedTitles = listOf(
            "Senior Full Stack Software Engineer" to "Build scalable web apps.",
            "Senior Developer" to "Work with React and Node.js.",
            "Staff Backend Engineer" to "Own distributed storage.",
            "Lead Engineer" to "Lead a squad of 6 engineers.",
            "Software Engineer" to "Requires 5+ years experience in Kotlin and Android."
        )
        rejectedTitles.forEach { (title, desc) ->
            assertTrue(
                "Expected '$title' ('$desc') to be rejected for early-career targets",
                !JobValidityChecker.isRelevantToTargetRoles(title, desc, earlyCareerRoles)
            )
        }

        val acceptedTitles = listOf(
            "Software Engineer Intern" to "0-1 years experience in Kotlin or Python.",
            "Android Developer (Fresher)" to "Fresh graduates welcome.",
            "AI/ML Intern" to "Build RAG prototypes with Python and Gemini."
        )
        acceptedTitles.forEach { (title, desc) ->
            assertTrue(
                "Expected '$title' to be accepted for early-career targets",
                JobValidityChecker.isRelevantToTargetRoles(title, desc, earlyCareerRoles)
            )
        }
    }

    @Test
    fun extractResumeKeywords_extractsTechStackAndBoostsMatchingJobs() {
        val resume = ResumeProfileEntity(
            id = 1,
            fullName = "Akshat Kumar",
            rawText = "BCA student building apps with Kotlin, Jetpack Compose, React, Node.js, and Python.",
            parsedJson = "",
            updatedAt = 0L
        )
        val keywords = JobValidityChecker.extractResumeKeywords(resume = resume, profile = null)

        assertTrue("kotlin" in keywords)
        assertTrue("jetpack compose" in keywords)
        assertTrue("react" in keywords)
        assertTrue("node.js" in keywords)
        assertTrue("python" in keywords)

        val matched = JobValidityChecker.evaluate(
            title = "Android Developer Intern",
            company = "Razorpay",
            location = "Bangalore",
            url = "https://boards.greenhouse.io/razorpay/jobs/999",
            source = "Greenhouse",
            description = "Internship working on Kotlin, Jetpack Compose, and Python tooling.",
            contactEmail = "careers@razorpay.com",
            isRemote = false,
            resume = resume,
            targetRoles = listOf("Android Developer Intern"),
            preferredLocations = listOf("Bangalore")
        )
        val unmatched = JobValidityChecker.evaluate(
            title = "Software Engineer Intern",
            company = "Razorpay",
            location = "Bangalore",
            url = "https://boards.greenhouse.io/razorpay/jobs/998",
            source = "Greenhouse",
            description = "Internship working on COBOL and mainframe batch scripts.",
            contactEmail = "careers@razorpay.com",
            isRemote = false,
            resume = resume,
            targetRoles = listOf("Android Developer Intern"),
            preferredLocations = listOf("Bangalore")
        )
        assertTrue(
            "Expected resume-matched score (${matched.matchScore}) > unmatched (${unmatched.matchScore})",
            matched.matchScore > unmatched.matchScore
        )
    }
}
