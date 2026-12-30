package com.jobpilot.app.automation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.jobpilot.app.data.model.RoleMode
import com.jobpilot.app.data.model.TailoredExperience
import com.jobpilot.app.data.model.TailoredProject
import com.jobpilot.app.data.model.TailoredResumeOutput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Output metadata from [AtsPdfBuilder.buildResumePdf].
 */
data class GeneratedPdfResult(
    val file: File,
    val filename: String,
    val pageCount: Int,
    val appliedBodyPt: Float,
    val appliedMarginPt: Float,
    val trimLog: List<String>
)

/**
 * On-device ATS-proof 1-page single-column pure black-on-white [PdfDocument] builder.
 *
 * Guardrails enforced in code:
 * - US Letter (612 x 792 pt)
 * - Pure #000000 text on #FFFFFF background
 * - Single-column linear flow (zero tables, photos, sidebars, icons, or header/footer contact info)
 * - Hard floor: body >= 10 pt, margins >= 36 pt (0.5 in)
 * - Exact 1-page trimming order, logging every cut in [GeneratedPdfResult.trimLog]
 * - Note: URLs are rendered as clean plain ATS-readable text (PdfDocument does not emit PDF link annotations natively).
 */
class AtsPdfBuilder(private val context: Context) {

    suspend fun buildResumePdf(
        resume: TailoredResumeOutput,
        targetRole: String,
        jobId: Long = 0L
    ): GeneratedPdfResult = withContext(Dispatchers.IO) {
        val trimLog = mutableListOf<String>()
        var working = deepCopy(resume)
        var marginPt = DEFAULT_MARGIN_PT
        var sectionGapPt = DEFAULT_SECTION_GAP_PT
        var itemGapPt = DEFAULT_ITEM_GAP_PT
        var lineSpacingFactor = DEFAULT_LINE_SPACING

        // Measure first with compact single-page spacing (10 pt body / 36 pt margin floor)
        // so up to 4 projects and 3 bullets/item fit naturally BEFORE dropping anything.
        var fitResult = layoutAndMeasure(working, marginPt, sectionGapPt, itemGapPt, lineSpacingFactor)

        // Trim Step 0: If slightly overflowing default spacing, tighten vertical spacing first (never below 10pt / 36pt floor)
        if (fitResult.totalHeight > fitResult.maxContentHeight) {
            sectionGapPt = TIGHT_SECTION_GAP_PT
            itemGapPt = TIGHT_ITEM_GAP_PT
            lineSpacingFactor = TIGHT_LINE_SPACING
            marginPt = MIN_MARGIN_PT
            fitResult = layoutAndMeasure(working, marginPt, sectionGapPt, itemGapPt, lineSpacingFactor)
            if (fitResult.totalHeight <= fitResult.maxContentHeight) {
                trimLog += "Used compact section spacing (0.5 in margins, 10 pt body) to keep all projects & bullets."
            }
        }

        // Trim Step 1: Drop optional Summary before touching technical projects/experience
        if (fitResult.totalHeight > fitResult.maxContentHeight && working.summary.isNotBlank()) {
            working = working.copy(summary = "")
            trimLog += "Dropped optional Summary section to preserve technical projects & experience."
            fitResult = layoutAndMeasure(working, marginPt, sectionGapPt, itemGapPt, lineSpacingFactor)
        }

        // Trim Step 2: Only if still overflowing, cap bullets beyond 3 per project/experience first
        if (fitResult.totalHeight > fitResult.maxContentHeight) {
            var trimmedBullets = 0
            working = working.copy(
                projects = working.projects.map { proj ->
                    if (proj.bullets.size > 3) {
                        trimmedBullets += proj.bullets.size - 3
                        proj.copy(bullets = proj.bullets.take(3))
                    } else proj
                },
                experiences = working.experiences.map { exp ->
                    if (exp.bullets.size > 3) {
                        trimmedBullets += exp.bullets.size - 3
                        exp.copy(bullets = exp.bullets.take(3))
                    } else exp
                }
            )
            if (trimmedBullets > 0) {
                trimLog += "Trimmed $trimmedBullets trailing bullet(s) beyond 3 per role/project."
            }
            fitResult = layoutAndMeasure(working, marginPt, sectionGapPt, itemGapPt, lineSpacingFactor)
        }

        // Trim Step 3: Drop extra projects beyond top 4, then top 3, then top 2 only if still overflowing
        if (fitResult.totalHeight > fitResult.maxContentHeight && working.projects.size > 4) {
            val dropped = working.projects.size - 4
            working = working.copy(projects = working.projects.take(4))
            trimLog += "Dropped $dropped extra project(s) beyond top 4."
            fitResult = layoutAndMeasure(working, marginPt, sectionGapPt, itemGapPt, lineSpacingFactor)
        }
        if (fitResult.totalHeight > fitResult.maxContentHeight && working.projects.size > 3) {
            val dropped = working.projects.size - 3
            working = working.copy(projects = working.projects.take(3))
            trimLog += "Dropped $dropped extra project(s) beyond top 3."
            fitResult = layoutAndMeasure(working, marginPt, sectionGapPt, itemGapPt, lineSpacingFactor)
        }

        // Trim Step 4: Drop trailing bullets beyond 2 only if still overflowing
        if (fitResult.totalHeight > fitResult.maxContentHeight) {
            var trimmedBullets = 0
            working = working.copy(
                projects = working.projects.map { proj ->
                    if (proj.bullets.size > 2) {
                        trimmedBullets += proj.bullets.size - 2
                        proj.copy(bullets = proj.bullets.take(2))
                    } else proj
                },
                experiences = working.experiences.map { exp ->
                    if (exp.bullets.size > 2) {
                        trimmedBullets += exp.bullets.size - 2
                        exp.copy(bullets = exp.bullets.take(2))
                    } else exp
                }
            )
            if (trimmedBullets > 0) {
                trimLog += "Trimmed $trimmedBullets trailing bullet(s) beyond 2 per role/project to fit 1 page."
            }
            fitResult = layoutAndMeasure(working, marginPt, sectionGapPt, itemGapPt, lineSpacingFactor)
        }

        // Trim Step 5: Drop extra projects beyond top 2, then optional Certifications
        if (fitResult.totalHeight > fitResult.maxContentHeight && working.projects.size > 2) {
            val dropped = working.projects.size - 2
            working = working.copy(projects = working.projects.take(2))
            trimLog += "Dropped $dropped lower-priority project(s) to keep top 2."
            fitResult = layoutAndMeasure(working, marginPt, sectionGapPt, itemGapPt, lineSpacingFactor)
        }
        if (fitResult.totalHeight > fitResult.maxContentHeight && working.certifications.isNotEmpty()) {
            val count = working.certifications.size
            working = working.copy(certifications = emptyList())
            trimLog += "Dropped $count optional certification item(s) to preserve 1-page fit."
            fitResult = layoutAndMeasure(working, marginPt, sectionGapPt, itemGapPt, lineSpacingFactor)
        }

        // Trim Step 6: If still overflowing, trim oldest experience bullets before considering page 2
        if (fitResult.totalHeight > fitResult.maxContentHeight && working.experiences.size > 1) {
            var trimmedOld = 0
            working = working.copy(
                experiences = working.experiences.mapIndexed { idx, exp ->
                    if (idx == working.experiences.lastIndex && exp.bullets.size > 1) {
                        trimmedOld += exp.bullets.size - 1
                        exp.copy(bullets = exp.bullets.take(1))
                    } else exp
                }
            )
            if (trimmedOld > 0) {
                trimLog += "Trimmed $trimmedOld bullet(s) from oldest experience entry to fit 1 page."
                fitResult = layoutAndMeasure(working, marginPt, sectionGapPt, itemGapPt, lineSpacingFactor)
            }
        }

        val resumesRoot = File(context.filesDir, "resumes").apply { mkdirs() }
        val resumesDir = if (jobId > 0L) {
            File(resumesRoot, "job_$jobId").apply { mkdirs() }
        } else {
            resumesRoot
        }
        val filename = buildSafeFilename(working.fullName, targetRole)
        val outFile = File(resumesDir, filename)

        val stillOverflows = fitResult.totalHeight > fitResult.maxContentHeight
        val pageCount = if (stillOverflows) 2 else 1
        if (stillOverflows) {
            trimLog += "Content exceeded 1 page after trimming; spilled cleanly onto page 2."
        }

        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            drawDocument(
                canvas = canvas,
                resume = working,
                marginPt = marginPt,
                sectionGapPt = sectionGapPt,
                itemGapPt = itemGapPt,
                lineSpacingFactor = lineSpacingFactor
            )
            document.finishPage(page)

            if (stillOverflows) {
                val pageInfo2 = PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, 2).create()
                val page2 = document.startPage(pageInfo2)
                page2.canvas.drawColor(Color.WHITE)
                page2.canvas.save()
                page2.canvas.translate(0f, -(PAGE_HEIGHT_PT - marginPt * 2f))
                drawDocument(
                    canvas = page2.canvas,
                    resume = working,
                    marginPt = marginPt,
                    sectionGapPt = sectionGapPt,
                    itemGapPt = itemGapPt,
                    lineSpacingFactor = lineSpacingFactor
                )
                page2.canvas.restore()
                document.finishPage(page2)
            }

            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }

        GeneratedPdfResult(
            file = outFile,
            filename = filename,
            pageCount = pageCount,
            appliedBodyPt = BODY_PT,
            appliedMarginPt = marginPt,
            trimLog = trimLog
        )
    }

    private fun buildSafeFilename(fullName: String, targetRole: String): String {
        val cleanedName = fullName.trim().let {
            if (it.equals("Your Name", ignoreCase = true) || it.equals("Candidate Name", ignoreCase = true)) "" else it
        }
        val nameParts = cleanedName
            .replace(Regex("[^a-zA-Z0-9 ]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        val nameSlug = when {
            nameParts.isEmpty() -> "Candidate"
            nameParts.size == 1 -> nameParts.first()
            else -> "${nameParts.first()}_${nameParts.last()}"
        }
        val roleSlug = targetRole.trim()
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "TargetRole" }
        return "${nameSlug}_${roleSlug}_Resume.pdf"
    }

    private fun deepCopy(resume: TailoredResumeOutput): TailoredResumeOutput = resume.copy(
        education = resume.education.map { it.copy(highlights = it.highlights.toList()) },
        experiences = resume.experiences.map { it.copy(bullets = it.bullets.toList()) },
        projects = resume.projects.map { it.copy(bullets = it.bullets.toList()) },
        skillLines = resume.skillLines.toList(),
        certifications = resume.certifications.toList(),
        antiSlopNotes = resume.antiSlopNotes.toList()
    )

    private data class MeasureResult(val totalHeight: Float, val maxContentHeight: Float)

    private fun layoutAndMeasure(
        resume: TailoredResumeOutput,
        marginPt: Float,
        sectionGapPt: Float,
        itemGapPt: Float,
        lineSpacingFactor: Float
    ): MeasureResult {
        val height = drawDocument(
            canvas = null,
            resume = resume,
            marginPt = marginPt,
            sectionGapPt = sectionGapPt,
            itemGapPt = itemGapPt,
            lineSpacingFactor = lineSpacingFactor
        )
        return MeasureResult(
            totalHeight = height - marginPt,
            maxContentHeight = PAGE_HEIGHT_PT - (marginPt * 2f)
        )
    }

    /**
     * Renders (or dry-runs when [canvas] is null) the resume in exact RoleMode section order.
     * Returns final Y cursor in points.
     */
    private fun drawDocument(
        canvas: Canvas?,
        resume: TailoredResumeOutput,
        marginPt: Float,
        sectionGapPt: Float,
        itemGapPt: Float,
        lineSpacingFactor: Float
    ): Float {
        val contentWidth = PAGE_WIDTH_PT - (marginPt * 2f)
        val paints = createPaints()
        var y = marginPt

        // Contact Header (inside document body — NEVER PDF header/footer)
        val displayName = resume.fullName.ifBlank { "Candidate Name" }
        y += NAME_PT
        canvas?.drawText(displayName, marginPt, y, paints.name)
        y += 4f

        val contactParts = buildList {
            if (resume.location.isNotBlank()) add(resume.location)
            if (resume.email.isNotBlank()) add(resume.email)
            if (resume.phone.isNotBlank()) add(resume.phone)
            if (resume.linkedIn.isNotBlank()) add(resume.linkedIn)
            if (resume.github.isNotBlank()) add(resume.github)
            if (resume.portfolio.isNotBlank()) add(resume.portfolio)
        }
        val contactText = if (contactParts.isNotEmpty()) {
            contactParts.joinToString(" | ")
        } else {
            resume.contactLine
        }
        if (contactText.isNotBlank()) {
            y = drawWrappedText(
                canvas = canvas,
                text = contactText,
                x = marginPt,
                startY = y,
                maxWidth = contentWidth,
                paint = paints.contact,
                lineHeight = BODY_PT * lineSpacingFactor
            )
        }

        // Section Order per RoleMode
        val order = when (resume.roleMode) {
            RoleMode.INTERN_FRESHER -> listOf(
                Section.EDUCATION, Section.PROJECTS, Section.EXPERIENCE, Section.SKILLS, Section.CERTIFICATIONS
            )
            RoleMode.FULL_TIME -> listOf(
                Section.SUMMARY, Section.EXPERIENCE, Section.PROJECTS, Section.SKILLS, Section.EDUCATION, Section.CERTIFICATIONS
            )
            RoleMode.AI_ML -> listOf(
                Section.SUMMARY, Section.SKILLS, Section.EXPERIENCE, Section.PROJECTS, Section.EDUCATION, Section.CERTIFICATIONS
            )
        }

        for (section in order) {
            when (section) {
                Section.SUMMARY -> if (resume.summary.isNotBlank()) {
                    y = drawSectionHeader(canvas, "SUMMARY", marginPt, y, contentWidth, sectionGapPt, paints)
                    y = drawWrappedText(canvas, resume.summary, marginPt, y, contentWidth, paints.body, BODY_PT * lineSpacingFactor)
                }
                Section.EDUCATION -> if (resume.education.isNotEmpty()) {
                    y = drawSectionHeader(canvas, "EDUCATION", marginPt, y, contentWidth, sectionGapPt, paints)
                    resume.education.forEachIndexed { idx, edu ->
                        if (idx > 0) y += itemGapPt
                        y = drawLeftRightLine(
                            canvas = canvas,
                            leftText = edu.institution.ifBlank { edu.degree },
                            rightText = edu.dateRange,
                            x = marginPt,
                            y = y,
                            contentWidth = contentWidth,
                            leftPaint = paints.subHeading,
                            rightPaint = paints.body,
                            lineHeight = BODY_PT * lineSpacingFactor
                        )
                        val degreeLine = listOf(edu.degree, edu.gpa, edu.location)
                            .filter { it.isNotBlank() }
                            .joinToString(" | ")
                        if (degreeLine.isNotBlank()) {
                            y = drawWrappedText(canvas, degreeLine, marginPt, y, contentWidth, paints.body, BODY_PT * lineSpacingFactor)
                        }
                        edu.highlights.forEach { highlight ->
                            if (highlight.isNotBlank()) {
                                y = drawBulletLine(canvas, highlight, marginPt, y, contentWidth, paints.body, BODY_PT * lineSpacingFactor)
                            }
                        }
                    }
                }
                Section.EXPERIENCE -> if (resume.experiences.isNotEmpty()) {
                    y = drawSectionHeader(canvas, "EXPERIENCE", marginPt, y, contentWidth, sectionGapPt, paints)
                    resume.experiences.forEachIndexed { idx, exp ->
                        if (idx > 0) y += itemGapPt
                        y = drawExperienceItem(canvas, exp, marginPt, y, contentWidth, paints, lineSpacingFactor)
                    }
                }
                Section.PROJECTS -> if (resume.projects.isNotEmpty()) {
                    y = drawSectionHeader(canvas, "PROJECTS", marginPt, y, contentWidth, sectionGapPt, paints)
                    resume.projects.forEachIndexed { idx, proj ->
                        if (idx > 0) y += itemGapPt
                        y = drawProjectItem(canvas, proj, marginPt, y, contentWidth, paints, lineSpacingFactor)
                    }
                }
                Section.SKILLS -> if (resume.skillLines.isNotEmpty()) {
                    y = drawSectionHeader(canvas, "SKILLS", marginPt, y, contentWidth, sectionGapPt, paints)
                    resume.skillLines.forEach { line ->
                        if (line.skills.isNotBlank()) {
                            val combined = if (line.category.isNotBlank()) {
                                "${line.category}: ${line.skills}"
                            } else {
                                line.skills
                            }
                            y = drawWrappedText(canvas, combined, marginPt, y, contentWidth, paints.body, BODY_PT * lineSpacingFactor)
                        }
                    }
                }
                Section.CERTIFICATIONS -> if (resume.certifications.isNotEmpty()) {
                    y = drawSectionHeader(canvas, "CERTIFICATIONS & ACHIEVEMENTS", marginPt, y, contentWidth, sectionGapPt, paints)
                    resume.certifications.forEach { cert ->
                        val certLine = listOf(cert.name, cert.issuer, cert.date)
                            .filter { it.isNotBlank() }
                            .joinToString(" | ")
                        if (certLine.isNotBlank()) {
                            y = drawBulletLine(canvas, certLine, marginPt, y, contentWidth, paints.body, BODY_PT * lineSpacingFactor)
                        }
                    }
                }
            }
        }

        return y
    }

    private fun drawSectionHeader(
        canvas: Canvas?,
        title: String,
        x: Float,
        currentY: Float,
        contentWidth: Float,
        sectionGapPt: Float,
        paints: PdfPaints
    ): Float {
        var y = currentY + sectionGapPt + HEADING_PT
        canvas?.drawText(title, x, y, paints.heading)
        y += 3f
        canvas?.drawLine(x, y, x + contentWidth, y, paints.rule)
        y += 4f
        return y
    }

    private fun drawExperienceItem(
        canvas: Canvas?,
        exp: TailoredExperience,
        x: Float,
        startY: Float,
        contentWidth: Float,
        paints: PdfPaints,
        lineSpacingFactor: Float
    ): Float {
        val leftHeader = listOf(exp.role, exp.company, exp.location)
            .filter { it.isNotBlank() }
            .joinToString(" | ")
        var y = drawLeftRightLine(
            canvas = canvas,
            leftText = leftHeader,
            rightText = exp.dateRange,
            x = x,
            y = startY,
            contentWidth = contentWidth,
            leftPaint = paints.subHeading,
            rightPaint = paints.body,
            lineHeight = BODY_PT * lineSpacingFactor
        )
        exp.bullets.forEach { bullet ->
            if (bullet.isNotBlank()) {
                y = drawBulletLine(canvas, bullet.trim(), x, y, contentWidth, paints.body, BODY_PT * lineSpacingFactor)
            }
        }
        return y
    }

    private fun drawProjectItem(
        canvas: Canvas?,
        proj: TailoredProject,
        x: Float,
        startY: Float,
        contentWidth: Float,
        paints: PdfPaints,
        lineSpacingFactor: Float
    ): Float {
        val header = listOf(proj.title, proj.techStack, proj.link)
            .filter { it.isNotBlank() }
            .joinToString(" | ")
        var y = drawWrappedText(
            canvas = canvas,
            text = header,
            x = x,
            startY = startY,
            maxWidth = contentWidth,
            paint = paints.subHeading,
            lineHeight = BODY_PT * lineSpacingFactor
        )
        proj.bullets.forEach { bullet ->
            if (bullet.isNotBlank()) {
                y = drawBulletLine(canvas, bullet.trim(), x, y, contentWidth, paints.body, BODY_PT * lineSpacingFactor)
            }
        }
        return y
    }

    private fun drawLeftRightLine(
        canvas: Canvas?,
        leftText: String,
        rightText: String,
        x: Float,
        y: Float,
        contentWidth: Float,
        leftPaint: Paint,
        rightPaint: Paint,
        lineHeight: Float
    ): Float {
        val baseline = y + BODY_PT
        val gapPt = 10f
        val maxRightWidth = contentWidth * 0.38f
        val safeRight = if (rightText.isNotBlank()) {
            val rLines = wrapText(rightText, maxRightWidth, rightPaint)
            rLines.firstOrNull().orEmpty()
        } else ""
        val rightWidth = if (safeRight.isNotBlank()) rightPaint.measureText(safeRight) else 0f
        val availableLeftWidth = (contentWidth - rightWidth - gapPt).coerceAtLeast(80f)

        val leftLines = wrapText(leftText, availableLeftWidth, leftPaint)
        leftLines.forEachIndexed { idx, line ->
            val lineY = baseline + (idx * lineHeight)
            canvas?.drawText(line, x, lineY, leftPaint)
            if (idx == 0 && safeRight.isNotBlank()) {
                canvas?.drawText(safeRight, x + contentWidth - rightWidth, lineY, rightPaint)
            }
        }
        return y + (leftLines.size * lineHeight)
    }

    private fun drawBulletLine(
        canvas: Canvas?,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float
    ): Float {
        val bulletIndent = 10f
        val cleaned = text.trimStart('-', '*', '•', ' ')
        val lines = wrapText(cleaned, maxWidth - bulletIndent, paint)
        var y = startY
        lines.forEachIndexed { idx, line ->
            y += lineHeight
            if (idx == 0) {
                canvas?.drawText("-", x + 1f, y - (lineHeight - BODY_PT), paint)
            }
            canvas?.drawText(line, x + bulletIndent, y - (lineHeight - BODY_PT), paint)
        }
        return y
    }

    private fun drawWrappedText(
        canvas: Canvas?,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float
    ): Float {
        val lines = wrapText(text, maxWidth, paint)
        var y = startY
        lines.forEach { line ->
            y += lineHeight
            canvas?.drawText(line, x, y - (lineHeight - BODY_PT), paint)
        }
        return y
    }

    private fun wrapText(text: String, maxWidth: Float, paint: Paint): List<String> {
        if (text.isBlank()) return emptyList()
        val safeMax = maxWidth.coerceAtLeast(24f)
        val result = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return@forEach
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= safeMax) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) {
                        result += current.toString()
                        current = StringBuilder()
                    }
                    // Break unbroken tokens (long URLs/emails) by character using paint.breakText
                    if (paint.measureText(word) > safeMax) {
                        var start = 0
                        while (start < word.length) {
                            val count = paint.breakText(word, start, word.length, true, safeMax, null)
                                .coerceAtLeast(1)
                            val chunk = word.substring(start, start + count)
                            if (start + count < word.length) {
                                result += chunk
                            } else {
                                current = StringBuilder(chunk)
                            }
                            start += count
                        }
                    } else {
                        current = StringBuilder(word)
                    }
                }
            }
            if (current.isNotEmpty()) result += current.toString()
        }
        return result
    }

    private fun createPaints(): PdfPaints {
        fun basePaint(size: Float, typeface: Typeface): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = size
            this.typeface = typeface
            fontFeatureSettings = "liga 0, clig 0"
        }

        return PdfPaints(
            name = basePaint(NAME_PT, Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)),
            contact = basePaint(BODY_PT, Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)),
            heading = basePaint(HEADING_PT, Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)),
            subHeading = basePaint(BODY_PT, Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)),
            body = basePaint(BODY_PT, Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)),
            rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                strokeWidth = 0.7f
            }
        )
    }

    private data class PdfPaints(
        val name: Paint,
        val contact: Paint,
        val heading: Paint,
        val subHeading: Paint,
        val body: Paint,
        val rule: Paint
    )

    private enum class Section {
        SUMMARY, EDUCATION, EXPERIENCE, PROJECTS, SKILLS, CERTIFICATIONS
    }

    companion object {
        const val PAGE_WIDTH_PT = 612
        const val PAGE_HEIGHT_PT = 792
        const val MIN_MARGIN_PT = 36f // 0.5 inch hard floor
        const val DEFAULT_MARGIN_PT = 40f // 0.55 in crisp default margin
        const val BODY_PT = 10f // 10 pt hard floor
        const val HEADING_PT = 11.5f
        const val NAME_PT = 16.5f
        private const val DEFAULT_SECTION_GAP_PT = 7f
        private const val TIGHT_SECTION_GAP_PT = 4.5f
        private const val DEFAULT_ITEM_GAP_PT = 3.5f
        private const val TIGHT_ITEM_GAP_PT = 2.0f
        private const val DEFAULT_LINE_SPACING = 1.16f
        private const val TIGHT_LINE_SPACING = 1.10f
    }
}
