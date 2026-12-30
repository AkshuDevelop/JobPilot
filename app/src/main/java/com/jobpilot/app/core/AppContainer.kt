package com.jobpilot.app.core

import android.content.Context
import com.jobpilot.app.automation.AiRouter
import com.jobpilot.app.automation.AiTaskProfile
import com.jobpilot.app.automation.AtsPdfBuilder
import com.jobpilot.app.automation.GeminiClient
import com.jobpilot.app.automation.GmailAuthManager
import com.jobpilot.app.automation.GmailSender
import com.jobpilot.app.automation.KeywordBenchmarker
import com.jobpilot.app.automation.NvidiaNimClient
import com.jobpilot.app.automation.PortalCrawler
import com.jobpilot.app.automation.ReferralFinder
import com.jobpilot.app.automation.ResumeParser
import com.jobpilot.app.automation.TailoringPipeline
import com.jobpilot.app.data.db.JobPilotDatabase
import com.jobpilot.app.data.network.FeedScanner
import com.jobpilot.app.data.network.ManualPostParser
import com.jobpilot.app.data.network.SerperClient
import com.jobpilot.app.data.prefs.AppPreferences
import com.jobpilot.app.data.repo.JobPilotRepository
import com.jobpilot.app.data.security.SecureKeyVault
import com.jobpilot.app.data.work.PreGenerationWorker
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        prettyPrint = false
        explicitNulls = false
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
        .apply {
            runCatching {
                val cacheDir = File(appContext.cacheDir, "http_cache")
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs()
                }
                Cache(cacheDir, HTTP_CACHE_SIZE_BYTES)
            }.getOrNull()?.let { httpCache ->
                cache(httpCache)
            }
        }
        .build()

    val database: JobPilotDatabase by lazy {
        JobPilotDatabase.create(appContext)
    }

    val keyVault: SecureKeyVault by lazy {
        SecureKeyVault(appContext)
    }

    val preferences: AppPreferences = AppPreferences(appContext)

    val serperClient: SerperClient by lazy {
        SerperClient(httpClient, json)
    }

    val feedScanner: FeedScanner by lazy {
        FeedScanner(httpClient)
    }

    val manualPostParser: ManualPostParser = ManualPostParser()

    val repository: JobPilotRepository by lazy {
        JobPilotRepository(
            database = database,
            keyVault = keyVault,
            preferences = preferences,
            serperClient = serperClient,
            feedScanner = feedScanner,
            manualPostParser = manualPostParser,
            json = json
        ).apply {
            onQualifyingJobsDiscovered = { jobs ->
                val ids = jobs.take(3).map { it.id }.filter { it > 0L }
                if (ids.isNotEmpty()) {
                    PreGenerationWorker.enqueue(appContext, ids)
                }
            }
            portalCrawlRunner = { portals, settings, resumeKeywords ->
                portalCrawler.crawlPortals(portals, settings, resumeKeywords)
            }
            renderedJdFetcher = { url ->
                portalCrawler.fetchRenderedJdText(url)
            }
            batchScoreLlm = { systemPrompt, userPrompt ->
                if (keyVault.hasNvidiaKey() || keyVault.hasGeminiKey()) {
                    aiRouter.generateJsonCompletion(systemPrompt, userPrompt, AiTaskProfile.STRUCTURED_FAST)
                } else {
                    Result.failure(IllegalStateException("No AI key configured"))
                }
            }
        }
    }

    val geminiClient: GeminiClient by lazy {
        GeminiClient(
            context = appContext,
            httpClient = httpClient,
            json = json,
            keyVault = keyVault
        )
    }

    val nvidiaClient: NvidiaNimClient by lazy {
        NvidiaNimClient(
            context = appContext,
            httpClient = httpClient,
            json = json,
            keyVault = keyVault
        )
    }

    val aiRouter: AiRouter by lazy {
        AiRouter(
            geminiClient = geminiClient,
            nvidiaClient = nvidiaClient,
            keyVault = keyVault
        )
    }

    val resumeParser: ResumeParser by lazy {
        ResumeParser(
            context = appContext,
            geminiClient = geminiClient,
            json = json
        ).apply {
            aiProviderOverride = aiRouter
        }
    }

    val keywordBenchmarker: KeywordBenchmarker by lazy {
        KeywordBenchmarker(
            repository = repository,
            serperClient = serperClient,
            keyVault = keyVault
        )
    }

    val atsPdfBuilder: AtsPdfBuilder by lazy {
        AtsPdfBuilder(context = appContext)
    }

    val tailoringPipeline: TailoringPipeline by lazy {
        TailoringPipeline(
            repository = repository,
            geminiClient = geminiClient,
            keywordBenchmarker = keywordBenchmarker,
            atsPdfBuilder = atsPdfBuilder,
            json = json,
            aiRouter = aiRouter
        )
    }

    val portalCrawler: PortalCrawler by lazy {
        PortalCrawler(context = appContext)
    }

    init {
        PreGenerationWorker.preGenRunner = { _, jobId ->
            val job = repository.getJobById(jobId)
            val profile = repository.resumeProfile.firstOrNull()
            val settings = preferences.settings.firstOrNull()
            val hasAiKey = keyVault.hasNvidiaKey() || keyVault.hasGeminiKey()
            if (job != null && profile != null && hasAiKey && settings != null) {
                aiRouter.primaryProvider = settings.primaryAiProvider
                aiRouter.autoFallback = settings.aiAutoFallback
                nvidiaClient.setModel(settings.nvidiaModel)
                geminiClient.setModel(settings.geminiModel)
                tailoringPipeline.ensureTailoredApplication(job, settings.applicantProfile)
            }
        }
    }

    val gmailAuthManager: GmailAuthManager by lazy {
        GmailAuthManager(
            context = appContext,
            keyVault = keyVault
        )
    }

    val gmailSender: GmailSender by lazy {
        GmailSender(
            httpClient = httpClient,
            repository = repository,
            gmailAuthManager = gmailAuthManager,
            json = json
        )
    }

    val referralFinder: ReferralFinder by lazy {
        ReferralFinder(
            httpClient = httpClient,
            serperClient = serperClient,
            keyVault = keyVault,
            json = json
        )
    }

    companion object {
        private const val HTTP_CACHE_SIZE_BYTES = 10L * 1024L * 1024L
    }
}
