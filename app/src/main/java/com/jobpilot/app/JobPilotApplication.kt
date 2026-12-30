package com.jobpilot.app

import android.app.Application
import android.util.Log
import com.jobpilot.app.core.AppContainer
import com.jobpilot.app.data.work.GmailReplyTracker
import com.jobpilot.app.data.work.JobScanWorker
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class JobPilotApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        installCrashHandler()
        runCatching { PDFBoxResourceLoader.init(applicationContext) }
            .onFailure { err ->
                Log.w("JobPilotStartup", "PDFBox init failed: ${err.message}")
            }
        container = AppContainer(this)
        JobScanWorker.ensurePeriodicScan(this, container.preferences)
        appScope.launch {
            runCatching { container.database }
                .onFailure { err ->
                    Log.w("JobPilotStartup", "Database pre-warm failed: ${err.message}")
                }
            runCatching { container.keyVault }
                .onFailure { err ->
                    Log.w("JobPilotStartup", "KeyVault pre-warm failed: ${err.message}")
                }
            runCatching { GmailReplyTracker.schedulePeriodic(this@JobPilotApplication) }
                .onFailure { err ->
                    Log.w("JobPilotStartup", "Gmail reply tracker schedule failed: ${err.message}")
                }
            runCatching {
                val purgedJobs = container.repository.purgeInvalidSearchJobs()
                val purgedEmails = container.repository.purgeJobBoardEmails()
                Log.i(
                    "JobPilotStartup",
                    "Startup purge: removed $purgedJobs invalid/placeholder/closed job(s), cleared $purgedEmails blocked portal email(s)"
                )
            }.onFailure { err ->
                Log.w("JobPilotStartup", "Startup purge failed: ${err.message}")
            }
        }
    }

    private fun installCrashHandler() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                Log.e(
                    "JobPilotCrash",
                    "Uncaught exception on thread '${thread.name}': ${throwable.message}\n${Log.getStackTraceString(throwable)}",
                    throwable
                )
            } catch (_: Throwable) {
                // Keep crash logging non-fatal and always delegate to the previous handler.
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
