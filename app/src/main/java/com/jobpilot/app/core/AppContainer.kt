package com.jobpilot.app.core

import android.content.Context
import com.jobpilot.app.automation.AtsPdfBuilder
import com.jobpilot.app.automation.GeminiClient
import com.jobpilot.app.automation.GmailAuthManager
import com.jobpilot.app.automation.GmailSender
import com.jobpilot.app.automation.KeywordBenchmarker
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
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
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
        .build()

    val database: JobPilotDatabase = JobPilotDatabase.create(appContext)
    val keyVault: SecureKeyVault = SecureKeyVault(appContext)
    val preferences: AppPreferences = AppPreferences(appContext)
    val serperClient: SerperClient = SerperClient(httpClient, json)
    val feedScanner: FeedScanner = FeedScanner(httpClient)
    val manualPostParser: ManualPostParser = ManualPostParser()

    val repository: JobPilotRepository = JobPilotRepository(
        database = database,
        keyVault = keyVault,
        preferences = preferences,
        serperClient = serperClient,
        feedScanner = feedScanner,
        manualPostParser = manualPostParser,
        json = json
    )

    val geminiClient: GeminiClient = GeminiClient(
        context = appContext,
        httpClient = httpClient,
        json = json,
        keyVault = keyVault
    )

    val resumeParser: ResumeParser = ResumeParser(
        context = appContext,
        geminiClient = geminiClient,
        json = json
    )

    val keywordBenchmarker: KeywordBenchmarker = KeywordBenchmarker(
        repository = repository,
        serperClient = serperClient,
        keyVault = keyVault
    )

    val atsPdfBuilder: AtsPdfBuilder = AtsPdfBuilder(context = appContext)

    val tailoringPipeline: TailoringPipeline = TailoringPipeline(
        repository = repository,
        geminiClient = geminiClient,
        keywordBenchmarker = keywordBenchmarker,
        atsPdfBuilder = atsPdfBuilder,
        json = json
    )

    val gmailAuthManager: GmailAuthManager = GmailAuthManager(
        context = appContext,
        keyVault = keyVault
    )

    val gmailSender: GmailSender = GmailSender(
        httpClient = httpClient,
        repository = repository,
        gmailAuthManager = gmailAuthManager,
        json = json
    )

    val referralFinder: ReferralFinder = ReferralFinder(
        httpClient = httpClient,
        serperClient = serperClient,
        keyVault = keyVault,
        json = json
    )
}
