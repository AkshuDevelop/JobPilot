package com.jobpilot.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jobpilot.app.automation.AssistantHelper
import com.jobpilot.app.automation.EmailDraftBuilder
import com.jobpilot.app.automation.EmailIntentHelper
import com.jobpilot.app.core.AppContainer
import com.jobpilot.app.data.db.ApplicationEntity
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.model.AiProviderType
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.DashboardStats
import com.jobpilot.app.data.model.JobStage
import com.jobpilot.app.data.model.JobWithApplication
import com.jobpilot.app.data.model.PortalType
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.prefs.UserSettings
import com.jobpilot.app.data.security.PortalCookieHelper
import com.jobpilot.app.data.security.PortalSessionStatus
import com.jobpilot.app.data.work.JobScanWorker
import com.jobpilot.app.ui.components.AppTab
import com.jobpilot.app.ui.components.FloatingBottomBar
import com.jobpilot.app.ui.screens.ApplicationsScreen
import com.jobpilot.app.ui.screens.HomeScreen
import com.jobpilot.app.ui.screens.OnboardingScreen
import com.jobpilot.app.ui.screens.PortalLoginsScreen
import com.jobpilot.app.ui.screens.ProfileScreen
import com.jobpilot.app.ui.screens.ReferralsScreen
import com.jobpilot.app.ui.sheets.ApiKeysSheet
import com.jobpilot.app.ui.sheets.AssistantSheet
import com.jobpilot.app.ui.sheets.FilterSheet
import com.jobpilot.app.ui.sheets.JobFilterState
import com.jobpilot.app.ui.sheets.PastePostSheet
import com.jobpilot.app.ui.sheets.PortalLoginSheet
import com.jobpilot.app.ui.sheets.ReferralFinderSheet
import com.jobpilot.app.ui.sheets.ReferralReviewSheet
import com.jobpilot.app.ui.sheets.SmartApplySheet
import com.jobpilot.app.ui.sheets.TailoredPdfSheet
import com.jobpilot.app.ui.theme.JobPilotTheme
import kotlinx.coroutines.launch

@Composable
fun JobPilotApp(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settingsOrNull by container.repository.settings.collectAsState(initial = null)
    val settings = settingsOrNull ?: UserSettings()
    val settingsLoaded = settingsOrNull != null
    val keyVaultStatus by container.repository.keyVaultStatus.collectAsState()
    val jobsWithApps by container.repository.jobsWithApplications.collectAsState(initial = emptyList())
    val referrals by container.repository.referrals.collectAsState(initial = emptyList())
    val chatMessages by container.repository.chatMessages.collectAsState(initial = emptyList())
    val resumeProfile by container.repository.resumeProfile.collectAsState(initial = null)
    val stats by container.repository.dashboardStats.collectAsState(
        initial = DashboardStats(
            jobsScanned = 0,
            readyToSend = 0,
            applicationsSent = 0,
            referralsSent = 0,
            emailsSentToday = 0,
            dailyEmailCap = UserSettings.DEFAULT_DAILY_EMAIL_CAP
        )
    )

    val resumeProfileData = remember(resumeProfile?.parsedJson) {
        val raw = resumeProfile?.parsedJson.orEmpty()
        if (raw.isBlank()) null
        else runCatching { container.json.decodeFromString<ResumeProfileData>(raw) }.getOrNull()
    }

    val realUserName = remember(settings.applicantProfile, resumeProfileData, resumeProfile, keyVaultStatus.gmailEmail) {
        EmailDraftBuilder.resolveRealName(
            resume = resumeProfileData,
            fallbackName = resumeProfile?.fullName.orEmpty(),
            fallbackEmail = keyVaultStatus.gmailEmail,
            applicantProfile = settings.applicantProfile
        )
    }

    val realUserEmail = remember(settings.applicantProfile, resumeProfileData, resumeProfile, keyVaultStatus.gmailEmail) {
        settings.applicantProfile.email.ifBlank { null }
            ?: resumeProfileData?.email?.ifBlank { null }
            ?: resumeProfile?.email?.ifBlank { null }
            ?: keyVaultStatus.gmailEmail
    }

    // Keep AI Router synchronized with DataStore preferences
    LaunchedEffect(settings.primaryAiProvider, settings.nvidiaModel, settings.geminiModel, settings.aiAutoFallback) {
        container.aiRouter.primaryProvider = settings.primaryAiProvider
        container.aiRouter.autoFallback = settings.aiAutoFallback
        container.nvidiaClient.setModel(settings.nvidiaModel)
        container.geminiClient.setModel(settings.geminiModel)
    }

    val appSigningSha1 = remember {
        runCatching { container.gmailAuthManager.getAppSigningSha1() }.getOrDefault("")
    }

    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var isScanning by remember { mutableStateOf(false) }
    var isRescoring by remember { mutableStateOf(false) }
    var isSendingChat by remember { mutableStateOf(false) }
    var isParsingPost by remember { mutableStateOf(false) }
    var isUploadingResume by remember { mutableStateOf(false) }
    var tailoringJobId by remember { mutableStateOf<Long?>(null) }
    var sendingApplicationId by remember { mutableStateOf<Long?>(null) }
    var sendingReferralId by remember { mutableStateOf<Long?>(null) }

    var showApiKeysSheet by remember { mutableStateOf(false) }
    var showPastePostSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showAssistantSheet by remember { mutableStateOf(false) }
    var showOnboardingEditor by remember { mutableStateOf(false) }
    var showPortalLoginsScreen by remember { mutableStateOf(false) }
    var guidedPortalQueue by remember { mutableStateOf<List<PortalType>>(emptyList()) }
    var lastScanPortalsNeedingLogin by remember { mutableStateOf<List<String>>(emptyList()) }
    var portalCookieRefreshTick by remember { mutableStateOf(0) }
    var onboardingExtractedProfile by remember { mutableStateOf<ApplicantProfile?>(null) }
    var filterState by remember { mutableStateOf(JobFilterState()) }
    var activePortalLogin by remember { mutableStateOf<Pair<PortalType, String?>?>(null) }

    val portalStatuses = remember(settings.connectedPortals, portalCookieRefreshTick) {
        PortalType.entries.associateWith { portal ->
            PortalCookieHelper.checkPortalSession(portal, portal.name in settings.connectedPortals)
        }
    }
    var previewItem by remember { mutableStateOf<JobWithApplication?>(null) }
    var smartApplyItem by remember { mutableStateOf<JobWithApplication?>(null) }
    var referralFinderJob by remember { mutableStateOf<JobEntity?>(null) }
    var reviewReferral by remember { mutableStateOf<ReferralEntity?>(null) }
    var recentlyDeletedJobs by remember { mutableStateOf<List<JobEntity>>(emptyList()) }
    var recentlyDeletedApps by remember { mutableStateOf<List<ApplicationEntity>>(emptyList()) }
    var recentlyDeletedReferrals by remember { mutableStateOf<List<ReferralEntity>>(emptyList()) }

    val showToast: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    val restoreLastJob: () -> Unit = {
        val last = recentlyDeletedJobs.lastOrNull()
        if (last != null) {
            recentlyDeletedJobs = recentlyDeletedJobs.dropLast(1)
            scope.launch {
                container.repository.restoreJob(last)
                showToast("Restored ${last.title}")
            }
        }
    }

    val restoreLastApplication: () -> Unit = {
        val last = recentlyDeletedApps.lastOrNull()
        if (last != null) {
            recentlyDeletedApps = recentlyDeletedApps.dropLast(1)
            scope.launch {
                container.repository.restoreApplication(last)
                showToast("Restored application")
            }
        }
    }

    val restoreLastReferral: () -> Unit = {
        val last = recentlyDeletedReferrals.lastOrNull()
        if (last != null) {
            recentlyDeletedReferrals = recentlyDeletedReferrals.dropLast(1)
            scope.launch {
                container.repository.upsertReferral(last)
                showToast("Restored referral")
            }
        }
    }

    val gmailSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data: Intent? = result.data
        container.gmailAuthManager.handleSignInResult(data)
            .onSuccess { email -> showToast("Gmail connected ($email)") }
            .onFailure { err -> showToast(err.message ?: "Gmail sign-in failed") }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isUploadingResume = true
            scope.launch {
                val fileName = resolveDisplayName(context, uri)
                container.resumeParser.importMasterResume(uri, fileName)
                    .onSuccess { profile ->
                        container.repository.saveResumeProfile(profile)
                        val rescored = container.repository.rescoreAllJobsLocally()
                        showToast("Master resume cached · rescored $rescored role(s)")
                    }
                    .onFailure { err ->
                        showToast(err.message ?: "Failed to read resume PDF")
                    }
                isUploadingResume = false
            }
        }
    }

    val onboardingPdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isUploadingResume = true
            scope.launch {
                val fileName = resolveDisplayName(context, uri)
                container.resumeParser.extractApplicantProfileFromUri(uri, fileName)
                    .onSuccess { (extracted, resumeEntity) ->
                        container.repository.saveResumeProfile(resumeEntity)
                        onboardingExtractedProfile = extracted
                        val count = listOf(
                            extracted.fullName,
                            extracted.email,
                            extracted.phone,
                            extracted.linkedInUrl,
                            extracted.githubUrl,
                            extracted.portfolioUrl,
                            extracted.college,
                            extracted.degree,
                            extracted.branch,
                            extracted.graduationYear,
                            extracted.cgpa,
                            extracted.twelfthPercentage,
                            extracted.tenthPercentage
                        ).count { it.isNotBlank() }
                        showToast("Extracted $count field(s) instantly from $fileName")
                    }
                    .onFailure { err ->
                        showToast(err.message ?: "Failed to read resume PDF")
                    }
                isUploadingResume = false
            }
        }
    }

    val activeApplicationsBadge = remember(jobsWithApps) {
        jobsWithApps.count { item ->
            val st = item.application?.stage
            st == JobStage.READY.name || st == JobStage.PROGRESS.name
        }
    }

    val startTailoring: (JobEntity) -> Unit = { job ->
        if (tailoringJobId == null) {
            tailoringJobId = job.id
            scope.launch {
                container.tailoringPipeline.tailorJob(job, settings.applicantProfile)
                    .onSuccess {
                        val updated = container.repository.getJobWithApplication(job.id)
                        if (updated != null) {
                            previewItem = updated
                        }
                        showToast("Tailored 1-page ATS PDF ready")
                    }
                    .onFailure { err ->
                        showToast(err.message ?: "Could not tailor resume")
                    }
                tailoringJobId = null
            }
        }
    }

    val sendApplication: (JobWithApplication) -> Unit = { item ->
        val app = item.application
        if (app != null && sendingApplicationId == null) {
            sendingApplicationId = app.id
            scope.launch {
                container.gmailSender.sendApplicationEmail(app)
                    .onSuccess {
                        previewItem = null
                        smartApplyItem = null
                        showToast("Application sent via Gmail")
                    }
                    .onFailure { err ->
                        showToast(err.message ?: "Failed to send email")
                    }
                sendingApplicationId = null
            }
        }
    }

    val sendAssistantMessage: (String) -> Unit = { text ->
        if (!isSendingChat && text.isNotBlank()) {
            isSendingChat = true
            scope.launch {
                container.repository.addChatMessage("USER", text)
                val liveContext = AssistantHelper.buildLiveContextSummary(
                    jobs = jobsWithApps,
                    resume = resumeProfile,
                    settings = settings
                )
                val reply = container.aiRouter.chatWithAssistant(text, liveContext)
                    .getOrElse {
                        AssistantHelper.buildLocalCategorizedReply(
                            userPrompt = text,
                            jobs = jobsWithApps,
                            resume = resumeProfile
                        )
                    }
                container.repository.addChatMessage("ASSISTANT", reply)
                isSendingChat = false
            }
        }
    }

    JobPilotTheme(appearanceMode = settings.appearanceMode) {
        if (!settingsLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(JobPilotTheme.colors.canvas)
            )
            return@JobPilotTheme
        }

        val showOnboarding = !settings.onboardingCompleted || showOnboardingEditor
        if (showOnboarding) {
            val prefill = remember(onboardingExtractedProfile, settings.applicantProfile, resumeProfileData, resumeProfile) {
                val ext = onboardingExtractedProfile
                val base = settings.applicantProfile
                val edu = resumeProfileData?.education?.firstOrNull()
                base.copy(
                    fullName = ext?.fullName?.ifBlank { null } ?: base.fullName.ifBlank { resumeProfileData?.fullName.orEmpty().ifBlank { resumeProfile?.fullName.orEmpty() } },
                    email = ext?.email?.ifBlank { null } ?: base.email.ifBlank { resumeProfileData?.email.orEmpty().ifBlank { resumeProfile?.email.orEmpty() } },
                    phone = ext?.phone?.ifBlank { null } ?: base.phone.ifBlank { resumeProfileData?.phone.orEmpty().ifBlank { resumeProfile?.phone.orEmpty() } },
                    currentLocation = ext?.currentLocation?.ifBlank { null } ?: base.currentLocation.ifBlank { resumeProfileData?.location.orEmpty().ifBlank { resumeProfile?.location.orEmpty() } },
                    linkedInUrl = ext?.linkedInUrl?.ifBlank { null } ?: base.linkedInUrl.ifBlank { resumeProfileData?.linkedIn.orEmpty().ifBlank { resumeProfile?.linkedInUrl.orEmpty() } },
                    githubUrl = ext?.githubUrl?.ifBlank { null } ?: base.githubUrl.ifBlank { resumeProfileData?.github.orEmpty().ifBlank { resumeProfile?.githubUrl.orEmpty() } },
                    portfolioUrl = ext?.portfolioUrl?.ifBlank { null } ?: base.portfolioUrl.ifBlank { resumeProfileData?.portfolio.orEmpty().ifBlank { resumeProfile?.portfolioUrl.orEmpty() } },
                    college = ext?.college?.ifBlank { null } ?: base.college.ifBlank { edu?.institution.orEmpty() },
                    degree = ext?.degree?.ifBlank { null } ?: base.degree.ifBlank { edu?.degree.orEmpty() },
                    branch = ext?.branch?.ifBlank { null } ?: base.branch,
                    graduationYear = ext?.graduationYear?.ifBlank { null } ?: base.graduationYear.ifBlank { edu?.dateRange.orEmpty() },
                    cgpa = ext?.cgpa?.ifBlank { null } ?: base.cgpa.ifBlank { edu?.gpa.orEmpty() },
                    twelfthSchool = ext?.twelfthSchool?.ifBlank { null } ?: base.twelfthSchool,
                    twelfthPercentage = ext?.twelfthPercentage?.ifBlank { null } ?: base.twelfthPercentage,
                    tenthSchool = ext?.tenthSchool?.ifBlank { null } ?: base.tenthSchool,
                    tenthPercentage = ext?.tenthPercentage?.ifBlank { null } ?: base.tenthPercentage
                )
            }
            OnboardingScreen(
                initialProfile = prefill,
                isEditMode = settings.onboardingCompleted,
                isUploadingResume = isUploadingResume,
                onUploadResumePdf = {
                    onboardingPdfPickerLauncher.launch(arrayOf("application/pdf"))
                },
                onSave = { savedProfile ->
                    scope.launch {
                        container.repository.saveApplicantProfile(savedProfile, markOnboardingComplete = true)
                        onboardingExtractedProfile = null
                        showOnboardingEditor = false
                        showToast("Profile saved for Smart Apply & PDFs")
                    }
                },
                onClose = if (settings.onboardingCompleted) {
                    {
                        onboardingExtractedProfile = null
                        showOnboardingEditor = false
                    }
                } else null
            )
            return@JobPilotTheme
        }

        if (showPortalLoginsScreen) {
            PortalLoginsScreen(
                statuses = portalStatuses,
                onBack = {
                    showPortalLoginsScreen = false
                    portalCookieRefreshTick++
                },
                onSignInPortal = { portal ->
                    guidedPortalQueue = emptyList()
                    activePortalLogin = portal to null
                },
                onReverifyPortal = { portal ->
                    val status = PortalCookieHelper.checkPortalSession(portal, portal.name in settings.connectedPortals)
                    val signedIn = status == PortalSessionStatus.SIGNED_IN
                    scope.launch { container.preferences.setPortalConnected(portal.name, signedIn) }
                    portalCookieRefreshTick++
                    showToast("${portal.label}: ${status.label}")
                },
                onSignOutPortal = { portal ->
                    PortalCookieHelper.clearPortalCookies(portal)
                    scope.launch { container.preferences.setPortalConnected(portal.name, false) }
                    portalCookieRefreshTick++
                    showToast("Signed out of ${portal.label}")
                },
                onSignInAllUnsigned = {
                    val unsigned = PortalType.entries.filter {
                        portalStatuses[it] != PortalSessionStatus.SIGNED_IN
                    }
                    if (unsigned.isNotEmpty()) {
                        guidedPortalQueue = unsigned.drop(1)
                        activePortalLogin = unsigned.first() to null
                    }
                }
            )
            activePortalLogin?.let { (portal, customUrl) ->
                PortalLoginSheet(
                    portal = portal,
                    initialUrl = customUrl,
                    isCurrentlyConnected = portal.name in settings.connectedPortals,
                    onConnectionChanged = { connected ->
                        scope.launch { container.preferences.setPortalConnected(portal.name, connected) }
                        portalCookieRefreshTick++
                    },
                    onDismiss = { detectedConnected ->
                        if (detectedConnected) {
                            scope.launch { container.preferences.setPortalConnected(portal.name, true) }
                        }
                        portalCookieRefreshTick++
                        val next = guidedPortalQueue.firstOrNull()
                        if (next != null) {
                            guidedPortalQueue = guidedPortalQueue.drop(1)
                            activePortalLogin = next to null
                        } else {
                            activePortalLogin = null
                        }
                    }
                )
            }
            return@JobPilotTheme
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(JobPilotTheme.colors.canvas)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tab_content",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
                    AppTab.HOME -> HomeScreen(
                        jobs = jobsWithApps,
                        settings = settings,
                        filterState = filterState,
                        keyVaultStatus = keyVaultStatus,
                        chatCount = chatMessages.size,
                        canRestoreDeleted = recentlyDeletedJobs.isNotEmpty(),
                        portalsNeedingLogin = lastScanPortalsNeedingLogin,
                        isScanning = isScanning,
                        isRescoring = isRescoring,
                        isSendingChat = isSendingChat,
                        tailoringJobId = tailoringJobId,
                        onScanSources = {
                            if (!isScanning) {
                                isScanning = true
                                scope.launch {
                                    runCatching { container.repository.scanAllSources() }
                                        .onSuccess { summary ->
                                            lastScanPortalsNeedingLogin = summary.portalsNeedingLogin
                                            showToast("Added ${summary.insertedCount} new role(s) (${summary.duplicateCount} skipped)")
                                        }
                                        .onFailure { err ->
                                            showToast(err.message ?: "Scan failed")
                                        }
                                    isScanning = false
                                }
                            }
                        },
                        onScoreAllJobs = {
                            if (!isRescoring) {
                                isRescoring = true
                                scope.launch {
                                    runCatching { container.repository.rescoreAllJobsLocally() }
                                        .onSuccess { count ->
                                            showToast("Scored & checked $count role(s)")
                                        }
                                        .onFailure { err ->
                                            showToast(err.message ?: "Scoring failed")
                                        }
                                    isRescoring = false
                                }
                            }
                        },
                        onRestoreLastDeleted = restoreLastJob,
                        onOpenPortalLogins = { showPortalLoginsScreen = true },
                        onOpenPastePost = { showPastePostSheet = true },
                        onOpenFilters = { showFilterSheet = true },
                        onOpenSetupKeys = { showApiKeysSheet = true },
                        onOpenChatHistory = { showAssistantSheet = true },
                        onSendChat = { text ->
                            showAssistantSheet = true
                            sendAssistantMessage(text)
                        },
                        onSmartApplyJob = { item ->
                            smartApplyItem = item
                            if (item.application?.stage == JobStage.READY.name) {
                                scope.launch {
                                    container.repository.updateApplicationStage(item.job.id, JobStage.PROGRESS)
                                }
                            }
                        },
                        onFindReferral = { item ->
                            referralFinderJob = item.job
                        },
                        onOpenLink = { item ->
                            val rawUrl = item.job.url.trim()
                            if (rawUrl.isBlank()) {
                                showToast("No portal link on this job")
                            } else {
                                runCatching {
                                    val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                                        rawUrl
                                    } else {
                                        "https://$rawUrl"
                                    }
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                                }.onFailure {
                                    showToast("Could not open link")
                                }
                            }
                        },
                        onToggleSaveJob = { item ->
                            scope.launch {
                                container.repository.toggleJobSaved(item.job.id)
                            }
                        },
                        onDeleteJob = { item ->
                            scope.launch {
                                recentlyDeletedJobs = recentlyDeletedJobs + item.job
                                container.repository.deleteJob(item.job.id)
                                val res = snackbarHostState.showSnackbar(
                                    message = "Removed ${item.job.title}",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Long
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    restoreLastJob()
                                }
                            }
                        }
                    )

                    AppTab.APPLICATIONS -> ApplicationsScreen(
                        allItems = jobsWithApps,
                        stats = stats,
                        canRestoreDeleted = recentlyDeletedApps.isNotEmpty(),
                        sendingApplicationId = sendingApplicationId,
                        onPreviewPdf = { item -> previewItem = item },
                        onSendEmail = sendApplication,
                        onOpenSmartApply = { item ->
                            smartApplyItem = item
                            if (item.application?.stage == JobStage.READY.name) {
                                scope.launch {
                                    container.repository.updateApplicationStage(item.job.id, JobStage.PROGRESS)
                                }
                            }
                        },
                        onMoveStage = { item, stage ->
                            scope.launch {
                                container.repository.updateApplicationStage(item.job.id, stage)
                                showToast("Moved to ${stage.name.lowercase().replaceFirstChar { it.uppercase() }}")
                            }
                        },
                        onDeleteApplication = { item ->
                            scope.launch {
                                val app = item.application
                                if (app != null) {
                                    recentlyDeletedApps = recentlyDeletedApps + app
                                    container.repository.deleteApplication(app.id)
                                } else {
                                    container.repository.deleteApplicationByJobId(item.job.id)
                                }
                                val res = snackbarHostState.showSnackbar(
                                    message = "Removed ${item.job.title}",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Long
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    restoreLastApplication()
                                }
                            }
                        },
                        onDeleteSelectedApplications = { apps ->
                            scope.launch {
                                val appEntities = apps.mapNotNull { it.application }
                                recentlyDeletedApps = recentlyDeletedApps + appEntities
                                for (app in appEntities) {
                                    container.repository.deleteApplication(app.id)
                                }
                                val res = snackbarHostState.showSnackbar(
                                    message = "Removed ${apps.size} application(s)",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Long
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    for (app in appEntities.reversed()) {
                                        container.repository.restoreApplication(app)
                                    }
                                    showToast("Restored ${apps.size} application(s)")
                                }
                            }
                        },
                        onRestoreLastDeleted = restoreLastApplication,
                        onGoHome = { selectedTab = AppTab.HOME }
                    )

                    AppTab.REFERRALS -> ReferralsScreen(
                        referrals = referrals,
                        stats = stats,
                        canRestoreDeleted = recentlyDeletedReferrals.isNotEmpty(),
                        onOpenReview = { ref -> reviewReferral = ref },
                        onDeleteReferral = { referral ->
                            scope.launch {
                                recentlyDeletedReferrals = recentlyDeletedReferrals + referral
                                container.repository.deleteReferral(referral.id)
                                val res = snackbarHostState.showSnackbar(
                                    message = "Removed ${referral.personName.ifBlank { referral.company }}",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Long
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    restoreLastReferral()
                                }
                            }
                        },
                        onDeleteSelectedReferrals = { referrals ->
                            scope.launch {
                                recentlyDeletedReferrals = recentlyDeletedReferrals + referrals
                                for (r in referrals) {
                                    container.repository.deleteReferral(r.id)
                                }
                                val res = snackbarHostState.showSnackbar(
                                    message = "Removed ${referrals.size} referral(s)",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Long
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    for (r in referrals.reversed()) {
                                        container.repository.upsertReferral(r)
                                    }
                                    showToast("Restored ${referrals.size} referral(s)")
                                }
                            }
                        },
                        onRestoreLastDeleted = restoreLastReferral,
                        onStatusMessage = { msg -> showToast(msg) },
                        context = LocalContext.current
                    )

                    AppTab.PROFILE -> ProfileScreen(
                        resumeProfile = resumeProfile,
                        stats = stats,
                        settings = settings,
                        keyVaultStatus = keyVaultStatus,
                        appSigningSha1 = appSigningSha1,
                        isUploadingResume = isUploadingResume,
                        onAppearanceChange = { mode ->
                            scope.launch { container.preferences.setAppearanceMode(mode) }
                        },
                        onPreferredLocationsChange = { locations ->
                            scope.launch { container.preferences.setPreferredLocations(locations) }
                        },
                        onIncludeRemoteChange = { enabled ->
                            scope.launch { container.preferences.setIncludeRemote(enabled) }
                        },
                        onExpandNearbyChange = { enabled ->
                            scope.launch { container.preferences.setExpandNearbyCities(enabled) }
                        },
                        onAutoScanChange = { enabled ->
                            scope.launch {
                                container.preferences.setAutoScanEnabled(enabled)
                                JobScanWorker.ensurePeriodicScan(context, container.preferences)
                            }
                        },
                        onDailyCapChange = { cap ->
                            scope.launch { container.preferences.setDailyEmailCap(cap) }
                        },
                        onTargetRolesChange = { roles ->
                            scope.launch { container.preferences.setTargetRoles(roles) }
                        },
                        onOpenApiKeys = { showApiKeysSheet = true },
                        onEditAutofillProfile = { showOnboardingEditor = true },
                        onOpenPortalLogins = { showPortalLoginsScreen = true },
                        onOpenPortalLogin = { portal ->
                            activePortalLogin = portal to null
                        },
                        onUploadResume = {
                            pdfPickerLauncher.launch(arrayOf("application/pdf"))
                        },
                        onConnectOrDisconnectGmail = {
                            if (keyVaultStatus.gmailConnected) {
                                container.gmailAuthManager.signOut()
                                showToast("Gmail disconnected")
                            } else {
                                gmailSignInLauncher.launch(container.gmailAuthManager.getSignInIntent())
                            }
                        },
                        onCopySha1Feedback = {
                            showToast("SHA-1 fingerprint copied")
                        }
                    )
                }
            }

            FloatingBottomBar(
                selectedTab = selectedTab,
                applicationsBadgeCount = activeApplicationsBadge,
                onTabSelected = { selectedTab = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (selectedTab == AppTab.HOME) 148.dp else 88.dp, start = 16.dp, end = 16.dp)
            )
        }

        // Sheets & Dialogs
        previewItem?.let { item ->
            TailoredPdfSheet(
                item = item,
                isSendingEmail = sendingApplicationId == item.application?.id,
                onDismiss = { previewItem = null },
                onSendViaGmail = { sendApplication(item) },
                onOpenSmartApply = {
                    previewItem = null
                    smartApplyItem = item
                }
            )
        }

        smartApplyItem?.let { item ->
            val job = item.job
            SmartApplySheet(
                job = job,
                existingApplication = item.application,
                applicantProfile = settings.applicantProfile,
                resumeProfileData = resumeProfileData,
                userDisplayName = realUserName,
                userEmail = realUserEmail,
                isSendingEmail = sendingApplicationId == item.application?.id,
                onDismiss = { smartApplyItem = null },
                onEnsureTailored = { targetJob ->
                    container.tailoringPipeline.ensureTailoredApplication(targetJob, settings.applicantProfile)
                },
                onBuildAutofill = { fields ->
                    val profile = container.repository.getParsedResumeProfile()
                    if (profile == null) {
                        Result.failure(IllegalStateException("Upload your Master Resume PDF in Profile first."))
                    } else {
                        container.aiRouter.buildAutofillValues(
                            fieldsSummary = fields.joinToString(", "),
                            masterResume = profile,
                            job = job
                        )
                    }
                },
                onFindContacts = { targetJob ->
                    container.referralFinder.findContacts(
                        company = targetJob.company,
                        roleHint = targetJob.title,
                        jobContactEmail = targetJob.contactEmail,
                        jobContactName = targetJob.contactName,
                        jobDescription = targetJob.description,
                        jobUrl = targetJob.url,
                        candidateName = settings.applicantProfile.fullName.ifBlank { resumeProfile?.fullName.orEmpty() }
                    )
                },
                aiRouter = container.aiRouter,
                json = container.json,
                onSendViaGmailApi = { updatedApp ->
                    sendingApplicationId = updatedApp.id
                    scope.launch {
                        container.repository.upsertApplication(updatedApp)
                        container.gmailSender.sendApplicationEmail(updatedApp)
                            .onSuccess {
                                smartApplyItem = null
                                showToast("Application sent via Gmail API")
                            }
                            .onFailure { err ->
                                showToast(err.message ?: "Failed to send email")
                            }
                        sendingApplicationId = null
                    }
                },
                onOpenInGmailApp = { to, subject, body, pdfFile ->
                    EmailIntentHelper.openInEmailApp(context, to, subject, body, pdfFile)
                        .onFailure { err -> showToast(err.message ?: "No email app found") }
                },
                onStatusMessage = showToast
            )
        }

        referralFinderJob?.let { job ->
            ReferralFinderSheet(
                job = job,
                onDismiss = { referralFinderJob = null },
                onSearch = { company, roleHint, contactEmail, contactName ->
                    container.referralFinder.findContacts(
                        company = company,
                        roleHint = roleHint,
                        jobContactEmail = contactEmail,
                        jobContactName = contactName,
                        jobDescription = job.description,
                        jobUrl = job.url,
                        candidateName = settings.applicantProfile.fullName.ifBlank { resumeProfile?.fullName.orEmpty() }
                    )
                },
                onOpenLinkedInAuthenticated = { url ->
                    referralFinderJob = null
                    showToast("DM copied — sign in or message on LinkedIn")
                    activePortalLogin = PortalType.LINKEDIN to url
                },
                onSelectCandidate = { candidate ->
                    referralFinderJob = null
                    scope.launch {
                        val (draftSubject, draftBody) = EmailDraftBuilder.buildReferralEmail(
                            company = candidate.company.ifBlank { job.company },
                            role = job.title,
                            personName = candidate.name,
                            resume = resumeProfileData,
                            fallbackName = realUserName
                        )
                        val newRef = ReferralEntity(
                            jobId = job.id,
                            personName = candidate.name,
                            company = candidate.company.ifBlank { job.company },
                            role = job.title,
                            contactEmail = candidate.email,
                            linkedInUrl = candidate.linkedInUrl,
                            draftSubject = draftSubject,
                            draftMessage = draftBody,
                            status = ReferralStatus.PENDING.name,
                            createdAt = System.currentTimeMillis()
                        )
                        val id = container.repository.upsertReferral(newRef)
                        reviewReferral = newRef.copy(id = id)
                    }
                }
            )
        }

        reviewReferral?.let { referral ->
            ReferralReviewSheet(
                referral = referral,
                isSending = sendingReferralId == referral.id,
                onDismissSheet = { reviewReferral = null },
                onApprove = { subject, message ->
                    scope.launch {
                        val updated = referral.copy(
                            draftSubject = subject,
                            draftMessage = message,
                            status = ReferralStatus.APPROVED.name
                        )
                        container.repository.upsertReferral(updated)
                        reviewReferral = updated
                        showToast("Referral approved — ready to send")
                    }
                },
                onSendApproved = { approvedRef ->
                    sendingReferralId = approvedRef.id
                    scope.launch {
                        container.gmailSender.sendApprovedReferral(approvedRef)
                            .onSuccess {
                                reviewReferral = null
                                showToast("Referral sent via Gmail")
                            }
                            .onFailure { err ->
                                showToast(err.message ?: "Could not send referral")
                            }
                        sendingReferralId = null
                    }
                },
                onOpenInGmailApp = { subject, message ->
                    EmailIntentHelper.openInEmailApp(
                        context = context,
                        to = referral.contactEmail,
                        subject = subject,
                        body = message,
                        pdfFile = null
                    ).onFailure { err -> showToast(err.message ?: "No email app found") }
                },
                onDismissReferral = {
                    scope.launch {
                        container.repository.dismissReferral(referral.id)
                        reviewReferral = null
                        showToast("Referral dismissed")
                    }
                }
            )
        }

        activePortalLogin?.let { (portal, customUrl) ->
            PortalLoginSheet(
                portal = portal,
                initialUrl = customUrl,
                isCurrentlyConnected = portal.name in settings.connectedPortals,
                onConnectionChanged = { connected ->
                    scope.launch {
                        container.preferences.setPortalConnected(portal.name, connected)
                    }
                },
                onDismiss = { detectedConnected ->
                    activePortalLogin = null
                    if (detectedConnected && portal.name !in settings.connectedPortals) {
                        scope.launch {
                            container.preferences.setPortalConnected(portal.name, true)
                        }
                    }
                }
            )
        }

        if (showApiKeysSheet) {
            ApiKeysSheet(
                keyVaultStatus = keyVaultStatus,
                currentPrimaryProvider = settings.primaryAiProvider,
                currentNvidiaModel = settings.nvidiaModel,
                currentGeminiModel = settings.geminiModel,
                currentAutoFallback = settings.aiAutoFallback,
                onDismiss = { showApiKeysSheet = false },
                onSaveKeys = { primaryProvider, nvidiaKey, nvidiaModel, geminiKey, geminiModel, autoFallback, serperKey, apolloKey, hunterKey ->
                    if (nvidiaKey.isNotBlank()) container.keyVault.nvidiaApiKey = nvidiaKey
                    if (geminiKey.isNotBlank()) container.keyVault.geminiApiKey = geminiKey
                    if (serperKey.isNotBlank()) container.keyVault.serperApiKey = serperKey
                    if (apolloKey.isNotBlank()) container.keyVault.apolloApiKey = apolloKey
                    if (hunterKey.isNotBlank()) container.keyVault.hunterApiKey = hunterKey
                    container.aiRouter.primaryProvider = primaryProvider
                    container.aiRouter.autoFallback = autoFallback
                    container.nvidiaClient.setModel(nvidiaModel)
                    container.geminiClient.setModel(geminiModel)
                    scope.launch {
                        container.preferences.setPrimaryAiProvider(primaryProvider)
                        container.preferences.setNvidiaModel(nvidiaModel)
                        container.preferences.setGeminiModel(geminiModel)
                        container.preferences.setAiAutoFallback(autoFallback)
                    }
                    showApiKeysSheet = false
                    showToast("AI provider (${primaryProvider.label}) & keys saved")
                },
                onTestProviderKey = { provider, keyOverride, model ->
                    val target = container.aiRouter.getProvider(provider)
                    val previousModel = target.activeModel
                    val previousNvidia = container.keyVault.nvidiaApiKey
                    val previousGemini = container.keyVault.geminiApiKey
                    try {
                        if (keyOverride.isNotBlank()) {
                            if (provider == AiProviderType.NVIDIA_NIM) container.keyVault.nvidiaApiKey = keyOverride
                            else container.keyVault.geminiApiKey = keyOverride
                        }
                        target.setModel(model)
                        target.testConnection()
                    } finally {
                        if (keyOverride.isNotBlank()) {
                            if (provider == AiProviderType.NVIDIA_NIM) container.keyVault.nvidiaApiKey = previousNvidia
                            else container.keyVault.geminiApiKey = previousGemini
                        }
                        target.setModel(previousModel)
                    }
                },
                onFetchLiveModels = { provider, keyOverride ->
                    val target = container.aiRouter.getProvider(provider)
                    val previousNvidia = container.keyVault.nvidiaApiKey
                    val previousGemini = container.keyVault.geminiApiKey
                    try {
                        if (keyOverride.isNotBlank()) {
                            if (provider == AiProviderType.NVIDIA_NIM) container.keyVault.nvidiaApiKey = keyOverride
                            else container.keyVault.geminiApiKey = keyOverride
                        }
                        target.fetchAvailableModels()
                    } finally {
                        if (keyOverride.isNotBlank()) {
                            if (provider == AiProviderType.NVIDIA_NIM) container.keyVault.nvidiaApiKey = previousNvidia
                            else container.keyVault.geminiApiKey = previousGemini
                        }
                    }
                },
                onClearKeys = {
                    container.keyVault.nvidiaApiKey = ""
                    container.keyVault.geminiApiKey = ""
                    container.keyVault.serperApiKey = ""
                    container.keyVault.apolloApiKey = ""
                    container.keyVault.hunterApiKey = ""
                    showApiKeysSheet = false
                    showToast("API keys cleared")
                }
            )
        }

        if (showPastePostSheet) {
            PastePostSheet(
                isParsing = isParsingPost,
                onDismiss = { showPastePostSheet = false },
                onParseAndSave = { rawText, tailorNow ->
                    isParsingPost = true
                    scope.launch {
                        runCatching { container.repository.parseAndSaveManualPost(rawText) }
                            .onSuccess { savedJob ->
                                showPastePostSheet = false
                                showToast("Saved: ${savedJob.title}")
                                if (tailorNow) {
                                    startTailoring(savedJob)
                                }
                            }
                            .onFailure { err ->
                                showToast(err.message ?: "Failed to parse post")
                            }
                        isParsingPost = false
                    }
                }
            )
        }

        if (showFilterSheet) {
            FilterSheet(
                settings = settings,
                filterState = filterState,
                onDismiss = { showFilterSheet = false },
                onApply = { country, preferredLocations, includeRemote, expandNearby, paidOnly, minStipendMonthlyInr, customDomains, enabledSources, newFilterState ->
                    filterState = newFilterState
                    scope.launch {
                        container.preferences.setCountry(country)
                        container.preferences.setPreferredLocations(preferredLocations)
                        container.preferences.setIncludeRemote(includeRemote)
                        container.preferences.setExpandNearbyCities(expandNearby)
                        container.preferences.setPaidOnly(paidOnly)
                        container.preferences.setMinStipendMonthlyInr(minStipendMonthlyInr)
                        container.preferences.setCustomDomains(customDomains)
                        container.preferences.setEnabledSources(enabledSources)
                        container.preferences.setSelectedJobTypes(newFilterState.selectedJobTypes)
                        container.preferences.setSelectedSeniorities(newFilterState.selectedSeniorities)
                        showFilterSheet = false
                    }
                }
            )
        }

        if (showAssistantSheet) {
            AssistantSheet(
                messages = chatMessages,
                jobCount = jobsWithApps.size,
                isSending = isSendingChat,
                onDismiss = { showAssistantSheet = false },
                onSend = sendAssistantMessage,
                onClearHistory = {
                    scope.launch {
                        container.repository.clearChatHistory()
                    }
                }
            )
        }
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull().orEmpty().ifBlank { "Master_Resume.pdf" }
}
