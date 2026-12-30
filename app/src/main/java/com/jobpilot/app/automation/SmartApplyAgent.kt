package com.jobpilot.app.automation

import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.ResumeProfileData
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.util.Locale

@Serializable
data class AgentAction(
    val type: String,
    val idx: Int = -1,
    val value: String = "",
    val reason: String = ""
)

data class AgentStepEvent(
    val step: Int,
    val maxSteps: Int,
    val actionType: String,
    val detail: String,
    val finished: Boolean = false,
    val error: Boolean = false
)

data class AgentResult(
    val completed: Boolean,
    val summary: String,
    val stepsExecuted: Int,
    val actionsExecuted: Int
)

/**
 * Autonomous multi-step AI browser agent that inspects the live DOM snapshot via
 * [SmartApplyController.capturePageSnapshot], plans concrete actions using [AiRouter],
 * and executes clicks/fills/dropdowns/PDF attaches/final submit until complete or stopped.
 */
class SmartApplyAgent(
    private val aiRouter: AiRouter,
    private val json: Json
) {
    suspend fun run(
        controller: SmartApplyController,
        job: JobEntity,
        profile: ApplicantProfile,
        resume: ResumeProfileData?,
        maxSteps: Int = 25,
        onStep: (AgentStepEvent) -> Unit,
        shouldStop: () -> Boolean,
        platform: SmartApplyPlaybook.Platform? = null
    ): AgentResult {
        val safeMax = maxSteps.coerceIn(1, 30)
        val history = mutableListOf<String>()
        val clickSignatures = mutableListOf<String>()
        var totalActions = 0
        var lastUrl = ""
        var lastPageHash = ""
        var unchangedHashCount = 0
        // Platform-specific AI guidance injected into every step prompt.
        val platformHint = SmartApplyPlaybook.systemPromptFor(job.url)

        val realName = EmailDraftBuilder.resolveRealName(
            resume = resume,
            fallbackName = "",
            fallbackEmail = profile.email.ifBlank { resume?.email.orEmpty() },
            applicantProfile = profile
        )

        for (step in 1..safeMax) {
            if (shouldStop()) {
                val msg = "Stopped by user at step $step/$safeMax."
                onStep(AgentStepEvent(step, safeMax, "stopped", msg, finished = true))
                return AgentResult(false, msg, step - 1, totalActions)
            }

            val snapshotJson = controller.capturePageSnapshot()
            val domCount = extractDomElementCount(snapshotJson)
            val currentUrl = extractSnapshotField(snapshotJson, "url")
            val currentHash = extractSnapshotField(snapshotJson, "pageHash")
            val hasNextOrApply = extractSnapshotField(snapshotJson, "hasVisibleNextOrApply")
                .equals("true", ignoreCase = true)
            val validationErrors = extractValidationErrors(snapshotJson)
            val hasFinalSubmit = hasVisibleFinalSubmit(snapshotJson)
            val isConfirmed = isConfirmationPage(snapshotJson)
            if (isConfirmed) {
                val msg = "Application confirmation detected on page!"
                onStep(AgentStepEvent(step, safeMax, "done", msg, finished = true))
                return AgentResult(true, msg, step, totalActions)
            }
            if (hasLoginOrCaptchaWall(snapshotJson)) {
                val msg = "Login / CAPTCHA / OTP detected — complete it and tap Resume"
                onStep(AgentStepEvent(step, safeMax, "blocked", msg, finished = true, error = true))
                return AgentResult(false, msg, step, totalActions)
            }
            if (currentHash.isNotBlank() && currentHash == lastPageHash) {
                unchangedHashCount++
            } else {
                unchangedHashCount = 0
                lastPageHash = currentHash
            }
            if (unchangedHashCount >= 3) {
                val msg = "Paused: page did not change for $unchangedHashCount consecutive steps. Please complete remaining field(s) or tap Resume."
                onStep(AgentStepEvent(step, safeMax, "blocked", msg, finished = true, error = true))
                return AgentResult(false, msg, step, totalActions)
            }
            if (hasFinalSubmit && validationErrors.isEmpty() && !hasUnfilledRequiredFields(snapshotJson)) {
                val msg = "Final Submit button is visible and ready — review and tap Submit."
                onStep(AgentStepEvent(step, safeMax, "done", msg, finished = true))
                return AgentResult(true, msg, step, totalActions)
            }
            if (currentUrl.isNotBlank() && currentUrl != lastUrl) {
                if (lastUrl.isNotBlank()) clickSignatures.clear()
                lastUrl = currentUrl
            }

            onStep(
                AgentStepEvent(
                    step = step,
                    maxSteps = safeMax,
                    actionType = "scan",
                    detail = "Step $step/$safeMax · $domCount controls · Planning..."
                )
            )

            val prompt = buildStepPrompt(
                step = step,
                maxSteps = safeMax,
                snapshotJson = snapshotJson,
                job = job,
                profile = profile,
                resume = resume,
                realName = realName,
                history = history.takeLast(8),
                platformHint = platformHint,
                validationErrors = validationErrors
            )

            var rawResponse = aiRouter.generateJsonCompletion(
                systemPrompt = AGENT_SYSTEM_PROMPT,
                userPrompt = prompt,
                temperature = 0.1
            ).getOrElse { err ->
                val msg = "AI step $step failed: ${err.message ?: "unknown error"}"
                onStep(AgentStepEvent(step, safeMax, "error", msg, finished = true, error = true))
                return AgentResult(false, msg, step, totalActions)
            }

            var actions = parseActionsJson(rawResponse)
            if (actions.isEmpty()) {
                // Retry once after brief SPA hydration delay before falling back.
                delay(700L)
                val retrySnapshot = controller.capturePageSnapshot()
                val retryValidationErrors = extractValidationErrors(retrySnapshot)
                val retryPrompt = buildStepPrompt(
                    step = step,
                    maxSteps = safeMax,
                    snapshotJson = retrySnapshot,
                    job = job,
                    profile = profile,
                    resume = resume,
                    realName = realName,
                    history = history.takeLast(8),
                    platformHint = platformHint,
                    validationErrors = retryValidationErrors
                )
                rawResponse = aiRouter.generateJsonCompletion(
                    systemPrompt = AGENT_SYSTEM_PROMPT,
                    userPrompt = retryPrompt,
                    temperature = 0.05
                ).getOrDefault("")
                actions = parseActionsJson(rawResponse)
            }

            if (actions.isEmpty()) {
                // Deterministic fallback: fill known profile/resume fields directly & try Next/Apply.
                val fallbackMap = SmartApplyAutofillHelper.buildRichFieldMap(profile, resume, job)
                var fallbackFilled = 0
                if (fallbackMap.isNotEmpty()) {
                    fallbackFilled = controller.autofillSuspend(fallbackMap)
                    totalActions += fallbackFilled
                }
                controller.ensureModalVisibleAndScrollSubmit()
                if (hasNextOrApply && !isConfirmed && step < safeMax) {
                    val moved = controller.clickNextStepSuspend()
                    if (moved) {
                        totalActions++
                        onStep(
                            AgentStepEvent(
                                step,
                                safeMax,
                                "click",
                                "Step $step/$safeMax · $domCount controls · Fallback filled $fallbackFilled & clicked Next, waiting for next page..."
                            )
                        )
                        controller.waitForPageChange(currentHash, currentUrl, timeoutMs = 7500L, previousValidationErrors = validationErrors)
                        continue
                    }
                }
                val msg = if (fallbackFilled > 0) {
                    "Step $step/$safeMax · $domCount controls · Fallback filled $fallbackFilled field(s). Review & tap Submit."
                } else {
                    "Step $step/$safeMax · $domCount controls · No further actions returned."
                }
                onStep(AgentStepEvent(step, safeMax, "done", msg, finished = true))
                return AgentResult(fallbackFilled > 0, msg, step, totalActions)
            }

            for (action in actions) {
                if (shouldStop()) {
                    val msg = "Stopped by user."
                    onStep(AgentStepEvent(step, safeMax, "stopped", msg, finished = true))
                    return AgentResult(false, msg, step, totalActions)
                }

                val actionType = SmartApplyPlaybook.normalizeActionType(action.type)
                when (actionType) {
                    "done" -> {
                        // Do not stop prematurely if a Next/Apply button is visible and no confirmation text exists.
                        if (!isConfirmed && hasNextOrApply && step < safeMax) {
                            val moved = controller.clickNextStepSuspend()
                            if (moved) {
                                totalActions++
                                onStep(
                                    AgentStepEvent(
                                        step,
                                        safeMax,
                                        "click",
                                        "Step $step/$safeMax · $domCount controls · Advancing to next page..."
                                    )
                                )
                                controller.waitForPageChange(currentHash, currentUrl, timeoutMs = 7500L, previousValidationErrors = validationErrors)
                                continue
                            }
                        }
                        val msg = action.reason.ifBlank { "Application flow completed." }
                        onStep(AgentStepEvent(step, safeMax, "done", msg, finished = true))
                        return AgentResult(true, msg, step, totalActions)
                    }

                    "blocked" -> {
                        val msg = action.reason.ifBlank { "Paused: Login or CAPTCHA needed." }
                        onStep(AgentStepEvent(step, safeMax, "blocked", msg, finished = true, error = true))
                        return AgentResult(false, msg, step, totalActions)
                    }

                    "click" -> {
                        val sig = "$currentUrl#idx:${action.idx}"
                        if (isRepeatedClickLoop(clickSignatures, sig)) {
                            val msg = "Paused: repeated click loop detected on element #${action.idx}."
                            onStep(AgentStepEvent(step, safeMax, "blocked", msg, finished = true, error = true))
                            return AgentResult(false, msg, step, totalActions)
                        }
                        clickSignatures += sig
                        val ok = controller.executeAgentAction(action.copy(type = actionType))
                        totalActions++
                        val detail = action.reason.ifBlank { "Clicked element #${action.idx}" }
                        history += "step $step: click(${action.idx}) -> ${if (ok) "ok" else "miss"} ($detail)"
                        onStep(AgentStepEvent(step, safeMax, "click", "Step $step/$safeMax · $domCount controls · $detail (waiting for page...)"))
                        controller.waitForPageChange(currentHash, currentUrl, timeoutMs = 7500L, previousValidationErrors = validationErrors)
                        controller.ensureModalVisibleAndScrollSubmit()
                    }

                    "fill", "select_option", "attach_pdf" -> {
                        val ok = controller.executeAgentAction(action.copy(type = actionType))
                        totalActions++
                        val detail = action.reason.ifBlank {
                            when (actionType) {
                                "fill" -> "Filled #${action.idx}"
                                "select_option" -> "Selected '${action.value}' on #${action.idx}"
                                else -> "Attached tailored PDF"
                            }
                        }
                        history += "step $step: $actionType(${action.idx}, '${action.value.take(30)}') -> ${if (ok) "ok" else "miss"}"
                        controller.ensureModalVisibleAndScrollSubmit()
                        onStep(AgentStepEvent(step, safeMax, actionType, "Step $step/$safeMax · $domCount controls · $detail"))
                        delay(if (actionType.equals("select_option", ignoreCase = true)) 450L else 200L)
                    }
                }
            }
        }

        val finalMsg = "Reached max $safeMax steps. Please review the page."
        onStep(AgentStepEvent(safeMax, safeMax, "done", finalMsg, finished = true))
        return AgentResult(false, finalMsg, safeMax, totalActions)
    }

    private fun buildStepPrompt(
        step: Int,
        maxSteps: Int,
        snapshotJson: String,
        job: JobEntity,
        profile: ApplicantProfile,
        resume: ResumeProfileData?,
        realName: String,
        history: List<String>,
        platformHint: String = "",
        validationErrors: List<String> = emptyList()
    ): String = buildString {
        if (validationErrors.isNotEmpty()) {
            appendLine("=== FIX THESE VALIDATION ERRORS FIRST ===")
            validationErrors.forEach { appendLine("- $it") }
            appendLine("Fill or correct the missing/invalid required field(s) before clicking Next/Continue again.")
            appendLine()
        }
        appendLine("Step $step of $maxSteps. Decide the next ordered actions for applying to:")
        appendLine("Job: ${job.title} @ ${job.company} (${job.location})")
        appendLine("Portal: ${job.source}")
        appendLine(platformHint.takeIf { it.isNotBlank() }.orEmpty())
        appendLine()
        appendLine("=== CANDIDATE PROFILE (TRUTHFUL FACTS ONLY) ===")
        appendLine("Full Name: $realName")
        appendLine("Email: ${profile.email.ifBlank { resume?.email.orEmpty() }}")
        appendLine("Phone: ${profile.phone.ifBlank { resume?.phone.orEmpty() }}")
        appendLine("City: ${profile.currentLocation.ifBlank { resume?.location.orEmpty() }}")
        appendLine("College: ${profile.college} | Degree: ${profile.degree} | Branch: ${profile.branch} | Grad Year: ${profile.graduationYear} | CGPA: ${profile.cgpa}")
        appendLine("12th: ${profile.twelfthPercentage} | 10th: ${profile.tenthPercentage}")
        appendLine("LinkedIn: ${profile.linkedInUrl.ifBlank { resume?.linkedIn.orEmpty() }}")
        appendLine("GitHub: ${profile.githubUrl.ifBlank { resume?.github.orEmpty() }}")
        appendLine("Portfolio: ${profile.portfolioUrl.ifBlank { resume?.portfolio.orEmpty() }}")
        appendLine("Current Role: ${profile.currentRole} | Experience: ${profile.yearsExperience} | Relocate: ${profile.willingToRelocate}")
        appendLine("Availability: ${profile.availability} | Work Auth: ${profile.workAuthorization} | Expected CTC/Stipend: ${profile.expectedCtcOrStipend}")
        appendLine("Skills: ${profile.skillsSummary.ifBlank { resume?.skills.orEmpty().joinToString(", ") { it.skills } }}")
        if (profile.bioPitch.isNotBlank()) appendLine("Bio/Pitch: ${profile.bioPitch}")
        appendLine()
        if (history.isNotEmpty()) {
            appendLine("=== RECENT STEP HISTORY ===")
            history.forEach { appendLine("- $it") }
            appendLine()
        }
        appendLine("=== CURRENT PAGE SNAPSHOT (JSON + FORM HTML) ===")
        appendLine(snapshotJson.take(14_000))
        appendLine()
        appendLine("Return ONLY a JSON object: {\"actions\":[{\"type\":\"fill|select_option|click|attach_pdf|done|blocked\",\"idx\":0,\"value\":\"\",\"reason\":\"short description\"}]}")
    }

    private fun extractSnapshotField(snapshotJson: String, key: String): String {
        return runCatching {
            json.parseToJsonElement(snapshotJson).jsonObject[key]?.toString()?.trim('"').orEmpty()
        }.getOrDefault("")
    }

    companion object {
        private const val AGENT_SYSTEM_PROMPT =
            "You are an autonomous Android job-application browser agent. Output strict JSON only: " +
                "{\"actions\":[{\"type\":\"fill|select_option|click|attach_pdf|done|blocked\",\"idx\":<int>,\"value\":\"<str>\",\"reason\":\"<short>\"}]}. " +
                "Read formHtmlSummary AND interactiveElements carefully to understand every question on the page. " +
                "Fill ALL unfilled visible truthful fields in one batch, attach_pdf for resume uploads, then click Next/Continue/Review/Apply/Easy Apply. " +
                "NEVER stop early or return done while a Next/Continue/Apply button or unfilled question remains — keep advancing page by page. " +
                "Only return done once the final Submit button is ready for user review or application confirmation appears. " +
                "Return blocked ONLY if a CAPTCHA, OTP, or login wall strictly blocks progress. Never invent personal data."

        /**
         * Pure JVM-testable parser supporting both `{"actions":[...]}` and raw `[...]` JSON arrays.
         */
        fun parseActionsJson(rawJson: String): List<AgentAction> {
            val cleaned = rawJson.trim()
                .removePrefix("```json").removePrefix("```JSON").removePrefix("```")
                .removeSuffix("```")
                .trim()
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            return runCatching {
                when {
                    cleaned.startsWith("[") -> {
                        val arr = parser.parseToJsonElement(cleaned).jsonArray
                        arr.map { parser.decodeFromString<AgentAction>(it.toString()) }
                    }
                    else -> {
                        val start = cleaned.indexOf('{')
                        val end = cleaned.lastIndexOf('}')
                        val slice = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
                        val obj = parser.parseToJsonElement(slice).jsonObject
                        val arr = obj["actions"]?.jsonArray ?: return emptyList()
                        arr.map { parser.decodeFromString<AgentAction>(it.toString()) }
                    }
                }
            }.getOrDefault(emptyList())
        }

        /**
         * Detects clicking the same element >= 2 times with no URL change (infinite loop guard).
         */
        fun isRepeatedClickLoop(history: List<String>, signature: String): Boolean {
            return history.count { it == signature } >= 2
        }

        /**
         * Pure JVM-testable check detecting whether the snapshot shows an application confirmation page.
         */
        fun isConfirmationPage(snapshotJson: String): Boolean {
            if (snapshotJson.isBlank()) return false
            val lower = snapshotJson.lowercase(Locale.US)
            return listOf(
                "thank you for applying",
                "application submitted",
                "application has been sent",
                "application received",
                "your application was sent",
                "successfully applied"
            ).any { it in lower }
        }

        /**
         * Pure JVM-testable helper returning visible inline validation error strings from a snapshot JSON.
         */
        fun extractValidationErrors(snapshotJson: String): List<String> {
            if (snapshotJson.isBlank()) return emptyList()
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            return runCatching {
                val arr = parser.parseToJsonElement(snapshotJson)
                    .jsonObject["validationErrors"]
                    ?.jsonArray
                    ?: return emptyList()
                arr.mapNotNull { el ->
                    el.toString().trim().trim('"').takeIf { it.isNotBlank() }
                }
            }.getOrDefault(emptyList())
        }

        /**
         * Pure JVM-testable helper detecting whether a login, CAPTCHA, or OTP wall blocks the page.
         */
        fun hasLoginOrCaptchaWall(snapshotJson: String): Boolean {
            if (snapshotJson.isBlank()) return false
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            return runCatching {
                parser.parseToJsonElement(snapshotJson)
                    .jsonObject["hasLoginOrCaptcha"]
                    ?.toString()
                    ?.trim('"')
                    ?.equals("true", ignoreCase = true) == true
            }.getOrDefault(false)
        }

        /**
         * Pure JVM-testable helper detecting whether a real final Submit button is visible on the page.
         */
        fun hasVisibleFinalSubmit(snapshotJson: String): Boolean {
            if (snapshotJson.isBlank()) return false
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            return runCatching {
                parser.parseToJsonElement(snapshotJson)
                    .jsonObject["hasVisibleFinalSubmit"]
                    ?.toString()
                    ?.trim('"')
                    ?.equals("true", ignoreCase = true) == true
            }.getOrDefault(false)
        }

        /**
         * Pure JVM-testable helper checking if any required input/textarea/select/checkbox
         * inside `interactiveElements` is still unfilled.
         */
        private fun hasUnfilledRequiredFields(snapshotJson: String): Boolean {
            if (snapshotJson.isBlank()) return false
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            return runCatching {
                val items = parser.parseToJsonElement(snapshotJson)
                    .jsonObject["interactiveElements"]
                    ?.jsonArray
                    ?: return false
                val radioGroups = mutableMapOf<String, Boolean>()
                for (el in items) {
                    val obj = el.jsonObject
                    val required = obj["required"]?.toString()?.trim('"')?.equals("true", ignoreCase = true) == true
                    if (!required) continue
                    val tag = obj["tag"]?.toString()?.trim('"')?.lowercase(Locale.US).orEmpty()
                    val type = obj["type"]?.toString()?.trim('"')?.lowercase(Locale.US).orEmpty()
                    val checked = obj["checked"]?.toString()?.trim('"')?.equals("true", ignoreCase = true) == true
                    val value = obj["value"]?.toString()?.trim('"').orEmpty()
                    when {
                        type == "file" || type == "button" || type == "submit" || type == "hidden" -> Unit
                        type == "radio" -> {
                            val group = obj["label"]?.toString()?.trim('"').orEmpty().ifBlank { "radio" }
                            radioGroups[group] = (radioGroups[group] == true) || checked
                        }
                        type == "checkbox" -> if (!checked) return true
                        tag == "input" || tag == "textarea" || tag == "select" -> if (value.isBlank()) return true
                    }
                }
                radioGroups.values.any { !it }
            }.getOrDefault(false)
        }

        /**
         * Pure JVM-testable helper returning the interactive element count inside a DOM snapshot JSON.
         */
        fun extractDomElementCount(snapshotJson: String): Int {
            if (snapshotJson.isBlank()) return 0
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            return runCatching {
                parser.parseToJsonElement(snapshotJson)
                    .jsonObject["interactiveElements"]
                    ?.jsonArray
                    ?.size ?: 0
            }.getOrDefault(0)
        }
    }
}
