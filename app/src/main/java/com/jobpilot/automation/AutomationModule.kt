package com.jobpilot.automation

import android.app.Activity
import android.content.Context
import com.jobpilot.automation.benchmarker.KeywordBenchmarker
import com.jobpilot.automation.gemini.GeminiClient
import com.jobpilot.automation.gmail.GmailOAuthManager
import com.jobpilot.automation.pdf.PdfBuilder
import com.jobpilot.automation.tailor.ResumeTailorEngine
import com.jobpilot.automation.webview.SmartApplyWebView
import com.jobpilot.data.db.AppDatabase
import com.jobpilot.data.repository.KeywordBenchmarkRepository
import com.jobpilot.data.repository.ResumeProfileRepository
import com.jobpilot.data.db.dao.KeywordBenchmarkCacheDao

class AutomationModule(private val context: Context) {
    
    private val appDatabase = AppDatabase.getInstance(context)
    private val keywordBenchmarkRepository = KeywordBenchmarkRepository(appDatabase)
    private val resumeProfileRepository = ResumeProfileRepository(appDatabase)
    
    private val geminiClient = GeminiClient(context)
    private val pdfBuilder = PdfBuilder(context)
    private val keywordBenchmarker = KeywordBenchmarker(context, KeywordBenchmarkCacheDaoImpl(keywordBenchmarkRepository))
    private val resumeTailorEngine = ResumeTailorEngine(context, keywordBenchmarker, geminiClient, pdfBuilder)
    
    fun getGeminiClient(): GeminiClient = geminiClient
    fun getPdfBuilder(): PdfBuilder = pdfBuilder
    fun getKeywordBenchmarker(): KeywordBenchmarker = keywordBenchmarker
    fun getResumeTailorEngine(): ResumeTailorEngine = resumeTailorEngine
    fun getResumeProfileRepository(): ResumeProfileRepository = resumeProfileRepository
    fun getKeywordBenchmarkRepository(): KeywordBenchmarkRepository = keywordBenchmarkRepository
    
    fun createGmailOAuthManager(activity: Activity): GmailOAuthManager {
        return GmailOAuthManager(context, activity)
    }
    
    fun createSmartApplyWebView(activity: Activity, webView: android.webkit.WebView, resumeProfile: com.jobpilot.data.db.entities.ResumeProfileEntity): SmartApplyWebView {
        return SmartApplyWebView(context, activity, webView, geminiClient, resumeProfile)
    }
    
    private class KeywordBenchmarkCacheDaoImpl(
        private val repository: KeywordBenchmarkRepository
    ) : KeywordBenchmarkCacheDao {
        override suspend fun getByKey(key: String) = repository.getByKey(key)
        
        override suspend fun insert(entity: com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity) = repository.insert(entity)
    }
}