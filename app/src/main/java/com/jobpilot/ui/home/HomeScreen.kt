package com.jobpilot.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import com.jobpilot.ui.theme.AppearanceMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jobpilot.data.db.entities.JobEntity
import com.jobpilot.ui.components.ChatComposer
import com.jobpilot.ui.components.StatusBar
import com.jobpilot.ui.theme.JobPilotAnimation
import com.jobpilot.ui.theme.JobPilotColors
import com.jobpilot.ui.theme.JobPilotShapes
import com.jobpilot.ui.theme.LocalJobPilotColors
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onNavigateToApplications: () -> Unit,
    onNavigateToReferrals: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val jobs by viewModel.getFilteredJobs().collectAsStateWithLifecycle(emptyList())
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle(emptyList())
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle(false)
    val colors = LocalJobPilotColors.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Status Bar
        StatusBar(
            fluidPillText = if (isScanning) "Scanning…" else "Synced",
            isFluidActive = isScanning
        )

        // Job List
        Box(modifier = Modifier.fillMaxSize().padding(bottom = 120.dp)) {
            if (jobs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "No jobs found",
                            color = colors.textSecondary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(8.dp))
                        Text(
                            text = "Tap Scan to discover hidden roles",
                            color = colors.textMuted,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 100.dp)
                ) {
                    items(jobs) { job ->
                        JobCard(
                            job = job,
                            onSmartApplyClick = { viewModel.smartApply(job) },
                            onReferralClick = { /* Handle referral */ }
                        )
                    }
                }
            }
        }

        // Chat Composer
        ChatComposer(
            onScanClick = {
                viewModel.scanForJobs(
                    keywords = listOf("software engineer", "backend developer", "frontend developer"),
                    locations = listOf("remote", "San Francisco", "New York")
                )
            },
            onSendMessage = { message ->
                viewModel.sendChatMessage(message)
            }
        )
    }
}

@Composable
fun JobCard(
    job: JobEntity,
    onSmartApplyClick: () -> Unit,
    onReferralClick: () -> Unit,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = JobPilotShapes.large,
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = colors.surfaceContainerLow,
            contentColor = colors.textPrimary
        ),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = job.title,
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.overflow.TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${job.company} • ${job.city}",
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                }
                
                // Status badge
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .background(
                            color = getStatusColor(job.status, colors),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = job.status.uppercase(),
                        color = colors.inkCtaText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Details
            if (job.stipend.isNotBlank()) {
                Text(
                    text = "💰 ${job.stipend}",
                    color = colors.accentEmerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (job.type.isNotBlank()) {
                Text(
                    text = "📋 ${job.type}",
                    color = colors.textMuted,
                    fontSize = 12.sp
                )
            }

            if (job.matchNote.isNotBlank()) {
                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(8.dp))
                Text(
                    text = "🎯 ${job.matchNote}",
                    color = colors.accentAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (job.matchedProject.isNotBlank()) {
                Text(
                    text = "🔗 Matched: ${job.matchedProject}",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
            }

            // Actions
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onSmartApplyClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(999.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.inkCta,
                        borderColor = colors.inkCta
                    )
                ) {
                    Text("Smart Apply", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                }

                androidx.compose.material3.OutlinedButton(
                    onClick = onReferralClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(999.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.accentAmber,
                        borderColor = colors.accentAmber
                    )
                ) {
                    Text("Ask Referral", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                }
            }
        }
    }
}

private fun getStatusColor(status: String, colors: JobPilotColors): Color {
    return when (status) {
        "new" -> colors.accentEmerald
        "ready" -> colors.accentAmber
        "progress" -> colors.tertiary
        "sent" -> colors.accentEmerald
        "rejected" -> colors.error
        "archived" -> colors.textMuted
        else -> colors.textMuted
    }
}