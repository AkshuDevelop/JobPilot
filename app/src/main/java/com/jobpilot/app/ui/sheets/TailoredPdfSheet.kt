package com.jobpilot.app.ui.sheets

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.jobpilot.app.automation.PdfViewerHelper
import com.jobpilot.app.data.model.JobWithApplication
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.SectionHeaderLabel
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TailoredPdfSheet(
    item: JobWithApplication,
    isSendingEmail: Boolean,
    onDismiss: () -> Unit,
    onSendViaGmail: () -> Unit,
    onOpenSmartApply: () -> Unit
) {
    val colors = JobPilotTheme.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val app = item.application ?: return

    val pdfFile = remember(app.tailoredPdfPath) { File(app.tailoredPdfPath) }
    var previewBitmap by remember(app.tailoredPdfPath) { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember(app.tailoredPdfPath) { mutableStateOf(true) }

    val redFlags = remember(app.redFlagsJson) { decodeStringList(app.redFlagsJson) }
    val matchedKeywords = remember(app.keywordsMatchedJson) { decodeStringList(app.keywordsMatchedJson) }
    val gapKeywords = remember(app.keywordsGapsJson) { decodeStringList(app.keywordsGapsJson) }
    val changeLog = remember(app.changeLogJson) { decodeStringList(app.changeLogJson) }

    LaunchedEffect(app.tailoredPdfPath) {
        isRendering = true
        previewBitmap = withContext(Dispatchers.IO) {
            renderFirstPdfPage(pdfFile)
        }
        isRendering = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Tailored ATS Resume",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = app.tailoredPdfFilename.ifBlank { pdfFile.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Real on-device PDF preview rendered via android.graphics.pdf.PdfRenderer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(0.75.dp, colors.borderStrong, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isRendering -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.2.dp,
                            color = colors.cta
                        )
                    }
                    previewBitmap != null -> {
                        val bmp = previewBitmap!!
                        val ratio = (bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)).coerceIn(0.6f, 1.0f)
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Tailored Resume PDF Preview",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(ratio)
                        )
                    }
                    else -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = Color.Gray
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "PDF preview unavailable",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrimaryPillButton(
                    text = "Open PDF",
                    leadingIcon = Icons.Outlined.OpenInNew,
                    enabled = pdfFile.exists(),
                    onClick = {
                        PdfViewerHelper.openPdfInViewer(context, pdfFile)
                    },
                    modifier = Modifier.weight(1f)
                )
                SecondaryPillButton(
                    text = "Share",
                    leadingIcon = Icons.Outlined.Share,
                    enabled = pdfFile.exists(),
                    onClick = {
                        sharePdf(context, pdfFile, app.tailoredPdfFilename.ifBlank { pdfFile.name })
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            SecondaryPillButton(
                text = "Open Smart Apply",
                leadingIcon = Icons.Outlined.OpenInBrowser,
                onClick = onOpenSmartApply,
                modifier = Modifier.fillMaxWidth()
            )

            if (app.emailTo.isNotBlank()) {
                PrimaryPillButton(
                    text = "Send via Gmail",
                    leadingIcon = Icons.Outlined.Email,
                    isLoading = isSendingEmail,
                    enabled = pdfFile.exists(),
                    onClick = onSendViaGmail,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (redFlags.isNotEmpty()) {
                ArchitecturalCard(
                    containerColor = colors.amberTint,
                    borderColor = colors.amber.copy(alpha = 0.25f),
                    contentPadding = 14.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = colors.amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "JD Red Flags Detected",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.amber
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    redFlags.forEach { flag ->
                        Text(
                            text = "• $flag",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.amber
                        )
                    }
                }
            }

            if (matchedKeywords.isNotEmpty() || gapKeywords.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeaderLabel("Keywords Matched vs Gaps")
                    ArchitecturalCard(contentPadding = 14.dp) {
                        if (matchedKeywords.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                matchedKeywords.forEach { kw ->
                                    StatusPill(
                                        text = kw,
                                        containerColor = colors.emeraldTint,
                                        contentColor = colors.emerald
                                    )
                                }
                            }
                        }
                        if (gapKeywords.isNotEmpty()) {
                            if (matchedKeywords.isNotEmpty()) Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                gapKeywords.forEach { kw ->
                                    StatusPill(
                                        text = "Gap: $kw",
                                        containerColor = colors.amberTint,
                                        contentColor = colors.amber
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (changeLog.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeaderLabel("Change Log & 1-Page Cuts")
                    ArchitecturalCard(contentPadding = 14.dp) {
                        changeLog.forEachIndexed { idx, line ->
                            if (idx > 0) Spacer(Modifier.height(5.dp))
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun renderFirstPdfPage(file: File): Bitmap? {
    if (!file.exists() || file.length() <= 0L) return null
    return runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                if (renderer.pageCount <= 0) return null
                renderer.openPage(0).use { page ->
                    val scale = 2.0f
                    val width = (page.width * scale).toInt().coerceAtLeast(1)
                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }
        }
    }.getOrNull()
}

private fun sharePdf(context: android.content.Context, file: File, displayName: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, displayName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Resume PDF"))
    }
}

private fun decodeStringList(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        Json.parseToJsonElement(raw).jsonArray
            .mapNotNull { runCatching { it.jsonPrimitive.content.trim() }.getOrNull() }
            .filter { it.isNotEmpty() }
    }.getOrDefault(emptyList())
}
