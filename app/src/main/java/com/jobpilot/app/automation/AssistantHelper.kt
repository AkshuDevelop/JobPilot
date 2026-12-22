package com.jobpilot.app.automation

import com.jobpilot.app.data.db.ResumeProfileEntity
import com.jobpilot.app.data.model.JobValidityStatus
import com.jobpilot.app.data.model.JobWithApplication
import com.jobpilot.app.data.prefs.UserSettings
import java.util.Locale

/**
 * Pure Kotlin helper that supplies live Room DB context to Gemini's Assistant chat
 * and produces rich, categorized local answers whenever Gemini is unavailable or hits 503.
 */
object AssistantHelper {

    fun buildLiveContextSummary(
        jobs: List<JobWithApplication>,
        resume: ResumeProfileEntity?,
        settings: UserSettings
    ): String {
        val savedCount = jobs.count { it.job.isSaved }
        val appCount = jobs.count { it.application != null }
        val verifiedCount = jobs.count {
            JobValidityStatus.fromString(it.job.validityStatus) == JobValidityStatus.VERIFIED
        }
        val cautionCount = jobs.count {
            JobValidityStatus.fromString(it.job.validityStatus) != JobValidityStatus.VERIFIED
        }
        val remoteCount = jobs.count { it.job.isRemote }

        return buildString {
            appendLine("=== WORKSPACE STATS ===")
            appendLine("Total jobs: ${jobs.size} | Saved: $savedCount | Applications: $appCount | Verified: $verifiedCount | Caution/Flagged: $cautionCount | Remote: $remoteCount")
            appendLine("Target roles: ${settings.targetRoles}")
            appendLine("Preferred locations: ${settings.preferredLocations} (includeRemote=${settings.includeRemote}, expandNearby=${settings.expandNearbyCities})")
            appendLine()

            appendLine("=== MASTER RESUME ===")
            if (resume != null) {
                appendLine("Name: ${resume.fullName.ifBlank { "Not set" }} | Email: ${resume.email.ifBlank { "Not set" }} | File: ${resume.sourceFileName}")
                if (resume.parsedJson.isNotBlank()) {
                    appendLine("Parsed summary (truncated): ${resume.parsedJson.take(1200)}")
                }
            } else {
                appendLine("Not uploaded yet.")
            }
            appendLine()

            appendLine("=== TOP 25 JOBS IN DATABASE ===")
            jobs.sortedByDescending { it.job.matchScore }
                .take(25)
                .forEachIndexed { idx, item ->
                    val j = item.job
                    val stage = item.application?.stage ?: "None"
                    appendLine(
                        "${idx + 1}. ${j.title} @ ${j.company.ifBlank { "Unknown" }} | " +
                            "${j.location.ifBlank { if (j.isRemote) "Remote" else "Unspecified" }} | " +
                            "Source: ${j.source} | Score: ${j.matchScore}% | " +
                            "Validity: ${j.validityStatus} | Saved: ${j.isSaved} | AppStage: $stage"
                    )
                }
        }.trim()
    }

    /**
     * Deterministic local assistant reply grounded strictly in the user's real Room DB jobs.
     */
    fun buildLocalCategorizedReply(
        userPrompt: String,
        jobs: List<JobWithApplication>,
        resume: ResumeProfileEntity?
    ): String {
        if (jobs.isEmpty()) {
            return "You do not have any jobs scanned yet. Tap Scan Sources on Home (or paste a LinkedIn/X post) and I will rank and categorize your matches right here."
        }

        val lower = userPrompt.lowercase(Locale.US)
        val sortedByScore = jobs.sortedByDescending { it.job.matchScore }

        return when {
            lower.contains("flag") || lower.contains("scam") || lower.contains("caution") -> {
                val flagged = jobs.filter {
                    it.job.hasRedFlags ||
                        JobValidityStatus.fromString(it.job.validityStatus) != JobValidityStatus.VERIFIED
                }.sortedBy { it.job.validityStatus }
                if (flagged.isEmpty()) {
                    "All ${jobs.size} jobs currently look Verified with no detected scam or red-flag terms."
                } else {
                    buildString {
                        appendLine("Flagged / Caution Jobs (${flagged.size}):")
                        flagged.take(10).forEachIndexed { idx, item ->
                            val j = item.job
                            appendLine("${idx + 1}. ${j.title} @ ${j.company.ifBlank { "Unknown" }} [${j.validityStatus}, ${j.matchScore}%]")
                        }
                    }.trim()
                }
            }

            lower.contains("remote") -> {
                val remote = sortedByScore.filter { it.job.isRemote }
                if (remote.isEmpty()) {
                    "No Remote-tagged roles in your current database (${jobs.size} total). Try enabling Include Remote in Filters and scanning again."
                } else {
                    buildString {
                        appendLine("Remote Roles (${remote.size} total, showing top ${remote.size.coerceAtMost(8)}):")
                        remote.take(8).forEachIndexed { idx, item ->
                            val j = item.job
                            appendLine("${idx + 1}. ${j.title} @ ${j.company.ifBlank { "Unknown" }} — ${j.matchScore}% (${j.validityStatus}, ${j.source})")
                        }
                    }.trim()
                }
            }

            lower.contains("india") || lower.contains("wfo") || lower.contains("office") || lower.contains("hybrid") -> {
                val india = sortedByScore.filter { item ->
                    val loc = item.job.location.lowercase(Locale.US)
                    !item.job.isRemote || INDIA_KEYWORDS.any { loc.contains(it) }
                }.filter { item ->
                    val loc = item.job.location.lowercase(Locale.US)
                    INDIA_KEYWORDS.any { loc.contains(it) } || item.job.isNcr
                }
                if (india.isEmpty()) {
                    "No explicit India WFO/Hybrid roles matched yet. Check your Preferred Locations in Profile or run a fresh scan."
                } else {
                    buildString {
                        appendLine("India WFO / Hybrid Roles (${india.size} total, showing top ${india.size.coerceAtMost(8)}):")
                        india.take(8).forEachIndexed { idx, item ->
                            val j = item.job
                            appendLine("${idx + 1}. ${j.title} @ ${j.company.ifBlank { "Unknown" }} — ${j.location} (${j.matchScore}%, ${j.validityStatus})")
                        }
                    }.trim()
                }
            }

            lower.contains("top") || lower.contains("best") || lower.contains("match") -> {
                buildString {
                    appendLine("Top 5 Matches (based on your ${if (resume != null) "Master Resume + target roles" else "target roles"}):")
                    sortedByScore.take(5).forEachIndexed { idx, item ->
                        val j = item.job
                        val loc = j.location.ifBlank { if (j.isRemote) "Remote" else "Location N/A" }
                        appendLine("${idx + 1}. ${j.title} @ ${j.company.ifBlank { "Unknown" }} — ${j.matchScore}% | $loc | ${j.validityStatus}")
                    }
                    val saved = jobs.count { it.job.isSaved }
                    val apps = jobs.count { it.application != null }
                    appendLine()
                    append("Saved: $saved | Applications created: $apps | Total scanned: ${jobs.size}")
                }
            }

            else -> {
                val buckets = linkedMapOf<String, MutableList<JobWithApplication>>(
                    "AI / ML" to mutableListOf(),
                    "Android / Mobile" to mutableListOf(),
                    "Backend" to mutableListOf(),
                    "Full-Stack" to mutableListOf(),
                    "Data / Other" to mutableListOf()
                )
                sortedByScore.forEach { item ->
                    buckets.getValue(classifyDomain(item.job.title, item.job.description)).add(item)
                }
                val remoteCount = jobs.count { it.job.isRemote }
                val cautionCount = jobs.count {
                    it.job.hasRedFlags ||
                        JobValidityStatus.fromString(it.job.validityStatus) != JobValidityStatus.VERIFIED
                }

                buildString {
                    appendLine("Here is your live JobPilot breakdown (${jobs.size} jobs, $remoteCount remote, $cautionCount caution/flagged):")
                    appendLine()
                    buckets.forEach { (domain, list) ->
                        if (list.isNotEmpty()) {
                            appendLine("$domain (${list.size}):")
                            list.take(3).forEach { item ->
                                val j = item.job
                                appendLine("  - ${j.title} @ ${j.company.ifBlank { "Unknown" }} (${j.matchScore}%, ${j.validityStatus})")
                            }
                        }
                    }
                    if (resume == null) {
                        appendLine()
                        append("Tip: Upload your Master Resume PDF in Profile so scores reflect your exact projects & stack.")
                    }
                }.trim()
            }
        }
    }

    private fun classifyDomain(title: String, description: String): String {
        val text = "$title ${description.take(200)}".lowercase(Locale.US)
        return when {
            Regex("\\b(ai|ml|machine learning|llm|genai|nlp|computer vision|deep learning|rag|pytorch|tensorflow)\\b")
                .containsMatchIn(text) -> "AI / ML"
            Regex("\\b(android|kotlin|mobile|flutter|ios|react native|jetpack)\\b")
                .containsMatchIn(text) -> "Android / Mobile"
            Regex("\\b(backend|back-end|api|node|spring|django|fastapi|golang|microservices|java developer)\\b")
                .containsMatchIn(text) -> "Backend"
            Regex("\\b(full.?stack|frontend|front-end|react|next\\.js|typescript|web developer)\\b")
                .containsMatchIn(text) -> "Full-Stack"
            else -> "Data / Other"
        }
    }

    private val INDIA_KEYWORDS = listOf(
        "india", "bangalore", "bengaluru", "delhi", "new delhi", "gurgaon", "gurugram",
        "noida", "greater noida", "faridabad", "ghaziabad", "ncr", "hyderabad", "mumbai",
        "pune", "chennai", "kolkata", "chandigarh", "mohali", "ahmedabad", "jaipur"
    )
}
