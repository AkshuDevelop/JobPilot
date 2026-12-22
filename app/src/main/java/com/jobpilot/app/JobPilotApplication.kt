package com.jobpilot.app

import android.app.Application
import com.jobpilot.app.core.AppContainer
import com.jobpilot.app.data.work.JobScanWorker

class JobPilotApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        JobScanWorker.ensurePeriodicScan(this, container.preferences)
    }
}
