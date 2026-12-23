package com.jobpilot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.jobpilot.ui.JobPilotNavHost
import com.jobpilot.ui.theme.AppearanceMode
import com.jobpilot.ui.theme.JobPilotTheme
import com.jobpilot.ui.theme.isSystemDarkTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Application defaults
        (application as JobPilotApplication).initializeDefaults()

        // Edge-to-edge setup
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val insetsController = WindowInsetsControllerCompat(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = false
        insetsController.isAppearanceLightNavigationBars = false

        setContent {
            MaterialTheme {
                Surface(
                    modifier = androidx.compose.ui.Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    // Observe appearance mode and apply theme
                    val isSystemDark = isSystemDarkTheme()
                    val isDark = false // Default to light mode for now

                    JobPilotTheme(darkTheme = isDark) {
                        JobPilotNavHost()
                    }
                }
            }
        }
    }
}