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
        maxSteps: Int = 10,
        onStep: (AgentStepEvent) -> Unit,
        shouldStop: () -> Boolean,
        platform: SmartApplyPlaybook.Platform? = null
    ): AgentResult {
        val safeMax = maxSteps.coerceIn(1, 15)
        val history = mutableListOf<String>()
        val clickSignatures = mutableListOf<String>()
        var totalActions = 0
        var lastUrl = ""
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
            val currentUrl = extractSnapshotField(snapshotJson, "url")
            if (currentUrl.isNotBlank() && currentUrl != lastUrl) {
                if (lastUrl.isNotBlank()) clickSignatures.clear()
                lastUrl = currentUrl
            }

            val prompt = buildStepPrompt(
                step = step,
                maxSteps = safeMax,
                snapshotJson = snapshotJson,
                job = job,
                profile = profile,
                resume = resume,
                realName = realName,
                history = history.takeLast(8),
                platformHint = platformHint
            )

            val rawResponse = aiRouter.generateJsonCompletion(
                systemPrompt = AGENT_SYSTEM_PROMPT,
                userPrompt = prompt,
                temperature = 0.1
            ).getOrElse { err ->
                val msg = "AI step $step failed: ${err.message ?: "unknown error"}"
                onStep(AgentStepEvent(step, safeMax, "error", msg, finished = true, error = true))
                return AgentResult(false, msg, step, totalActions)
            }

            val actions = parseActionsJson(rawResponse)
            if (actions.isEmpty()) {
                val msg = "Agent returned no further actions."
                onStep(AgentStepEvent(step, safeMax, "done", msg, finished = true))
                return AgentResult(false, msg, step, totalActions)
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
                        onStep(AgentStepEvent(step, safeMax, "click", detail))
                        delay(1100L)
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
                        onStep(AgentStepEvent(step, safeMax, actionType, detail))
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
        platformHint: String = ""
    ): String = buildString {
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
        appendLine("=== CURRENT PAGE SNAPSHOT (JSON) ===")
        appendLine(snapshotJson.take(9000))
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
                "Fill all visible truthful fields in one batch before clicking Next/Apply/Submit. " +
                "Use attach_pdf for file/resume upload inputs. " +
                "Return blocked if a CAPTCHA, OTP, or login wall blocks progress. " +
                "Return done once the application confirmation appears. Never invent personal data."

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
    }
}
