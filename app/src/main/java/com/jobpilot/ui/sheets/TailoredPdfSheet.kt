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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.ui.theme.JobPilotAnimation
import com.jobpilot.ui.theme.JobPilotColors
import com.jobpilot.ui.theme.JobPilotShapes
import com.jobpilot.ui.theme.LocalJobPilotColors
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.IconButton

// ============================================================================
// TAILORED PDF SHEET — Keywords Matched vs Gaps, Change Log/Cuts, JD Red Flags, PDF Preview
// ============================================================================

data class TailoredPdfData(
    val jobId: String,
    val company: String,
    val role: String,
    val keywordsMatched: List<String>,
    val keywordsGaps: List<String>,
    val changeLog: List<ChangeLogEntry>,
    val jdRedFlags: List<String>,
    val pdfPreviewUrl: String?,  // Local file or generated preview
    val atsScore: Int            // 0-100
)

data class ChangeLogEntry(
    val type: ChangeType,
    val description: String,
    val originalText: String?,
    val newText: String?
)

enum class ChangeType { ADDED, MODIFIED, REMOVED, REORDERED }

@Composable
fun TailoredPdfSheet(
    data: TailoredPdfData,
    onDownload: () -> Unit,
    onViewFull: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 400.dp, max = 700.dp)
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
                .fillMaxHeight()
                .padding(bottom = 16.dp),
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
                        // ATS Score Badge
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .background(atsScoreColor(data.atsScore, colors).copy(alpha = 0.15f), RoundedCornerShape(999.dp))
                                .border(1.dp, atsScoreColor(data.atsScore, colors).copy(alpha = 0.4f), RoundedCornerShape(999.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "ATS", color = atsScoreColor(data.atsScore, colors), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 4.dp))
                                Text(text = "${data.atsScore}%", color = atsScoreColor(data.atsScore, colors), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(text = "Tailored Resume", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(text = "${data.company} · ${data.role}", color = colors.textSecondary, fontSize = 12.5.sp)
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(24.dp))
                }
            }

            // Scrollable Content
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Keywords Matched vs Gaps
                KeywordsSection(
                    matched = data.keywordsMatched,
                    gaps = data.keywordsGaps,
                    colors = colors
                )

                // Change Log / Cuts
                if (data.changeLog.isNotEmpty()) {
                    ChangeLogSection(
                        entries = data.changeLog,
                        colors = colors
                    )
                }

                // JD Red Flags
                if (data.jdRedFlags.isNotEmpty()) {
                    RedFlagsSection(
                        flags = data.jdRedFlags,
                        colors = colors
                    )
                }

                // PDF Preview Placeholder
                PdfPreviewSection(
                    previewUrl = data.pdfPreviewUrl,
                    onViewFull = onViewFull,
                    colors = colors
                )
            }

            // Bottom Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // View Full PDF
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surfaceContainer, RoundedCornerShape(999.dp))
                        .border(1.dp, colors.borderHairline, RoundedCornerShape(999.dp))
                        .onClick(onViewFull),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Visibility, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                        Text(text = "View Full PDF", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }

                // Download PDF — Primary Obsidian
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.inkCta, RoundedCornerShape(999.dp))
                        .onClick(onDownload),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "Download PDF", color = colors.inkCtaText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = colors.inkCtaText, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

// ============================================================================
// KEYWORDS SECTION — Matched vs Gaps
// ============================================================================

@Composable
fun KeywordsSection(
    matched: List<String>,
    gaps: List<String>,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Keywords", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Matched count badge
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .background(colors.accentEmeraldTint, RoundedCornerShape(999.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "${matched.size} matched", color = colors.accentEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 4.dp))
                }
                // Gaps count badge
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .background(colors.accentAmberTint, RoundedCornerShape(999.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "${gaps.size} gaps", color = colors.accentAmber, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Matched Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = "Matched", color = colors.accentEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                matched.forEach { keyword ->
                    KeywordChip(text = keyword, color = colors.accentEmerald, bgColor = colors.accentEmeraldTint, colors = colors)
                }
            }

            // Gaps Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = "Gaps", color = colors.accentAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                gaps.forEach { keyword ->
                    KeywordChip(text = keyword, color = colors.accentAmber, bgColor = colors.accentAmberTint, colors = colors)
                }
            }
        }
    }
}

@Composable
fun KeywordChip(
    text: String,
    color: Color,
    bgColor: Color,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .background(bgColor, RoundedCornerShape(10.dp))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text = text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

// ============================================================================
// CHANGE LOG SECTION
// ============================================================================

@Composable
fun ChangeLogSection(
    entries: List<ChangeLogEntry>,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.ui.graphics.BorderStroke(1.dp, colors.borderHairline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Change Log", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)

            entries.forEach { entry ->
                ChangeLogRow(entry = entry, colors = colors)
            }
        }
    }
}

@Composable
fun ChangeLogRow(
    entry: ChangeLogEntry,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    val (icon, color, label) = when (entry.type) {
        ChangeType.ADDED -> Icons.Default.Check to colors.accentEmerald to "Added"
        ChangeType.MODIFIED -> Icons.Default.Edit to colors.accentAmber to "Modified"
        ChangeType.REMOVED -> Icons.Default.Close to Color(0xFFDC2626) to "Removed"
        ChangeType.REORDERED -> Icons.Default.Visibility to colors.textSecondary to "Reordered"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(color.copy(alpha = 0.15f), RoundedCornerShape(999.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = label, color = color, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text(text = entry.description, color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            }

            entry.originalText?.let { original ->
                Text(text = "Was: $original", color = colors.textMuted, fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
            }
            entry.newText?.let { newText ->
                Text(text = "Now: $newText", color = colors.textPrimary, fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
            }
        }
    }
}

// ============================================================================
// RED FLAGS SECTION
// ============================================================================

@Composable
fun RedFlagsSection(
    flags: List<String>,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)), // Light red bg
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.ui.graphics.BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(20.dp))
                Text(text = "JD Red Flags", color = Color(0xFFDC2626), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }

            flags.forEach { flag ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp).padding(top = 2.dp))
                    Text(text = flag, color = Color(0xFFB91C1C), fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// ============================================================================
// PDF PREVIEW SECTION
// ============================================================================

@Composable
fun PdfPreviewSection(
    previewUrl: String?,
    onViewFull: () -> Unit,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Card(
        modifier = modifier.fillMaxWidth().height(180.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.ui.graphics.BorderStroke(1.dp, colors.borderHairline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (previewUrl != null) {
                // TODO: Replace with actual PDF preview (PdfRenderer, Coil, or WebView)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Description, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(48.dp))
                    Text(text = "PDF Preview", color = colors.textSecondary, fontSize = 14.sp)
                    Text(text = "Tap \"View Full PDF\" to open", color = colors.textMuted, fontSize = 11.5.sp)
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Description, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(48.dp))
                    Text(text = "Generating preview…", color = colors.textSecondary, fontSize = 14.sp)
                    androidx.compose.material3.CircularProgressIndicator(color = colors.accentEmerald, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

// ============================================================================
// HELPER
// ============================================================================

private fun atsScoreColor(score: Int, colors: JobPilotColors): Color {
    return when {
        score >= 80 -> colors.accentEmerald
        score >= 60 -> colors.accentAmber
        else -> Color(0xFFDC2626)
    }
}