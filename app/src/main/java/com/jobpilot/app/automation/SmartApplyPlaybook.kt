package com.jobpilot.app.automation

import java.util.Locale

/**
 * Per-platform playbook for Smart Apply.
 *
 * Each [Platform] describes how a job portal's apply flow behaves so the autonomous
 * DOM→AI loop can be guided with platform-specific hints instead of guessing blindly.
 *
 * Detection is by URL substring match (pure, JVM-testable). The [systemHint] is injected
 * into the AI system prompt so the agent knows what buttons/modals/dropdowns to expect.
 */
object SmartApplyPlaybook {

    data class Platform(
        /** Human-readable platform name shown in the step pill. */
        val name: String,
        /** URL substrings that identify this platform (case-insensitive). */
        val urlContains: List<String>,
        /** Guidance appended to the AI system prompt for this platform. */
        val systemHint: String,
        /** Notable UI elements (for documentation / future hardening). */
        val notes: List<String> = emptyList()
    )

    private val platforms = listOf(
        Platform(
            name = "Internshala",
            urlContains = listOf("internshala.com"),
            systemHint = "INTERNSHALA: Look for an 'Apply now' / 'Apply' button. After clicking, a cover-letter or assessment modal may open — fill truthfully from the candidate profile. PAUSE before clicking 'Submit' and return 'blocked' so the user can review and submit manually.",
            notes = listOf("Apply now button", "Cover-letter / assessment modal", "Pause before Submit")
        ),
        Platform(
            name = "Wellfound",
            urlContains = listOf("wellfound.com", "angel.co"),
            systemHint = "WELLFOUND: React application. Fill text inputs via native setter + input/change/blur events. Custom dropdowns are role='combobox' — click the trigger, wait ~400ms, then click the matching option. Resume upload uses the file input.",
            notes = listOf("React nativeInputValueSetter", "Custom combobox dropdowns", "Wait 400ms after opening dropdown", "File input resume upload")
        ),
        Platform(
            name = "LinkedIn Easy Apply",
            urlContains = listOf("linkedin.com/jobs", "linkedin.com/easy-apply"),
            systemHint = "LINKEDIN EASY APPLY: Multi-step modal ('Next' / 'Continue' / 'Review'). Fill each step before clicking Next. Do NOT click the final 'Submit application' — pause and let the user confirm.",
            notes = listOf("Next / Continue / Review buttons", "Multi-step modal", "Pause before final Submit")
        ),
        Platform(
            name = "Naukri",
            urlContains = listOf("naukri.com"),
            systemHint = "NAUKRI: Look for 'Apply' / 'Apply now'. Some listings open an external ATS (Greenhouse/Lever/Ashby) — follow that platform's hints instead if the URL changes.",
            notes = listOf("Apply / Apply now", "External ATS redirect")
        ),
        Platform(
            name = "Unstop",
            urlContains = listOf("unstop.com"),
            systemHint = "UNSTOP: Look for 'Apply' on the opportunity card. Fill the application form truthfully; pause before final submit.",
            notes = listOf("Apply button", "Application form", "Pause before final submit")
        ),
        Platform(
            name = "Greenhouse",
            urlContains = listOf("greenhouse.io", "boards.greenhouse.io"),
            systemHint = "GREENHOUSE: ATS application form. Fill name/email/resume fields; there is usually a 'Submit application' button at the end — pause before clicking it.",
            notes = listOf("ATS form", "Resume upload", "Pause before Submit application")
        ),
        Platform(
            name = "Lever",
            urlContains = listOf("lever.co", "jobs.lever.co"),
            systemHint = "LEVER: ATS application form. Fill fields and attach the tailored PDF via the file input; pause before clicking 'Submit application'.",
            notes = listOf("ATS form", "Resume upload", "Pause before Submit application")
        ),
        Platform(
            name = "Ashby",
            urlContains = listOf("ashbyhq.com", "jobs.ashbyhq.com"),
            systemHint = "ASHBY: ATS application form. Fill fields and attach the tailored PDF; pause before clicking 'Submit application'.",
            notes = listOf("ATS form", "Resume upload", "Pause before Submit application")
        ),
        Platform(
            name = "Workday",
            urlContains = listOf("myworkdayjobs.com", "workday.com", "wd5.myworkdayjobs.com"),
            systemHint = "WORKDAY: Enterprise ATS with multi-page forms. Fill page-by-page and click 'Continue' / 'Next'; pause before the final 'Submit' and let the user review.",
            notes = listOf("Multi-page forms", "Continue / Next buttons", "Pause before final Submit")
        ),
        Platform(
            name = "Google Forms",
            urlContains = listOf("docs.google.com/forms", "forms.gle"),
            systemHint = "GOOGLE FORMS: Text/paragraph/textarea inputs, multiple-choice and dropdown questions. Fill each question, then pause before the final 'Submit' button so the user can confirm.",
            notes = listOf("Text / paragraph / textarea", "Multiple-choice / dropdown", "Pause before Submit")
        ),
        Platform(
            name = "Instahyre",
            urlContains = listOf("instahyre.com"),
            systemHint = "INSTAHYRE: Click 'Apply' on the opportunity card/page. If a modal opens asking for experience, notice period, CTC, or resume upload, fill every field truthfully and pause before final Submit.",
            notes = listOf("Apply button", "Modal questions", "Resume upload")
        )
    )

    /** Detects the platform from a job/application URL. Returns null for unknown portals. */
    fun detect(url: String): Platform? {
        val u = url.lowercase(Locale.US)
        return platforms.firstOrNull { p ->
            p.urlContains.any { u.contains(it) }
        }
    }

    const val DEFAULT_GENERIC_HINT =
        "GENERIC CAREER PORTAL: Treat this as a multi-page application form on a company careers site. " +
            "Inspect formHtmlSummary and interactiveElements carefully, fill every unfilled visible field truthfully " +
            "from the candidate profile, attach_pdf for resume/CV upload fields, and handle custom dropdowns by clicking " +
            "the trigger and choosing the matching option. Advance through 'Apply', 'Apply now', 'Next', 'Continue', " +
            "and 'Review' buttons page by page. If inline validation errors appear, fix the missing or invalid field " +
            "before advancing again. Pause for user review once the final 'Submit' button is ready."

    /** Builds the platform-specific guidance appended to the AI system prompt. */
    fun systemPromptFor(url: String): String {
        val p = detect(url)
        return if (p != null) {
            "\n\nPLATFORM: ${p.name} (${p.urlContains.joinToString(", ")})\n" +
                "${p.systemHint}\n" +
                "NOTABLE UI: ${p.notes.joinToString(" · ")}"
        } else {
            "\n\nPLATFORM: Generic Career Site\n$DEFAULT_GENERIC_HINT"
        }
    }

    /** Maps platform-agnostic action aliases to the executor's supported types. */
    fun normalizeActionType(type: String): String {
        return when (type.lowercase()) {
            "type" -> "fill"
            "upload_resume", "attach_resume" -> "attach_pdf"
            else -> type.lowercase()
        }
    }

    val allPlatforms: List<Platform> get() = platforms
}
