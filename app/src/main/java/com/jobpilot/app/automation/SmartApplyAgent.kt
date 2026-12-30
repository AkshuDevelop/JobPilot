package com.jobpilot.app.automation

import com.jobpilot.app.automation.validation.AiClient
import com.jobpilot.app.automation.validation.BoundaryResult
import com.jobpilot.app.automation.validation.Clock
import com.jobpilot.app.automation.validation.DomBridge
import com.jobpilot.app.automation.validation.SystemClock
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.ResumeProfileData
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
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
 * Production [AiClient] adapter routing structured JSON calls through [AiTaskProfile.STRUCTURED_FAST]
 * (thinking off, temperature 0.0, tight max_tokens) and text calls through [AiTaskProfile.REASONING].
 */
private class AiRouterClientAdapter(
    private val aiRouter: AiRouter
) : AiClient {
    override suspend fun generateJson(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double,
        maxTokens: Int
    ): BoundaryResult<String> {
        val profile = if (maxTokens <= AiTaskProfile.STRUCTURED_FAST.maxTokens && temperature <= 0.05) {
            AiTaskProfile.STRUCTURED_FAST
        } else {
            AiTaskProfile.REASONING
        }
        return aiRouter.generateJsonCompletion(
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            profile = profile
        ).fold(
            onSuccess = { BoundaryResult.Ok(it) },
            onFailure = { err ->
                BoundaryResult.Err(
                    code = err::class.simpleName ?: "ai_error",
                    message = err.message ?: "unknown error",
                    retryable = true
                )
            }
        )
    }

    override suspend fun generateText(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double,
        maxTokens: Int
    ): BoundaryResult<String> {
        return aiRouter.chatWithAssistant(userPrompt, systemPrompt).fold(
            onSuccess = { BoundaryResult.Ok(it) },
            onFailure = { err ->
                BoundaryResult.Err(
                    code = err::class.simpleName ?: "ai_error",
                    message = err.message ?: "unknown error",
                    retryable = true
                )
            }
        )
    }
}

/**
 * Production [DomBridge] adapter backed by [SmartApplyController].
 */
class SmartApplyControllerDomBridge(
    private val controller: SmartApplyController
) : DomBridge {
    override suspend fun evaluateJs(script: String): BoundaryResult<String> {
        val raw = controller.evaluateJsRaw(script)
            ?: return BoundaryResult.Err("webview_unavailable", "WebView is not attached", retryable = false)
        return BoundaryResult.Ok(raw)
    }

    override suspend fun captureCompactDom(): BoundaryResult<String> {
        val compact = controller.captureCompactDomMap()
        if (compact.isNotBlank() && compact != "{}" && compact != "null") {
            return BoundaryResult.Ok(compact)
        }
        val legacy = controller.capturePageSnapshot()
        return if (legacy.isNotBlank() && legacy != "{}" && legacy != "null") {
            BoundaryResult.Ok(legacy)
        } else {
            BoundaryResult.Err("empty_dom", "DOM snapshot was empty", retryable = true)
        }
    }

    override suspend fun currentUrl(): BoundaryResult<String> {
        return BoundaryResult.Ok(controller.currentPageUrl())
    }
}

/**
 * Autonomous multi-step AI browser agent that inspects the compact indexed DOM map via
 * [DomBridge], plans concrete actions through [AiClient] using [AiTaskProfile.STRUCTURED_FAST],
 * and executes batched fills/selects/checks/uploads/clicks until complete or stopped.
 */
class SmartApplyAgent(
    private val aiRouter: AiRouter,
    private val json: Json,
    private val aiClient: AiClient = AiRouterClientAdapter(aiRouter),
    private val domBridge: DomBridge? = null,
    private val clock: Clock = SystemClock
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
        val activeDomBridge: DomBridge = domBridge ?: SmartApplyControllerDomBridge(controller)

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

            val snapshotJson = captureBestSnapshot(activeDomBridge, controller)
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

            val plannedResult = planStepActions(
                domBridge = activeDomBridge,
                aiClient = aiClient,
                clock = clock,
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
            val actions = when (plannedResult) {
                is BoundaryResult.Ok -> plannedResult.value
                is BoundaryResult.Err -> {
                    val msg = "AI step $step failed: ${plannedResult.message}"
                    onStep(AgentStepEvent(step, safeMax, "error", msg, finished = true, error = true))
                    return AgentResult(false, msg, step, totalActions)
                }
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

            var i = 0
            while (i < actions.size) {
                if (shouldStop()) {
                    val msg = "Stopped by user."
                    onStep(AgentStepEvent(step, safeMax, "stopped", msg, finished = true))
                    return AgentResult(false, msg, step, totalActions)
                }

                val action = actions[i]
                val actionType = normalizeAgentActionType(action.type)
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
                                i++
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

                    "fill", "select_option", "check", "attach_pdf" -> {
                        val batch = mutableListOf<AgentAction>()
                        while (i < actions.size) {
                            val nextType = normalizeAgentActionType(actions[i].type)
                            if (nextType in BATCHABLE_NON_NAV_ACTIONS) {
                                batch += actions[i].copy(type = nextType)
                                i++
                            } else {
                                break
                            }
                        }
                        val diff = controller.executeBatchedPlan(batch)
                        val batchDone = diff.filled + diff.selected + diff.checked + diff.uploaded
                        totalActions += batchDone

                        // If a click immediately follows the batch, execute it after logging the batch diff.
                        var pendingClickLabel = ""
                        var clickedCount = 0
                        var missedCount = diff.missed
                        if (i < actions.size && normalizeAgentActionType(actions[i].type) == "click") {
                            val clickAction = actions[i].copy(type = "click")
                            val sig = "$currentUrl#idx:${clickAction.idx}"
                            if (isRepeatedClickLoop(clickSignatures, sig)) {
                                val msg = "Paused: repeated click loop detected on element #${clickAction.idx}."
                                onStep(AgentStepEvent(step, safeMax, "blocked", msg, finished = true, error = true))
                                return AgentResult(false, msg, step, totalActions)
                            }
                            clickSignatures += sig
                            val ok = controller.executeAgentAction(clickAction)
                            if (ok) {
                                clickedCount = 1
                                totalActions++
                                pendingClickLabel = clickAction.reason.ifBlank { "Clicked #${clickAction.idx}" }
                            } else {
                                missedCount++
                            }
                            i++
                        }

                        val summary = parseBatchDiffSummary(
                            actionsExecuted = batchDone + clickedCount,
                            filled = diff.filled,
                            selected = diff.selected,
                            checked = diff.checked,
                            clicked = clickedCount,
                            missed = missedCount,
                            uploaded = diff.uploaded
                        )
                        val detail = if (pendingClickLabel.isNotBlank()) {
                            "Step $step/$safeMax · $summary ($pendingClickLabel)"
                        } else {
                            "Step $step/$safeMax · $summary"
                        }
                        history += "step $step: $summary"
                        onStep(AgentStepEvent(step, safeMax, if (clickedCount > 0) "click" else actionType, detail))
                        if (clickedCount > 0) {
                            controller.waitForPageChange(currentHash, currentUrl, timeoutMs = 7500L, previousValidationErrors = validationErrors)
                        }
                        controller.ensureModalVisibleAndScrollSubmit()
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
                        if (ok) totalActions++
                        val clickSummary = parseBatchDiffSummary(
                            actionsExecuted = if (ok) 1 else 0,
                            filled = 0,
                            selected = 0,
                            checked = 0,
                            clicked = if (ok) 1 else 0,
                            missed = if (ok) 0 else 1
                        )
                        val detail = action.reason.ifBlank { "Clicked element #${action.idx}" }
                        history += "step $step: click(${action.idx}) -> ${if (ok) "ok" else "miss"} ($detail)"
                        onStep(AgentStepEvent(step, safeMax, "click", "Step $step/$safeMax · $clickSummary · $detail (waiting for page...)"))
                        controller.waitForPageChange(currentHash, currentUrl, timeoutMs = 7500L, previousValidationErrors = validationErrors)
                        controller.ensureModalVisibleAndScrollSubmit()
                        i++
                    }

                    else -> i++
                }
            }
        }

        val finalMsg = "Reached max $safeMax steps. Please review the page."
        onStep(AgentStepEvent(safeMax, safeMax, "done", finalMsg, finished = true))
        return AgentResult(false, finalMsg, safeMax, totalActions)
    }

    private suspend fun captureBestSnapshot(
        bridge: DomBridge,
        controller: SmartApplyController
    ): String {
        val fromBridge = bridge.captureCompactDom()
        if (fromBridge is BoundaryResult.Ok && fromBridge.value.isNotBlank() && fromBridge.value != "{}") {
            return fromBridge.value
        }
        return controller.capturePageSnapshot()
    }

    private fun extractSnapshotField(snapshotJson: String, key: String): String {
        return runCatching {
            json.parseToJsonElement(snapshotJson).jsonObject[key]?.toString()?.trim('"').orEmpty()
        }.getOrDefault("")
    }

    companion object {
        private val BATCHABLE_NON_NAV_ACTIONS = setOf("fill", "select_option", "check", "attach_pdf")
        private val NOISE_SCRIPT_REGEX = Regex("(?is)<script[^>]*>.*?</script>")
        private val NOISE_STYLE_REGEX = Regex("(?is)<style[^>]*>.*?</style>")
        private val NOISE_SVG_REGEX = Regex("(?is)<svg[^>]*>.*?</svg>")
        private val NOISE_COMMENT_REGEX = Regex("(?s)<!--.*?-->")
        private val NOISE_DATA_IMAGE_REGEX = Regex("(?i)data:image/[^\"'\\s)]+")
        private val WHITESPACE_REGEX = Regex("\\s+")

        private const val AGENT_SYSTEM_PROMPT =
            "You are an autonomous Android job-application browser agent. Output strict JSON only: " +
                "{\"actions\":[{\"type\":\"fill|select_option|check|click|attach_pdf|done|blocked\",\"idx\":<int>,\"value\":\"<str>\",\"reason\":\"<short>\"}]}. " +
                "Read the compact indexed DOM controls carefully to understand every question on the page. " +
                "Batch ALL unfilled visible truthful fields (fill, select_option, check, attach_pdf) together, then click Next/Continue/Review/Apply/Easy Apply. " +
                "NEVER stop early or return done while a Next/Continue/Apply button or unfilled question remains — keep advancing page by page. " +
                "Only return done once the final Submit button is ready for user review or application confirmation appears. " +
                "Return blocked ONLY if a CAPTCHA, OTP, or login wall strictly blocks progress. Never invent personal data."

        private fun normalizeAgentActionType(type: String): String {
            return when (type.lowercase(Locale.US).trim()) {
                "check", "toggle", "checkbox" -> "check"
                else -> SmartApplyPlaybook.normalizeActionType(type)
            }
        }

        /**
         * Plans one agent step through the injectable [DomBridge], [AiClient], and [Clock]
         * boundaries, always using [AiTaskProfile.STRUCTURED_FAST] (temperature 0.0, tight max_tokens).
         */
        suspend fun planStepActions(
            domBridge: DomBridge,
            aiClient: AiClient,
            clock: Clock,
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
        ): BoundaryResult<List<AgentAction>> {
            val prompt = buildStepPrompt(
                step = step,
                maxSteps = maxSteps,
                snapshotJson = snapshotJson,
                job = job,
                profile = profile,
                resume = resume,
                realName = realName,
                history = history,
                platformHint = platformHint,
                validationErrors = validationErrors
            )

            val firstResult = aiClient.generateJson(
                systemPrompt = AGENT_SYSTEM_PROMPT,
                userPrompt = prompt,
                temperature = AiTaskProfile.STRUCTURED_FAST.temperature,
                maxTokens = AiTaskProfile.STRUCTURED_FAST.maxTokens
            )
            if (firstResult is BoundaryResult.Err) return firstResult

            val firstActions = parseActionsJson((firstResult as BoundaryResult.Ok).value)
            if (firstActions.isNotEmpty()) return BoundaryResult.Ok(firstActions)

            // Retry once after brief SPA hydration delay via injected Clock before falling back.
            clock.sleepMs(700L)
            val retrySnapshot = (domBridge.captureCompactDom() as? BoundaryResult.Ok)
                ?.value
                ?.takeIf { it.isNotBlank() && it != "{}" }
                ?: snapshotJson
            val retryValidationErrors = extractValidationErrors(retrySnapshot)
            val retryPrompt = buildStepPrompt(
                step = step,
                maxSteps = maxSteps,
                snapshotJson = retrySnapshot,
                job = job,
                profile = profile,
                resume = resume,
                realName = realName,
                history = history,
                platformHint = platformHint,
                validationErrors = retryValidationErrors
            )
            val retryResult = aiClient.generateJson(
                systemPrompt = AGENT_SYSTEM_PROMPT,
                userPrompt = retryPrompt,
                temperature = AiTaskProfile.STRUCTURED_FAST.temperature,
                maxTokens = AiTaskProfile.STRUCTURED_FAST.maxTokens
            )
            return when (retryResult) {
                is BoundaryResult.Ok -> BoundaryResult.Ok(parseActionsJson(retryResult.value))
                is BoundaryResult.Err -> BoundaryResult.Ok(emptyList())
            }
        }

        internal fun buildStepPrompt(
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
            appendLine("=== COMPACT INDEXED DOM MAP ===")
            appendLine(formatCompactPrompt(snapshotJson))
            appendLine()
            appendLine("Return ONLY a JSON object: {\"actions\":[{\"type\":\"fill|select_option|check|click|attach_pdf|done|blocked\",\"idx\":0,\"value\":\"\",\"reason\":\"short description\"}]}")
        }

        /**
         * Pure JVM-testable helper that strips `<script>`, `<style>`, `<svg>`, base64 image blobs,
         * and oversized HTML/text summaries while keeping the compact DOM JSON within [maxChars].
         */
        fun formatCompactPrompt(snapshotJson: String, maxChars: Int = 4000): String {
            if (maxChars <= 0 || snapshotJson.isBlank()) return ""
            val stripped = snapshotJson
                .replace(NOISE_SCRIPT_REGEX, " ")
                .replace(NOISE_STYLE_REGEX, " ")
                .replace(NOISE_SVG_REGEX, " ")
                .replace(NOISE_COMMENT_REGEX, " ")
                .replace(NOISE_DATA_IMAGE_REGEX, "")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
            if (stripped.length <= maxChars) return stripped

            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            val parsed = runCatching { parser.parseToJsonElement(stripped).jsonObject }.getOrNull()
                ?: return stripped.take(maxChars)

            val rawControls = parsed["controls"]?.jsonArray
                ?: parsed["interactiveElements"]?.jsonArray
                ?: JsonArray(emptyList())

            val compactControls = rawControls.mapNotNull { el ->
                val obj = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
                val id = obj["id"] ?: obj["idx"] ?: return@mapNotNull null
                val tag = obj["tag"]?.toString()?.trim('"').orEmpty()
                val role = obj["role"]?.toString()?.trim('"').orEmpty()
                val label = (obj["label"]?.toString()?.trim('"').orEmpty()
                    .ifBlank { obj["text"]?.toString()?.trim('"').orEmpty() })
                    .replace(NOISE_DATA_IMAGE_REGEX, "")
                    .replace(WHITESPACE_REGEX, " ")
                    .trim()
                    .take(52)
                val type = obj["type"]?.toString()?.trim('"').orEmpty()
                val value = (obj["val"]?.toString()?.trim('"').orEmpty()
                    .ifBlank { obj["value"]?.toString()?.trim('"').orEmpty() })
                    .replace(NOISE_DATA_IMAGE_REGEX, "")
                    .take(40)
                val req = obj["req"]?.toString()?.trim('"')?.equals("true", ignoreCase = true) == true ||
                    obj["required"]?.toString()?.trim('"')?.equals("true", ignoreCase = true) == true
                val chk = obj["chk"] ?: obj["checked"]
                val opts = (obj["opts"]?.jsonArray ?: obj["options"]?.jsonArray)?.take(6)

                buildJsonObject {
                    put("id", id)
                    if (tag.isNotBlank()) put("tag", tag)
                    if (role.isNotBlank()) put("role", role)
                    if (label.isNotBlank()) put("label", label)
                    if (type.isNotBlank()) put("type", type)
                    if (value.isNotBlank()) put("val", value)
                    if (req) put("req", true)
                    if (chk != null) put("chk", chk)
                    if (opts != null && opts.isNotEmpty()) {
                        put("opts", JsonArray(opts))
                    }
                }
            }.toMutableList()

            fun buildPayload(controls: List<JsonObject>): String = buildJsonObject {
                parsed["url"]?.let { put("url", it) }
                parsed["pageHash"]?.let { put("pageHash", it) }
                parsed["validationErrors"]?.let { put("validationErrors", it) }
                parsed["hasLoginOrCaptcha"]?.let { put("hasLoginOrCaptcha", it) }
                parsed["hasVisibleFinalSubmit"]?.let { put("hasVisibleFinalSubmit", it) }
                parsed["hasVisibleNextOrApply"]?.let { put("hasVisibleNextOrApply", it) }
                parsed["confirmed"]?.let { put("confirmed", it) }
                put("controls", buildJsonArray { controls.forEach { add(it) } })
            }.toString()

            var result = buildPayload(compactControls)
            while (result.length > maxChars && compactControls.isNotEmpty()) {
                compactControls.removeAt(compactControls.lastIndex)
                result = buildPayload(compactControls)
            }
            return if (result.length <= maxChars) result else result.take(maxChars)
        }

        /**
         * Pure JVM-testable formatter returning a crisp one-line summary diff for a batched step
         * (e.g. `"Filled 4, Selected 1, Clicked 1"`).
         */
        fun parseBatchDiffSummary(
            actionsExecuted: Int,
            filled: Int,
            selected: Int,
            checked: Int,
            clicked: Int,
            missed: Int,
            uploaded: Int = 0
        ): String {
            val parts = mutableListOf<String>()
            if (filled > 0) parts += "Filled $filled"
            if (selected > 0) parts += "Selected $selected"
            if (checked > 0) parts += "Checked $checked"
            if (uploaded > 0) parts += "Uploaded $uploaded"
            if (clicked > 0) parts += "Clicked $clicked"
            if (missed > 0) parts += "Missed $missed"
            return when {
                parts.isNotEmpty() -> parts.joinToString(", ")
                actionsExecuted > 0 -> "Executed $actionsExecuted action(s)"
                else -> "No changes"
            }
        }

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
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            val confirmedFlag = runCatching {
                parser.parseToJsonElement(snapshotJson)
                    .jsonObject["confirmed"]
                    ?.toString()
                    ?.trim('"')
                    ?.equals("true", ignoreCase = true) == true
            }.getOrDefault(false)
            if (confirmedFlag) return true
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
         * inside `controls` or `interactiveElements` is still unfilled.
         */
        internal fun hasUnfilledRequiredFields(snapshotJson: String): Boolean {
            if (snapshotJson.isBlank()) return false
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            return runCatching {
                val root = parser.parseToJsonElement(snapshotJson).jsonObject
                val items = root["controls"]?.jsonArray
                    ?: root["interactiveElements"]?.jsonArray
                    ?: return false
                val radioGroups = mutableMapOf<String, Boolean>()
                for (el in items) {
                    val obj = el.jsonObject
                    val required = obj["req"]?.toString()?.trim('"')?.equals("true", ignoreCase = true) == true ||
                        obj["required"]?.toString()?.trim('"')?.equals("true", ignoreCase = true) == true
                    if (!required) continue
                    val tag = obj["tag"]?.toString()?.trim('"')?.lowercase(Locale.US).orEmpty()
                    val type = obj["type"]?.toString()?.trim('"')?.lowercase(Locale.US).orEmpty()
                    val checked = obj["chk"]?.toString()?.trim('"')?.equals("true", ignoreCase = true) == true ||
                        obj["checked"]?.toString()?.trim('"')?.equals("true", ignoreCase = true) == true
                    val value = obj["val"]?.toString()?.trim('"').orEmpty()
                        .ifBlank { obj["value"]?.toString()?.trim('"').orEmpty() }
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
         * Pure JVM-testable helper returning the interactive element count inside a DOM snapshot JSON
         * (supports both compact `controls` and legacy `interactiveElements`).
         */
        fun extractDomElementCount(snapshotJson: String): Int {
            if (snapshotJson.isBlank()) return 0
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            return runCatching {
                val root = parser.parseToJsonElement(snapshotJson).jsonObject
                root["controls"]?.jsonArray?.size
                    ?: root["interactiveElements"]?.jsonArray?.size
                    ?: 0
            }.getOrDefault(0)
        }
    }
}
