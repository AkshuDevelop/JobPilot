package com.jobpilot.automation.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.Typeface
import android.net.Uri
import android.os.Environment
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.jobpilot.automation.tailor.TailoredResumeResult
import com.jobpilot.data.db.entities.ResumeProfileEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

class PdfBuilder(private val context: Context) {
    
    private val pageWidth = 595.28f // A4 width in points (72 dpi)
    private val pageHeight = 841.89f // A4 height in points
    private val marginLeft = 0.6f * 72 // 0.6 inches
    private val marginRight = 0.6f * 72
    private val marginTop = 0.6f * 72
    private val marginBottom = 0.6f * 72
    private val contentWidth = pageWidth - marginLeft - marginRight
    
    private val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        textSize = 17f
        color = Color.BLACK
        isLinearText = true // Disable ligatures
    }
    
    private val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        textSize = 12f
        color = Color.BLACK
        isLinearText = true
    }
    
    private val subheadingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        textSize = 11f
        color = Color.BLACK
        isLinearText = true
    }
    
    private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textSize = 10f
        color = Color.BLACK
        isLinearText = true
    }
    
    private val linkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textSize = 10f
        color = Color.BLACK
        isLinearText = true
        // Links will be drawn as plain text but clickable in PDF
    }
    
    private val smallPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textSize = 9f
        color = Color.BLACK
        isLinearText = true
    }
    
    private val dateFormat = SimpleDateFormat("MMM yyyy", Locale.US)
    
    fun buildResumePdf(
        profile: ResumeProfileEntity,
        result: TailoredResumeResult,
        targetRole: String
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        
        var y = marginTop
        val changeLog = mutableListOf<String>()
        
        // Parse tailored resume JSON
        val tailored = com.google.gson.Gson().fromJson(result.tailoredResumeJson, TailoredResumeData::class.java)
        
        // Name
        y = drawText(canvas, tailored.contact.name, namePaint, marginLeft, y, contentWidth)
        y += 4
        
        // Contact line
        val contactParts = mutableListOf<String>()
        if (tailored.contact.email.isNotBlank()) contactParts.add(tailored.contact.email)
        if (tailored.contact.phone.isNotBlank()) contactParts.add(tailored.contact.phone)
        if (tailored.contact.location.isNotBlank()) contactParts.add(tailored.contact.location)
        if (tailored.contact.linkedin.isNotBlank()) contactParts.add("LinkedIn")
        if (tailored.contact.github.isNotBlank()) contactParts.add("GitHub")
        if (tailored.contact.portfolio.isNotBlank()) contactParts.add("Portfolio")
        
        y = drawContactLine(canvas, contactParts, tailored.contact, bodyPaint, linkPaint, marginLeft, y, contentWidth)
        y += 8
        
        // Horizontal rule
        y = drawHorizontalRule(canvas, y)
        y += 6
        
        // Role-mode specific section order
        val roleMode = detectRoleMode(tailored, profile)
        
        when (roleMode) {
            RoleMode.INTERN_FRESHER -> {
                y = drawEducationSection(canvas, tailored.education, y, changeLog)
                y = drawProjectsSection(canvas, tailored.projects, y, changeLog)
                y = drawExperienceSection(canvas, tailored.experience, y, changeLog)
                y = drawSkillsSection(canvas, tailored.skills, y, changeLog)
                y = drawCertificationsSection(canvas, tailored.certifications, y, changeLog)
            }
            RoleMode.FULL_TIME -> {
                if (tailored.summary.isNotBlank()) {
                    y = drawSummarySection(canvas, tailored.summary, y, changeLog)
                }
                if (tailored.experience.isNotEmpty() || tailored.projects.isNotEmpty()) {
                    y = drawExperienceSection(canvas, tailored.experience, y, changeLog)
                    y = drawProjectsSection(canvas, tailored.projects, y, changeLog)
                } else {
                    y = drawProjectsSection(canvas, tailored.projects, y, changeLog)
                    y = drawExperienceSection(canvas, tailored.experience, y, changeLog)
                }
                y = drawSkillsSection(canvas, tailored.skills, y, changeLog)
                y = drawEducationSection(canvas, tailored.education, y, changeLog)
            }
            RoleMode.AI_ML_DATA -> {
                if (tailored.summary.isNotBlank()) {
                    y = drawSummarySection(canvas, tailored.summary, y, changeLog)
                }
                y = drawProjectsSection(canvas, tailored.projects, y, changeLog)
                y = drawExperienceSection(canvas, tailored.experience, y, changeLog)
                y = drawSkillsSection(canvas, tailored.skills, y, changeLog)
                y = drawEducationSection(canvas, tailored.education, y, changeLog)
            }
        }
        
        // Ensure we don't exceed page height - apply trimming if needed
        if (y > pageHeight - marginBottom) {
            // In a real implementation, we'd re-layout with trimming
            // For now, log that trimming would be needed
            changeLog.add("WARNING: Content exceeds 1 page - trimming needed")
        }
        
        document.finishPage(page)
        
        // Save file
        val fileName = generateFileName(tailored.contact.name, targetRole)
        val file = File(context.filesDir, fileName)
        
        FileOutputStream(file).use { output ->
            document.writeTo(output)
        }
        document.close()
        
        // Update result with change log
        result.changeLog.addAll(changeLog)
        
        return file
    }
    
    private fun drawText(
        canvas: android.graphics.Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        maxWidth: Float
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.2f)
            .build()
        
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        
        return y + layout.height
    }
    
    private fun drawContactLine(
        canvas: android.graphics.Canvas,
        parts: List<String>,
        contact: ContactInfo,
        bodyPaint: TextPaint,
        linkPaint: TextPaint,
        x: Float,
        y: Float,
        maxWidth: Float
    ): Float {
        val separator = "  •  "
        var currentX = x
        
        for ((index, part) in parts.withIndex()) {
            val isLink = part in listOf("LinkedIn", "GitHub", "Portfolio")
            val paint = if (isLink) linkPaint else bodyPaint
            val text = if (isLink) {
                when (part) {
                    "LinkedIn" -> contact.linkedin
                    "GitHub" -> contact.github
                    "Portfolio" -> contact.portfolio
                    else -> part
                }
            } else part
            
            val textWidth = paint.measureText(text)
            if (currentX + textWidth > x + maxWidth) {
                // Move to next line
                currentX = x
                y += bodyPaint.fontMetrics.descent - bodyPaint.fontMetrics.ascent + 2
            }
            
            canvas.drawText(text, currentX, y - bodyPaint.fontMetrics.ascent, paint)
            currentX += textWidth
            
            if (index < parts.lastIndex) {
                val sepWidth = bodyPaint.measureText(separator)
                if (currentX + sepWidth > x + maxWidth) {
                    currentX = x
                    y += bodyPaint.fontMetrics.descent - bodyPaint.fontMetrics.ascent + 2
                }
                canvas.drawText(separator, currentX, y - bodyPaint.fontMetrics.ascent, bodyPaint)
                currentX += sepWidth
            }
        }
        
        return y + (bodyPaint.fontMetrics.descent - bodyPaint.fontMetrics.ascent) + 2
    }
    
    private fun drawHorizontalRule(canvas: android.graphics.Canvas, y: Float): Float {
        val paint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 0.5f
        }
        canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, paint)
        return y + 2
    }
    
    private fun drawSectionHeader(canvas: android.graphics.Canvas, title: String, y: Float): Float {
        val paint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 1f
        }
        // Top line
        canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, paint)
        y += 4
        
        y = drawText(canvas, title.uppercase(Locale.US), headingPaint, marginLeft, y, contentWidth)
        y += 2
        
        // Bottom line
        canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, paint)
        return y + 6
    }
    
    private fun drawSummarySection(canvas: android.graphics.Canvas, summary: String, y: Float, changeLog: MutableList<String>): Float {
        y = drawSectionHeader(canvas, "Summary", y)
        y = drawText(canvas, summary, bodyPaint, marginLeft, y, contentWidth)
        return y + 8
    }
    
    private fun drawEducationSection(
        canvas: android.graphics.Canvas,
        education: List<EducationItem>,
        y: Float,
        changeLog: MutableList<String>
    ): Float {
        if (education.isEmpty()) return y
        
        y = drawSectionHeader(canvas, "Education", y)
        
        for (edu in education) {
            val header = "${edu.degree} in ${edu.field}"
            val subHeader = "${edu.institution}  |  ${formatDate(edu.startDate)} - ${formatDate(edu.endDate)}"
            
            y = drawText(canvas, header, subheadingPaint, marginLeft, y, contentWidth)
            y = drawText(canvas, subHeader, bodyPaint, marginLeft, y, contentWidth)
            
            if (edu.cgpa.isNotBlank()) {
                y = drawText(canvas, "CGPA: ${edu.cgpa}", smallPaint, marginLeft, y, contentWidth)
            }
            y += 4
        }
        return y + 4
    }
    
    private fun drawExperienceSection(
        canvas: android.graphics.Canvas,
        experience: List<ExperienceItem>,
        y: Float,
        changeLog: MutableList<String>
    ): Float {
        if (experience.isEmpty()) return y
        
        y = drawSectionHeader(canvas, "Experience", y)
        
        for ((idx, exp) in experience.withIndex()) {
            val header = "${exp.title} at ${exp.company}"
            val dateRange = "${formatDate(exp.startDate)} - ${formatDate(exp.endDate)}"
            
            y = drawText(canvas, header, subheadingPaint, marginLeft, y, contentWidth)
            
            // Right-aligned date
            val dateWidth = bodyPaint.measureText(dateRange)
            canvas.drawText(dateRange, pageWidth - marginRight - dateWidth, y - subheadingPaint.fontMetrics.ascent, bodyPaint)
            y += 4
            
            for (bullet in exp.bullets) {
                val bulletText = "• $bullet"
                val layout = StaticLayout.Builder.obtain(bulletText, 0, bulletText.length, bodyPaint, contentWidth.toInt())
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1.3f)
                    .build()
                
                // Check if bullet wraps to 3rd line - log for trimming
                if (layout.lineCount > 2) {
                    changeLog.add("Trim: Bullet wraps to ${layout.lineCount} lines - '${bullet.take(50)}...'")
                }
                
                canvas.save()
                canvas.translate(marginLeft, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 2
            }
            y += 4
        }
        return y + 4
    }
    
    private fun drawProjectsSection(
        canvas: android.graphics.Canvas,
        projects: List<ProjectItem>,
        y: Float,
        changeLog: MutableList<String>
    ): Float {
        if (projects.isEmpty()) return y
        
        y = drawSectionHeader(canvas, "Projects", y)
        
        for (proj in projects) {
            val header = "${proj.title} | ${proj.techStack}"
            val link = proj.link
            
            y = drawText(canvas, header, subheadingPaint, marginLeft, y, contentWidth)
            
            if (link.isNotBlank()) {
                y = drawText(canvas, link, linkPaint, marginLeft, y, contentWidth)
            }
            
            for (bullet in proj.bullets) {
                val bulletText = "• $bullet"
                val layout = StaticLayout.Builder.obtain(bulletText, 0, bulletText.length, bodyPaint, contentWidth.toInt())
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1.3f)
                    .build()
                
                if (layout.lineCount > 2) {
                    changeLog.add("Trim: Project bullet wraps to ${layout.lineCount} lines - '${bullet.take(50)}...'")
                }
                
                canvas.save()
                canvas.translate(marginLeft, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 2
            }
            y += 4
        }
        return y + 4
    }
    
    private fun drawSkillsSection(
        canvas: android.graphics.Canvas,
        skills: SkillsData,
        y: Float,
        changeLog: MutableList<String>
    ): Float {
        y = drawSectionHeader(canvas, "Skills", y)
        
        val categories = listOf(
            "Languages" to skills.languages,
            "Frameworks & Libraries" to skills.frameworks,
            "Tools & Infrastructure" to skills.tools,
            "AI & Data" to skills.aiData
        )
        
        for ((category, items) in categories) {
            if (items.isNotEmpty()) {
                val text = "$category: ${items.joinToString(", ")}"
                y = drawText(canvas, text, bodyPaint, marginLeft, y, contentWidth)
                y += 2
            }
        }
        return y + 4
    }
    
    private fun drawCertificationsSection(
        canvas: android.graphics.Canvas,
        certifications: List<String>,
        y: Float,
        changeLog: MutableList<String>
    ): Float {
        if (certifications.isEmpty()) return y
        
        y = drawSectionHeader(canvas, "Certifications", y)
        
        for (cert in certifications) {
            y = drawText(canvas, "• $cert", bodyPaint, marginLeft, y, contentWidth)
            y += 2
        }
        return y + 4
    }
    
    private fun formatDate(dateStr: String): String {
        return try {
            val formats = listOf("yyyy-MM-dd", "MMM yyyy", "MM/yyyy", "yyyy")
            for (fmt in formats) {
                try {
                    val date = SimpleDateFormat(fmt, Locale.US).parse(dateStr)
                    return dateFormat.format(date)
                } catch (e: Exception) {
                    // try next format
                }
            }
            dateStr
        } catch (e: Exception) {
            dateStr
        }
    }
    
    private fun generateFileName(fullName: String, targetRole: String): String {
        val nameParts = fullName.trim().split(" ")
        val firstName = nameParts.firstOrNull()?.replace(Regex("[^A-Za-z0-9]"), "") ?: "FirstName"
        val lastName = nameParts.lastOrNull()?.replace(Regex("[^A-Za-z0-9]"), "") ?: "LastName"
        val role = targetRole.replace(Regex("[^A-Za-z0-9]"), "_")
        return "${firstName}_${lastName}_${role}_Resume.pdf"
    }
    
    private enum class RoleMode {
        INTERN_FRESHER, FULL_TIME, AI_ML_DATA
    }
    
    private fun detectRoleMode(tailored: TailoredResumeData, profile: ResumeProfileEntity): RoleMode {
        val jdLower = tailored.summary.lowercase()
        val hasInternKeywords = jdLower.contains("intern") || jdLower.contains("trainee") || jdLower.contains("graduate") || jdLower.contains("entry")
        val hasAiMlKeywords = jdLower.contains("machine learning") || jdLower.contains("ml engineer") || jdLower.contains("ai engineer") || jdLower.contains("data scientist") || jdLower.contains("llm") || jdLower.contains("rag") || jdLower.contains("prompt")
        
        val experienceYears = calculateExperienceYears(profile)
        
        return when {
            hasAiMlKeywords -> RoleMode.AI_ML_DATA
            hasInternKeywords || experienceYears < 1 -> RoleMode.INTERN_FRESHER
            else -> RoleMode.FULL_TIME
        }
    }
    
    private fun calculateExperienceYears(profile: ResumeProfileEntity): Double {
        // Simplified - in real implementation parse experienceJson
        return 0.0
    }
    
    // Data classes for parsed tailored resume JSON
    data class TailoredResumeData(
        val contact: ContactInfo,
        val summary: String,
        val education: List<EducationItem>,
        val experience: List<ExperienceItem>,
        val projects: List<ProjectItem>,
        val skills: SkillsData,
        val certifications: List<String>
    )
    
    data class ContactInfo(
        val name: String,
        val email: String,
        val phone: String,
        val location: String,
        val linkedin: String,
        val github: String,
        val portfolio: String
    )
    
    data class EducationItem(
        val degree: String,
        val field: String,
        val institution: String,
        val startDate: String,
        val endDate: String,
        val cgpa: String
    )
    
    data class ExperienceItem(
        val title: String,
        val company: String,
        val startDate: String,
        val endDate: String,
        val bullets: List<String>
    )
    
    data class ProjectItem(
        val title: String,
        val techStack: String,
        val link: String,
        val bullets: List<String>
    )
    
    data class SkillsData(
        val languages: List<String>,
        val frameworks: List<String>,
        val tools: List<String>,
        val aiData: List<String>
    )
}