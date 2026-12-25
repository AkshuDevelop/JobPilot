package com.jobpilot.app

import android.app.Application
import android.util.Log
import com.jobpilot.app.core.AppContainer
import com.jobpilot.app.data.work.JobScanWorker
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
        container = AppContainer(this)
        JobScanWorker.ensurePeriodicScan(this, container.preferences)
        appScope.launch {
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
}
