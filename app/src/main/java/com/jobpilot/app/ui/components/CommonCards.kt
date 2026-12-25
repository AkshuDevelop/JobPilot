package com.jobpilot.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.jobpilot.app.ui.theme.JobPilotTheme

@Composable
fun ArchitecturalCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    containerColor: Color? = null,
    borderColor: Color? = null,
    contentPadding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = JobPilotTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val bg = containerColor ?: colors.card
    val stroke = borderColor ?: colors.borderHairline

    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(0.75.dp, stroke, shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun SectionHeaderLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = JobPilotTheme.colors.textMuted,
        modifier = modifier.padding(horizontal = 4.dp)
    )
}

@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null,
    leadingIcon: ImageVector? = null,
    dotColor: Color? = null
) {
    val colors = JobPilotTheme.colors
    val shape = CircleShape
    Row(
        modifier = modifier
            .clip(shape)
            .background(containerColor ?: colors.tile)
            .then(
                if (borderColor != null) Modifier.border(0.75.dp, borderColor, shape) else Modifier
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor ?: colors.textSecondary,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor ?: colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MatchScorePill(
    score: Int,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    when {
        score < 0 -> StatusPill(
            text = "Unscored",
            containerColor = colors.tile,
            contentColor = colors.textMuted,
            modifier = modifier
        )
        score >= 75 -> StatusPill(
            text = "$score% match",
            containerColor = colors.emeraldTint,
            contentColor = colors.emerald,
            dotColor = colors.emerald,
            modifier = modifier
        )
        score >= 55 -> StatusPill(
            text = "$score% match",
            containerColor = colors.amberTint,
            contentColor = colors.amber,
            dotColor = colors.amber,
            modifier = modifier
        )
        else -> StatusPill(
            text = "$score% match",
            containerColor = colors.tile,
            contentColor = colors.textSecondary,
            modifier = modifier
        )
    }
}

@Composable
fun RedFlagPill(
    count: Int,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val colors = JobPilotTheme.colors
    StatusPill(
        text = if (count == 1) "1 red flag" else "$count red flags",
        containerColor = colors.amberTint,
        contentColor = colors.amber,
        dotColor = colors.amber,
        modifier = modifier
    )
}

@Composable
fun ValidityPill(
    validityStatus: String,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    when (validityStatus.uppercase()) {
        "VERIFIED" -> StatusPill(
            text = "Verified",
            containerColor = colors.emeraldTint,
            contentColor = colors.emerald,
            dotColor = colors.emerald,
            modifier = modifier
        )
        "LIKELY_SCAM" -> StatusPill(
            text = "Likely Scam",
            containerColor = colors.dangerTint,
            contentColor = colors.danger,
            dotColor = colors.danger,
            modifier = modifier
        )
        else -> StatusPill(
            text = "Caution",
            containerColor = colors.amberTint,
            contentColor = colors.amber,
            dotColor = colors.amber,
            modifier = modifier
        )
    }
}

fun computeCompanyInitials(company: String): String {
    val cleaned = company.trim()
        .replace(Regex("[^A-Za-z0-9\\s]+"), " ")
        .trim()
    val parts = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "JP"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

@Composable
fun CompanyMonogram(
    company: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val colors = JobPilotTheme.colors
    val initials = remember(company) { computeCompanyInitials(company) }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.tile)
            .border(0.75.dp, colors.borderHairline, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary
        )
    }
}

@Composable
fun SegmentedPillControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    badges: List<Int> = emptyList()
) {
    val colors = JobPilotTheme.colors
    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
    val shape = RoundedCornerShape(999.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(colors.tile)
            .border(0.75.dp, colors.borderHairline, shape)
            .padding(4.dp)
    ) {
        val slotWidth = if (options.isNotEmpty()) maxWidth / options.size else maxWidth
        val offset by animateDpAsState(
            targetValue = slotWidth * safeIndex,
            animationSpec = spring(
                dampingRatio = 0.8f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "segment_indicator"
        )

        Box(
            modifier = Modifier
                .offset(x = offset)
                .width(slotWidth)
                .fillMaxHeight()
                .clip(shape)
                .background(if (colors.isDark) colors.card else colors.white)
                .border(0.5.dp, colors.borderHairline, shape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val isSelected = index == safeIndex
                val badgeCount = badges.getOrNull(index)
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                    animationSpec = spring(
                        dampingRatio = 0.8f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "segment_text"
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (badgeCount != null) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) colors.cta else colors.borderStrong)
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) colors.ctaText else colors.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDeleteCard(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd || value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
        // Require an intentional 62% horizontal drag so vertical scrolling never triggers delete.
        positionalThreshold = { totalDistance -> totalDistance * 0.62f }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val isRevealed = dismissState.targetValue != SwipeToDismissBoxValue.Settled
            val direction = dismissState.dismissDirection
            val isStart = isRevealed && direction == SwipeToDismissBoxValue.StartToEnd
            val isEnd = isRevealed && direction == SwipeToDismissBoxValue.EndToStart
            val brush = when {
                isStart -> Brush.horizontalGradient(
                    colors = listOf(Color(0xFFDC2626), Color(0xFFEF4444).copy(alpha = 0.25f), Color.Transparent)
                )
                isEnd -> Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0xFFEF4444).copy(alpha = 0.25f), Color(0xFFDC2626))
                )
                else -> Brush.horizontalGradient(colors = listOf(Color.Transparent, Color.Transparent))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(brush)
                    .padding(horizontal = 22.dp),
                contentAlignment = if (isStart) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                if (isStart || isEnd) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        content = { content() }
    )
}

/**
 * Reusable swipe-to-delete container used identically across Home, Applications and Referrals.
 * Renders a horizontal red gradient (#D9383A -> #9E1B1E) with a white trash icon and "Delete"
 * label, emits a haptic tick on confirmed swipe, and optionally shows an Undo snackbar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDeleteContainer(
    snackbarHostState: SnackbarHostState? = null,
    onDelete: () -> Unit,
    onUndo: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(24.dp)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd || value == SwipeToDismissBoxValue.EndToStart) {
                vibrate(context)
                onDelete()
                snackbarHostState?.let { host ->
                    scope.launch {
                        val result = host.showSnackbar(
                            message = "Deleted",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            onUndo?.invoke()
                        }
                    }
                }
                true
            } else {
                false
            }
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.62f }
    )

    val deleteBrush = Brush.horizontalGradient(
        colors = listOf(Color(0xFFD9383A), Color(0xFF9E1B1E))
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val isRevealed = dismissState.targetValue != SwipeToDismissBoxValue.Settled
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(deleteBrush)
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isRevealed) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        },
        content = { content() }
    )
}

private fun vibrate(context: Context) {
    try {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
        vibrator.vibrate(40L)
    } catch (_: Exception) {
        // Haptics are best-effort.
    }
}

@Composable
fun ActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    isLoading: Boolean = false,
    enabled: Boolean = true
) {
    val colors = JobPilotTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val bg = when {
        !enabled -> colors.tile.copy(alpha = 0.5f)
        emphasized -> colors.cta
        else -> colors.tile
    }
    val fg = when {
        !enabled -> colors.textMuted
        emphasized -> colors.ctaText
        else -> colors.textPrimary
    }

    Column(
        modifier = modifier
            .height(74.dp)
            .clip(shape)
            .background(bg)
            .border(0.5.dp, if (emphasized) Color.Transparent else colors.borderHairline, shape)
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = fg
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    val colors = JobPilotTheme.colors
    val bg = if (enabled) colors.cta else colors.tile
    val fg = if (enabled) colors.ctaText else colors.textMuted
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = fg
            )
            Spacer(Modifier.width(8.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    val colors = JobPilotTheme.colors
    val fg = if (enabled) colors.textPrimary else colors.textMuted
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(colors.tile)
            .border(0.75.dp, colors.borderHairline, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
