package com.jobpilot.ui.referrals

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
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mail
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
import com.jobpilot.data.db.entities.ReferralEntity
import com.jobpilot.ui.components.StatusBar
import com.jobpilot.ui.theme.JobPilotColors
import com.jobpilot.ui.theme.JobPilotShapes
import com.jobpilot.ui.theme.LocalJobPilotColors
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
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
fun ReferralsScreen(
    viewModel: ReferralsViewModel = viewModel(),
    onNavigateToHome: () -> Unit,
    onNavigateToApplications: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val referralsByStatus by viewModel.referralsByStatus.collectAsStateWithLifecycle(
        mapOf(
            ReferralEntity.STATUS_READY to emptyList(),
            ReferralEntity.STATUS_PROGRESS to emptyList(),
            ReferralEntity.STATUS_SENT to emptyList(),
            ReferralEntity.STATUS_REPLIED to emptyList(),
            ReferralEntity.STATUS_DECLINED to emptyList()
        )
    )
    val colors = LocalJobPilotColors.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Status Bar
        StatusBar()

        // Add Referral Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            androidx.compose.material3.FilledButton(
                onClick = { /* Show add referral bottom sheet */ },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(999.dp),
                colors = androidx.compose.material3.ButtonDefaults.filledButtonColors(
                    containerColor = colors.inkCta,
                    contentColor = colors.inkCtaText
                )
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.width(8.dp))
                    Text(
                        text = "Add Referral",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Referrals List by Status
        Box(modifier = Modifier.fillMaxSize().padding(bottom = 100.dp)) {
            val hasAnyReferrals = referralsByStatus.values.any { it.isNotEmpty() }
            
            if (!hasAnyReferrals) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mail,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(16.dp))
                        Text(
                            text = "No referrals yet",
                            color = colors.textSecondary,
                            fontSize = 16.sp
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(8.dp))
                        Text(
                            text = "Tap + to add a referral request",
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
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 100.dp)
                ) {
                    items(ReferralEntity.STATUS_READY, ReferralEntity.STATUS_PROGRESS, ReferralEntity.STATUS_SENT, 
                          ReferralEntity.STATUS_REPLIED, ReferralEntity.STATUS_DECLINED) { status ->
                        val referrals = referralsByStatus[status] ?: emptyList()
                        if (referrals.isNotEmpty()) {
                            ReferralStatusSection(
                                status = status,
                                referrals = referrals,
                                onSendClick = { referral -> viewModel.sendReferral(referral.id!!) },
                                onEditClick = { referral -> /* Handle edit */ },
                                onDeleteClick = { referral -> viewModel.deleteReferral(referral.id!!) },
                                onStatusChange = { referral, newStatus -> viewModel.updateReferralStatus(referral.id!!, newStatus) }
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReferralStatusSection(
    status: String,
    referrals: List<ReferralEntity>,
    onSendClick: (ReferralEntity) -> Unit,
    onEditClick: (ReferralEntity) -> Unit,
    onDeleteClick: (ReferralEntity) -> Unit,
    onStatusChange: (ReferralEntity, String) -> Unit,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        // Section Header
        Text(
            text = status.uppercase(),
            color = colors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(8.dp))

        // Referral Cards
        referrals.forEach { referral ->
            ReferralCard(
                referral = referral,
                onSendClick = { onSendClick(referral) },
                onEditClick = { onEditClick(referral) },
                onDeleteClick = { onDeleteClick(referral) },
                onStatusChange = { newStatus -> onStatusChange(referral, newStatus) }
            )
        }
    }
}

@Composable
fun ReferralCard(
    referral: ReferralEntity,
    onSendClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onStatusChange: (String) -> Unit,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = JobPilotShapes.medium,
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = colors.surfaceContainerLow,
            contentColor = colors.textPrimary
        ),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(
            defaultElevation = 2.dp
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
                        text = "${referral.name} (${referral.initials})",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${referral.role} at ${referral.company}",
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                    if (referral.`when`.isNotBlank()) {
                        Text(
                            text = "📅 ${referral.`when`}",
                            color = colors.textMuted,
                            fontSize = 11.sp
                        )
                    }
                }
                
                // Status badge
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .background(
                            color = getStatusColor(referral.status, colors),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = referral.status.uppercase(),
                        color = colors.inkCtaText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Body preview
            if (referral.body.isNotBlank()) {
                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(8.dp))
                Text(
                    text = referral.body,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.overflow.TextOverflow.Ellipsis
                )
            }

            // Actions
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (referral.status == ReferralEntity.STATUS_READY) {
                    androidx.compose.material3.FilledButton(
                        onClick = onSendClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(999.dp),
                        colors = androidx.compose.material3.ButtonDefaults.filledButtonColors(
                            containerColor = colors.accentEmerald,
                            contentColor = colors.onSecondary
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.width(4.dp))
                            Text("Send", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        }
                    }
                } else {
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
                }

                // Status change dropdown (simplified as buttons)
                androidx.compose.material3.OutlinedButton(
                    onClick = { 
                        val nextStatus = when (referral.status) {
                            ReferralEntity.STATUS_READY -> ReferralEntity.STATUS_PROGRESS
                            ReferralEntity.STATUS_PROGRESS -> ReferralEntity.STATUS_SENT
                            ReferralEntity.STATUS_SENT -> ReferralEntity.STATUS_REPLIED
                            ReferralEntity.STATUS_REPLIED -> ReferralEntity.STATUS_DECLINED
                            else -> ReferralEntity.STATUS_READY
                        }
                        onStatusChange(nextStatus)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(999.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.accentAmber,
                        borderColor = colors.accentAmber
                    )
                ) {
                    Text(
                        text = when (referral.status) {
                            ReferralEntity.STATUS_READY -> "In Progress"
                            ReferralEntity.STATUS_PROGRESS -> "Mark Sent"
                            ReferralEntity.STATUS_SENT -> "Mark Replied"
                            ReferralEntity.STATUS_REPLIED -> "Mark Declined"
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

private fun getStatusColor(status: String, colors: JobPilotColors): Color {
    return when (status) {
        ReferralEntity.STATUS_READY -> colors.accentAmber
        ReferralEntity.STATUS_PROGRESS -> colors.tertiary
        ReferralEntity.STATUS_SENT -> colors.accentEmerald
        ReferralEntity.STATUS_REPLIED -> colors.accentEmerald
        ReferralEntity.STATUS_DECLINED -> colors.error
        else -> colors.textMuted
    }
}