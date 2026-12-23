package com.jobpilot.ui.applications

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
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jobpilot.data.db.entities.ApplicationEntity
import com.jobpilot.ui.components.StatusBar
import com.jobpilot.ui.theme.JobPilotColors
import com.jobpilot.ui.theme.JobPilotShapes
import com.jobpilot.ui.theme.LocalJobPilotColors
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
fun ApplicationsScreen(
    viewModel: ApplicationsViewModel = viewModel(),
    onNavigateToHome: () -> Unit,
    onNavigateToReferrals: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val selectedSegment by viewModel.selectedSegment.collectAsStateWithLifecycle(ApplicationEntity.SEGMENT_READY)
    val readyApplications by viewModel.readyApplications.collectAsStateWithLifecycle(emptyList())
    val progressApplications by viewModel.progressApplications.collectAsStateWithLifecycle(emptyList())
    val sentApplications by viewModel.sentApplications.collectAsStateWithLifecycle(emptyList())
    val colors = LocalJobPilotColors.current

    val currentApplications = when (selectedSegment) {
        ApplicationEntity.SEGMENT_READY -> readyApplications
        ApplicationEntity.SEGMENT_PROGRESS -> progressApplications
        ApplicationEntity.SEGMENT_SENT -> sentApplications
        else -> readyApplications
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Status Bar
        StatusBar()

        // Segment Tabs
        SegmentTabs(
            selectedSegment = selectedSegment,
            onSegmentSelected = { viewModel.setSelectedSegment(it) },
            readyCount = readyApplications.size,
            progressCount = progressApplications.size,
            sentCount = sentApplications.size
        )

        // Applications List
        Box(modifier = Modifier.fillMaxSize().padding(bottom = 100.dp)) {
            if (currentApplications.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(16.dp))
                        Text(
                            text = "No applications in ${selectedSegment.lowercase()}",
                            color = colors.textSecondary,
                            fontSize = 16.sp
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
                    items(currentApplications) { appWithJob ->
                        ApplicationCard(
                            application = appWithJob.application,
                            job = appWithJob.job,
                            onEditClick = { /* Handle edit */ },
                            onDeleteClick = { viewModel.deleteApplication(appWithJob.application.id!!) },
                            onMoveClick = { newSegment -> viewModel.moveApplication(appWithJob.application.id!!, newSegment) }
                        )
                    }
                }
            }
        }

        // Send All Button (only for ready segment)
        if (selectedSegment == ApplicationEntity.SEGMENT_READY && readyApplications.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .align(Alignment.BottomCenter)
            ) {
                androidx.compose.material3.FilledButton(
                    onClick = { viewModel.sendAllInSelectedSegment() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(999.dp),
                    colors = androidx.compose.material3.ButtonDefaults.filledButtonColors(
                        containerColor = colors.inkCta,
                        contentColor = colors.inkCtaText
                    )
                ) {
                    Text(
                        text = "Send All (${readyApplications.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SegmentTabs(
    selectedSegment: String,
    onSegmentSelected: (String) -> Unit,
    readyCount: Int,
    progressCount: Int,
    sentCount: Int,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    val segments = listOf(
        ApplicationEntity.SEGMENT_READY to readyCount,
        ApplicationEntity.SEGMENT_PROGRESS to progressCount,
        ApplicationEntity.SEGMENT_SENT to sentCount
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        segments.forEach { (segment, count) ->
            val isSelected = segment == selectedSegment
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .background(
                        color = if (isSelected) colors.inkCta else colors.surfaceContainerLow,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .onClick { onSegmentSelected(segment) },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = segment.uppercase(),
                        color = if (isSelected) colors.inkCtaText else colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .height(18.dp)
                                .padding(horizontal = 6.dp)
                                .background(
                                    color = if (isSelected) colors.inkCtaText.copy(alpha = 0.2f) else colors.inkCta,
                                    shape = RoundedCornerShape(999.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = count.toString(),
                                color = if (isSelected) colors.inkCtaText else colors.inkCtaText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ApplicationCard(
    application: ApplicationEntity,
    job: com.jobpilot.data.db.entities.JobEntity?,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onMoveClick: (String) -> Unit,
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
                        text = job?.title ?: "Unknown Job",
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.overflow.TextOverflow.Ellipsis
                    )
                    job?.let {
                        Text(
                            text = "${it.company} • ${it.city}",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
                
                // Segment badge
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .background(
                            color = getSegmentColor(application.segment, colors),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = application.segment.uppercase(),
                        color = colors.inkCtaText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Subject preview
            if (application.subject.isNotBlank()) {
                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(8.dp))
                Text(
                    text = "Subject: ${application.subject}",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.overflow.TextOverflow.Ellipsis
                )
            }

            // Actions
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(999.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.textPrimary,
                        borderColor = colors.borderStrong
                    )
                ) {
                    Text("Edit", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                }

                // Move to next segment
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        val nextSegment = when (application.segment) {
                            ApplicationEntity.SEGMENT_READY -> ApplicationEntity.SEGMENT_PROGRESS
                            ApplicationEntity.SEGMENT_PROGRESS -> ApplicationEntity.SEGMENT_SENT
                            else -> ApplicationEntity.SEGMENT_READY
                        }
                        onMoveClick(nextSegment)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(999.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.accentEmerald,
                        borderColor = colors.accentEmerald
                    )
                ) {
                    Text(
                        text = when (application.segment) {
                            ApplicationEntity.SEGMENT_READY -> "Move to Progress"
                            ApplicationEntity.SEGMENT_PROGRESS -> "Mark Sent"
                            else -> "Reset"
                        },
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )
                }

                // Delete
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = colors.error,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

private fun getSegmentColor(segment: String, colors: JobPilotColors): Color {
    return when (segment) {
        ApplicationEntity.SEGMENT_READY -> colors.accentAmber
        ApplicationEntity.SEGMENT_PROGRESS -> colors.tertiary
        ApplicationEntity.SEGMENT_SENT -> colors.accentEmerald
        else -> colors.textMuted
    }
}