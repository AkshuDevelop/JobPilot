package com.jobpilot.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jobpilot.ui.applications.ApplicationsScreen
import com.jobpilot.ui.applications.ApplicationsViewModel
import com.jobpilot.ui.components.BottomBar
import com.jobpilot.ui.components.DockLayer
import com.jobpilot.ui.components.FloatingBottomBar
import com.jobpilot.ui.components.NavTab
import com.jobpilot.ui.home.HomeScreen
import com.jobpilot.ui.home.HomeViewModel
import com.jobpilot.ui.profile.ProfileScreen
import com.jobpilot.ui.profile.ProfileViewModel
import com.jobpilot.ui.referrals.ReferralsScreen
import com.jobpilot.ui.referrals.ReferralsViewModel
import com.jobpilot.ui.theme.JobPilotAnimation
import com.jobpilot.ui.theme.JobPilotColors
import com.jobpilot.ui.theme.JobPilotTheme
import com.jobpilot.ui.theme.LocalJobPilotColors
import com.jobpilot.ui.theme.isSystemDarkTheme

// ============================================================================
// MAIN NAVIGATION HOST — 4-Tab Structure with Floating Bottom Bar
// ============================================================================

@Composable
fun JobPilotNavHost(
    modifier: Modifier = Modifier
) {
    val colors = LocalJobPilotColors.current
    val isSystemDark = isSystemDarkTheme()

    var selectedTab by remember { mutableStateOf(NavTab.HOME) }
    var applicationsBadgeCount by remember { mutableStateOf(3) } // From ViewModel

    // ViewModels
    val homeViewModel: HomeViewModel = viewModel()
    val applicationsViewModel: ApplicationsViewModel = viewModel()
    val referralsViewModel: ReferralsViewModel = viewModel()
    val profileViewModel: ProfileViewModel = viewModel()

    // Update badge from ApplicationsViewModel (in real app, observe from StateFlow)
    // applicationsBadgeCount = applicationsViewModel.readyApplications.value.size

    JobPilotTheme(darkTheme = false) { // Theme handled by AppearanceViewModel in real app
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Main Content — Tab Screens
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(0.dp)
                ) {
                    when (selectedTab) {
                        NavTab.HOME -> HomeScreen(
                            viewModel = homeViewModel,
                            onTabSelected = { selectedTab = it },
                            selectedTab = selectedTab,
                            applicationsBadgeCount = applicationsBadgeCount
                        )
                        NavTab.APPLICATIONS -> ApplicationsScreen(
                            viewModel = applicationsViewModel,
                            onTabSelected = { selectedTab = it },
                            selectedTab = selectedTab,
                            applicationsBadgeCount = applicationsBadgeCount
                        )
                        NavTab.REFERRALS -> ReferralsScreen(
                            viewModel = referralsViewModel,
                            onTabSelected = { selectedTab = it },
                            selectedTab = selectedTab,
                            applicationsBadgeCount = applicationsBadgeCount
                        )
                        NavTab.PROFILE -> ProfileScreen(
                            viewModel = profileViewModel,
                            onTabSelected = { selectedTab = it },
                            selectedTab = selectedTab,
                            applicationsBadgeCount = applicationsBadgeCount
                        )
                    }
                }

                // Floating Bottom Bar (Dock Layer)
                DockLayer(
                    content = { /* Content rendered above */ },
                    bottomBar = {
                        FloatingBottomBar(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            applicationsBadgeCount = applicationsBadgeCount
                        )
                    }
                )
            }
        }
    }
}

// ============================================================================
// PREVIEW
// ============================================================================

// @Preview removed to avoid kapt annotation processing issues
// @Composable
// @Preview(showBackground = true, showSystemUi = true)
// fun JobPilotNavHostPreview() {
//     JobPilotNavHost()
// }