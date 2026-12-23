package com.jobpilot.automation.tailor

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jobpilot.automation.benchmarker.KeywordBenchmarker
import com.jobpilot.automation.gemini.GeminiClient
import com.jobpilot.automation.pdf.PdfBuilder
import com.jobpilot.data.db.entities.JobEntity
import com.jobpilot.data.db.entities.ResumeProfileEntity
import com.jobpilot.data.prefs.EncryptedPrefsVault
import java.security.MessageDigest

class ResumeTailorEngine(
    private val context: Context,
    private val keywordBenchmarker: KeywordBenchmarker,
    private val geminiClient: GeminiClient,
    private val pdfBuilder: PdfBuilder
) {
    
    private val gson = Gson()
    private val vault = EncryptedPrefsVault(context)
    
    data class TailorRequest(
        val job: JobEntity,
        val resumeProfile: ResumeProfileEntity
    )
    
    data class TailoredResumeResult(
        val pdfPath: String,
        val keywordsMatched: List<String>,
        val gaps: List<String>,
        val changeLog: List<String>,
        val jdRedFlags: List<String>,
        val coldEmail: String,
        val referralDraft: String,
        val tailoredResumeJson: String
    )
    
    suspend fun tailorResume(request: TailorRequest): TailoredResumeResult {
        // Step 1: Benchmark keywords
        val roleFamily = detectRoleFamily(request.job)
        val benchmarkRequest = KeywordBenchmarker.BenchmarkRequest(
            targetJD = request.job.initial,
            roleFamily = roleFamily
        )
        val benchmarkResult = keywordBenchmarker.getBenchmarkedKeywords(benchmarkRequest)
        
        // Step 2: Prepare Gemini request
        val masterResumeJson = if (request.resumeProfile.parsedJson.isNotBlank()) {
            request.resumeProfile.parsedJson
        } else {
            buildMasterResumeJson(request.resumeProfile)
        }
        
        val benchmarkKeywordsJson = gson.toJson(benchmarkResult.allRanked.map { it.term })
        val roleMode = detectRoleMode(request.job, request.resumeProfile)
        
        val geminiRequest = GeminiClient.RequestPayload(
            masterResumeJson = masterResumeJson,
            targetJD = request.job.initial,
            benchmarkKeywordsJson = benchmarkKeywordsJson,
            roleMode = roleMode
        )
        
        // Step 3: Call Gemini (single structured call)
        val geminiResponse = geminiClient.generateTailoredResume(geminiRequest)
        
        // Step 4: Build PDF
        val pdfFile = pdfBuilder.buildResumePdf(
            request.resumeProfile,
            TailoredResumeResult(
                pdfPath = "",
                keywordsMatched = geminiResponse.keywordsMatched,
                gaps = geminiResponse.gaps,
                changeLog = geminiResponse.changeLog,
                jdRedFlags = geminiResponse.jdRedFlags,
                coldEmail = geminiResponse.coldEmailJson,
                referralDraft = geminiResponse.referralDraftJson,
                tailoredResumeJson = geminiResponse.tailoredResumeJson
            ),
            request.job.title
        )
        
        // Step 5: Verify and return
        return TailoredResumeResult(
            pdfPath = pdfFile.absolutePath,
            keywordsMatched = geminiResponse.keywordsMatched,
            gaps = geminiResponse.gaps,
            changeLog = geminiResponse.changeLog,
            jdRedFlags = geminiResponse.jdRedFlags,
            coldEmail = geminiResponse.coldEmailJson,
            referralDraft = geminiResponse.referralDraftJson,
            tailoredResumeJson = geminiResponse.tailoredResumeJson
        )
    }
    
    private fun detectRoleFamily(job: JobEntity): String {
        val text = "${job.title} ${job.initial}".lowercase()
        
        return when {
            text.contains("machine learning") || text.contains("ml engineer") || text.contains("ai engineer") -> "AI/ML Engineering"
            text.contains("data scientist") || text.contains("data analyst") -> "Data Science"
            text.contains("backend") || text.contains("server") || text.contains("api") -> "Backend Engineering"
            text.contains("frontend") || text.contains("react") || text.contains("ui") || text.contains("ux") -> "Frontend Engineering"
            text.contains("full stack") || text.contains("fullstack") -> "Full Stack Engineering"
            text.contains("devops") || text.contains("sre") || text.contains("platform") || text.contains("infrastructure") -> "DevOps/Platform"
            text.contains("mobile") || text.contains("android") || text.contains("ios") || text.contains("flutter") -> "Mobile Engineering"
            text.contains("qa") || text.contains("test") || text.contains("quality") -> "QA/Testing"
            text.contains("security") || text.contains("secops") -> "Security Engineering"
            else -> "Software Engineering"
        }
    }
    
    private fun detectRoleMode(job: JobEntity, profile: ResumeProfileEntity): String {
        val jdLower = "${job.title} ${job.initial}".lowercase()
        val hasInternKeywords = jdLower.contains("intern") || jdLower.contains("trainee") || jdLower.contains("graduate") || jdLower.contains("entry level") || jdLower.contains("entry-level")
        val hasAiMlKeywords = jdLower.contains("machine learning") || jdLower.contains("ml engineer") || jdLower.contains("ai engineer") || jdLower.contains("data scientist") || jdLower.contains("llm") || jdLower.contains("rag") || jdLower.contains("prompt engineering")
        
        val experienceYears = estimateExperienceYears(profile)
        
        return when {
            hasAiMlKeywords -> "AI/ML/Data"
            hasInternKeywords || experienceYears < 1.0 -> "Intern/Fresher"
            else -> "Full-Time"
        }
    }
    
    private fun estimateExperienceYears(profile: ResumeProfileEntity): Double {
        // Parse experienceJson to calculate years
        // Simplified implementation
        return try {
            val expArray = JsonParser.parseString(profile.experienceJson).asJsonArray
            var totalMonths = 0
            for (item in expArray) {
                val obj = item.asJsonObject
                val start = obj.get("startDate")?.asString ?: ""
                val end = obj.get("endDate")?.asString ?: ""
                totalMonths += calculateMonthsBetween(start, end)
            }
            totalMonths / 12.0
        } catch (e: Exception) {
            0.0
        }
    }
    
    private fun calculateMonthsBetween(start: String, end: String): Int {
        // Simplified date parsing
        return try {
            val startYear = start.takeLast(4).toIntOrNull() ?: 0
            val endYear = if (end.lowercase() == "present") java.time.Year.now().value else end.takeLast(4).toIntOrNull() ?: 0
            val startMonth = extractMonth(start)
            val endMonth = extractMonth(end)
            (endYear - startYear) * 12 + (endMonth - startMonth)
        } catch (e: Exception) {
            0
        }
    }
    
    private fun extractMonth(dateStr: String): Int {
        val months = mapOf(
            "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4,
            "may" to 5, "jun" to 6, "jul" to 7, "aug" to 8,
            "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12
        )
        val lower = dateStr.lowercase()
        return months.entries.firstOrNull { lower.contains(it.key) }?.value ?: 1
    }
    
    private fun buildMasterResumeJson(profile: ResumeProfileEntity): String {
        val json = JsonObject()
        json.addProperty("fullName", profile.fullName)
        json.addProperty("email", profile.email)
        json.addProperty("phone", profile.phone)
        json.addProperty("linkedin", profile.linkedinUrl)
        json.addProperty("github", profile.githubUrl)
        json.addProperty("portfolio", profile.portfolioUrl)
        json.addProperty("location", profile.location)
        json.addProperty("summary", profile.summary)
        json.add("education", JsonParser.parseString(profile.educationJson))
        json.add("experience", JsonParser.parseString(profile.experienceJson))
        json.add("projects", JsonParser.parseString(profile.projectsJson))
        json.add("skills", JsonParser.parseString(profile.skillsJson))
        json.add("certifications", JsonParser.parseString(profile.certificationsJson))
        json.add("achievements", JsonParser.parseString(profile.achievementsJson))
        return gson.toJson(json)
    }
}