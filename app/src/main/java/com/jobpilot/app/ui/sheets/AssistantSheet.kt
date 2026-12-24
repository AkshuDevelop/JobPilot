package com.jobpilot.app.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jobpilot.app.data.db.ChatMessageEntity
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.markdownToAnnotatedString
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme

private val QUICK_ASSISTANT_PROMPTS = listOf(
    "Top 5 matches",
    "Categorize by domain",
    "India WFO roles",
    "Remote roles",
    "Flagged / caution jobs"
)

/**
 * Full-screen Data-Aware JobPilot Assistant with proper keyboard avoidance (`imePadding()`).
 */
@Composable
fun AssistantSheet(
    messages: List<ChatMessageEntity>,
    initialDraft: String = "",
    jobCount: Int,
    isSending: Boolean,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    val colors = JobPilotTheme.colors
    var draft by remember { mutableStateOf(initialDraft) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.tile)
                        .border(0.75.dp, colors.borderHairline, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "JobPilot Assistant",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (jobCount == 1) "Connected to 1 live role" else "Connected to $jobCount live roles",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
                if (messages.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.tile)
                            .border(0.75.dp, colors.borderHairline, CircleShape)
                            .clickable(onClick = onClearHistory),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Clear history",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Messages area
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item(key = "welcome") {
                        ArchitecturalCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = 18.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Ask about your real job radar",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "I can rank your top matches, categorize roles by domain (AI/ML, Android, Backend, Full-Stack), compare India WFO vs remote roles, or flag caution postings. Works even if Gemini hits a 503 outage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        val isUser = msg.role.equals("USER", ignoreCase = true)
                        ArchitecturalCard(
                            containerColor = if (isUser) colors.cta else colors.card,
                            borderColor = if (isUser) colors.cta else colors.borderHairline,
                            cornerRadius = 20.dp,
                            contentPadding = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isUser) "YOU" else "JOBPILOT",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser) colors.ctaText.copy(alpha = 0.65f) else colors.textMuted
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = assistantMessage(msg.content),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) colors.ctaText else colors.textPrimary,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Smart quick prompt chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QUICK_ASSISTANT_PROMPTS.forEach { prompt ->
                    StatusPill(
                        text = prompt,
                        containerColor = colors.tile,
                        contentColor = colors.textPrimary,
                        modifier = Modifier.clickable(enabled = !isSending) {
                            onSend(prompt)
                        }
                    )
                }
            }

            // Composer pinned cleanly above keyboard via imePadding()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
                    .clip(CircleShape)
                    .background(colors.card)
                    .border(0.75.dp, colors.borderStrong, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (draft.isEmpty()) {
                        Text(
                            text = "Ask about jobs, scores, or gaps...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.textPrimary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                val text = draft.trim()
                                if (text.isNotEmpty() && !isSending) {
                                    onSend(text)
                                    draft = ""
                                }
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (draft.isNotBlank() || isSending) colors.cta else colors.tile)
                        .clickable(enabled = draft.isNotBlank() && !isSending) {
                            val text = draft.trim()
                            onSend(text)
                            draft = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.ctaText
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Send",
                            tint = if (draft.isNotBlank()) colors.ctaText else colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders an assistant reply as an [AnnotatedString] with light Markdown formatting
 * (**bold**, *italic*, `code`, [links](url)) so replies read naturally instead of showing
 * raw `*` / `#` / backtick characters. Delegates to [markdownToAnnotatedString].
 */
private fun assistantMessage(content: String): AnnotatedString =
    markdownToAnnotatedString(content)
