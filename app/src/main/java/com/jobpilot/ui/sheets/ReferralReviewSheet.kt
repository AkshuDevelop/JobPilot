package com.jobpilot.ui.sheets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.jobpilot.ui.theme.JobPilotAnimation
import com.jobpilot.ui.theme.JobPilotColors
import com.jobpilot.ui.theme.JobPilotShapes
import com.jobpilot.ui.theme.LocalJobPilotColors
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardActions

// ============================================================================
// REFERRAL REVIEW SHEET — Editable email body, Send via Gmail API
// ============================================================================

data class ReferralDraft(
    val referralId: String,
    val referrerName: String,
    val referrerCompany: String,
    val targetCompany: String,
    val targetRole: String,
    val emailSubject: String,
    val emailBody: String,
    val status: ReferralDraftStatus = ReferralDraftStatus.DRAFT
)

enum class ReferralDraftStatus { DRAFT, EDITING, SENDING, SENT, FAILED }

@Composable
fun ReferralReviewSheet(
    draft: ReferralDraft,
    onSend: (String, String) -> Unit,  // subject, body
    onSaveDraft: (String, String) -> Unit,
    onDismiss: () -> Unit,
    isSending: Boolean = false,
    sendStatus: SendStatus = SendStatus.IDLE,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    var subject by remember { mutableStateOf(draft.emailSubject) }
    var body by remember { mutableStateOf(draft.emailBody) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 400.dp, max = 750.dp)
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .background(colors.surfaceContainerLowest, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .border(width = 1.dp, color = colors.borderStrong, shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .shadow(Shadow(
                ambient = Color.Transparent,
                spot = Color.Black.copy(alpha = 0.2f),
                blurRadius = 44.dp,
                offset = androidx.compose.ui.geometry.Offset(0f, -18f)
            )),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        color = colors.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Drag Handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.borderStrong, RoundedCornerShape(999.dp))
                )
            }

            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.accentEmeraldTint, RoundedCornerShape(999.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Mail, contentDescription = null, tint = colors.accentEmerald, modifier = Modifier.size(16.dp))
                        }
                        Text(text = "Referral Email", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(text = "To ${draft.referrerName} at ${draft.referrerCompany}", color = colors.textSecondary, fontSize = 12.5.sp)
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(24.dp))
                }
            }

            // Referral Context Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.ui.graphics.BorderStroke(1.dp, colors.borderHairline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(text = "Referral for", color = colors.textMuted, fontSize = 11.sp)
                            Text(text = "${draft.targetRole} at ${draft.targetCompany}", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .background(colors.accentEmeraldTint, RoundedCornerShape(999.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "Ready to send", color = colors.accentEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 4.dp))
                        }
                    }
                }
            }

            // Subject Field
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = "Subject", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                TextField(
                    value = subject,
                    onValueChange = { subject = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.textFieldColors(
                        containerColor = colors.surfaceContainer,
                        focusedIndicatorColor = colors.accentEmerald,
                        unfocusedIndicatorColor = colors.borderHairline,
                        disabledIndicatorColor = colors.borderHairline,
                        textColor = colors.textPrimary,
                        placeholderColor = colors.textMuted,
                        cursorColor = colors.accentEmerald
                    ),
                    textStyle = JobPilotTypography.bodyMedium,
                    keyboardOptions = KeyboardOptions.Default,
                    keyboardActions = KeyboardActions(onDone = { /* handled */ })
                )
            }

            // Body Editor
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Email Body", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(text = "${body.length} chars", color = colors.textMuted, fontSize = 11.sp)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceContainer, RoundedCornerShape(12.dp))
                        .border(1.dp, colors.borderHairline, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.TopStart
                ) {
                    TextField(
                        value = body,
                        onValueChange = { body = it },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        colors = TextFieldDefaults.textFieldColors(
                            containerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            textColor = colors.textPrimary,
                            placeholderColor = colors.textMuted,
                            cursorColor = colors.accentEmerald
                        ),
                        textStyle = JobPilotTypography.bodyMedium.copy(lineHeight = 22.sp),
                        keyboardOptions = KeyboardOptions.Default,
                        keyboardActions = KeyboardActions(onDone = { /* handled */ }),
                        minLines = 12,
                        maxLines = 20,
                        singleLine = false
                    )
                }
            }

            // Send Status Banner
            when (sendStatus) {
                SendStatus.SENDING -> {
                    StatusBanner(
                        message = "Sending via Gmail API…",
                        icon = Icons.Default.Send,
                        color = colors.accentAmber,
                        isLoading = true,
                        colors = colors
                    )
                }
                SendStatus.SENT -> {
                    StatusBanner(
                        message = "Referral sent successfully!",
                        icon = Icons.Default.Check,
                        color = colors.accentEmerald,
                        colors = colors
                    )
                }
                SendStatus.FAILED -> {
                    StatusBanner(
                        message = "Failed to send. Check connection and try again.",
                        icon = Icons.Default.Close,
                        color = Color(0xFFDC2626),
                        colors = colors
                    )
                }
                else -> {}
            }

            // Bottom Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Save Draft
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surfaceContainer, RoundedCornerShape(999.dp))
                        .border(1.dp, colors.borderHairline, RoundedCornerShape(999.dp))
                        .onClick { onSaveDraft(subject, body) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                        Text(text = "Save Draft", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }

                // Send via Gmail — Primary Obsidian
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isSending) colors.textMuted else colors.inkCta, RoundedCornerShape(999.dp))
                        .onClick { if (!isSending) onSend(subject, body) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSending) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = colors.inkCtaText,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = "Send via Gmail", color = colors.inkCtaText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Icon(imageVector = Icons.Default.Send, contentDescription = null, tint = colors.inkCtaText, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// STATUS BANNER
// ============================================================================

@Composable
fun StatusBanner(
    message: String,
    icon: androidx.compose.material.icons.filled.ImageVector,
    color: Color,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(color.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = color,
                    modifier = Modifier.size(18.dp).padding(end = 8.dp)
                )
            } else {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp).padding(end = 8.dp))
            }
            Text(text = message, color = color, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

enum class SendStatus { IDLE, SENDING, SENT, FAILED }