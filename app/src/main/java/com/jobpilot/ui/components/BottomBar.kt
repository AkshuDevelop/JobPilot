package com.jobpilot.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.ui.graphics.drawscope.BlurStyle
import androidx.compose.ui.graphics.drawscope.clipRoundRect
import androidx.compose.ui.graphics.drawscope.drawRoundRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.overflowVisible
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.jobpilot.ui.theme.JobPilotAnimation
import com.jobpilot.ui.theme.JobPilotColors
import com.jobpilot.ui.theme.JobPilotShapes
import com.jobpilot.ui.theme.JobPilotColors
import com.jobpilot.ui.theme.LocalJobPilotColors
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================================
// NAVIGATION ITEM MODEL
// ============================================================================

enum class NavTab(val icon: androidx.compose.material.icons.filled.ImageVector, val label: String) {
    HOME(Icons.Default.Home, "Home"),
    APPLICATIONS(Icons.Default.Send, "Applications"),
    REFERRALS(Icons.Default.Mail, "Referrals"),
    PROFILE(Icons.Default.Person, "Profile")
}

// ============================================================================
// NAV BADGE — Animated count pill
// ============================================================================

@Composable
fun NavBadge(
    count: Int,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    if (count <= 0) return

    val displayCount = if (count > 99) "99+" else count.toString()

    Box(
        modifier = modifier
            .size(17.dp)
            .padding(horizontal = 4.dp)
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val shape = RoundedCornerShape(999.dp)
            drawRoundRect(
                color = colors.inkCta,
                size = size,
                cornerRadius = shape.calculateCornerRadius(size, layoutDirection, 0)
            )
        }

        Text(
            text = displayCount,
            color = colors.inkCtaText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp)
                .wrapContentSize(Alignment.Center)
        )
    }
}

// ============================================================================
// NAV ITEM — Spring animated, glassmorphism pill
// ============================================================================

@Composable
fun NavItem(
    tab: NavTab,
    isSelected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.95f,
        animationSpec = JobPilotAnimation.SpringSpec
    )

    val backgroundColor by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = JobPilotAnimation.SpringSpec
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                color = androidx.compose.ui.graphics.Color(
                    red = colors.surfaceTile.red,
                    green = colors.surfaceTile.green,
                    blue = colors.surfaceTile.blue,
                    alpha = backgroundColor
                ),
                shape = RoundedCornerShape(999.dp)
            )
            .graphicsLayer { this.scaleX = scale; this.scaleY = scale }
            .onClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = null,
                tint = if (isSelected) colors.textPrimary else colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = tab.label,
                color = if (isSelected) colors.textPrimary else colors.textSecondary,
                fontSize = 10.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                lineHeight = 14.sp
            )
        }

        // Badge overlay
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                NavBadge(count = badgeCount, colors = colors)
            }
        }
    }
}

// ============================================================================
// FLOATING BOTTOM BAR — Liquid Glass Pill Dock
// ============================================================================

@Composable
fun FloatingBottomBar(
    selectedTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    applicationsBadgeCount: Int = 0,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    // Glassmorphism pill background with blur + saturate
    val glassBackgroundModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 5.dp)
        .background(colors.surfaceGlassPill, RoundedCornerShape(999.dp))
        .border(width = 1.dp, color = colors.borderHairline, shape = RoundedCornerShape(999.dp))
        .shadow(colors.shadowDock)

    Row(
        modifier = glassBackgroundModifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        NavTab.values().forEach { tab ->
            val isSelected = (tab == selectedTab)
            val badge = if (tab == NavTab.APPLICATIONS) applicationsBadgeCount else 0

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                NavItem(
                    tab = tab,
                    isSelected = isSelected,
                    badgeCount = badge,
                    onClick = { onTabSelected(tab) },
                    colors = colors
                )
            }
        }
    }
}

// ============================================================================
// DOCK LAYER — Gradient fade above content + floating bar
// ============================================================================

@Composable
fun DockLayer(
    content: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Main content area
        content()

        // Gradient fade layer above content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .align(Alignment.BottomCenter)
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.62f)
                        )
                    )
                )
        )

        // Floating bottom bar
        bottomBar()
    }
}

// ============================================================================
// CHAT COMPOSER — Circular + Wide Pill Input (Home screen only)
// ============================================================================

@Composable
fun ChatComposer(
    onScanClick: () -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    var text by remember { mutableStateOf("") }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Scan button (circular glass)
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.surfaceContainerLow, RoundedCornerShape(999.dp))
                .border(1.dp, colors.borderHairline, RoundedCornerShape(999.dp))
                .shadow(colors.shadowPill)
                .onClick(onScanClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Scan for new hidden roles",
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        // Wide pill input with glassmorphism
        Box(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.surfaceGlassPill, RoundedCornerShape(999.dp))
                .border(1.dp, colors.borderHairline, RoundedCornerShape(999.dp))
                .shadow(Shadow(
                    ambient = Color.Transparent,
                    spot = colors.shadowPill.spot.copy(alpha = 0.05f),
                    blurRadius = 10.dp,
                    offset = androidx.compose.ui.geometry.Offset(0f, 2f)
                )),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.TextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Message JobPilot", color = colors.textMuted, fontSize = 14.sp) },
                    modifier = Modifier.weight(1f),
                    colors = androidx.compose.material3.TextFieldDefaults.textFieldColors(
                        containerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        textColor = colors.textPrimary,
                        placeholderColor = colors.textMuted,
                        cursorColor = colors.accentEmerald
                    ),
                    textStyle = androidx.compose.material3.Typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        letterSpacing = 0.sp
                    ),
                    keyboardOptions = androidx.compose.ui.text.input.KeyboardOptions.Default,
                    keyboardActions = androidx.compose.ui.text.input.KeyboardActions(
                        onDone = { onSendMessage(text); text = "" }
                    )
                )

                // Send button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.inkCta, RoundedCornerShape(999.dp))
                        .onClick { onSendMessage(text); text = "" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "Send message",
                        tint = colors.inkCtaText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ============================================================================
// SYSTEM STATUS BAR SIMULATION — Time, Fluid Pill, Signal, Battery
// ============================================================================

@Composable
fun StatusBar(
    time: String = "1:29",
    fluidPillText: String = "Synced",
    isFluidActive: Boolean = false,
    signal: String = "5G",
    battery: String = "51%",
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = time, color = colors.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)

        // Fluid Cloud Live Pill
        if (isFluidActive) {
            Box(
                modifier = Modifier
                    .height(22.dp)
                    .padding(horizontal = 10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.inkCta, RoundedCornerShape(999.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.accentEmerald)
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = fluidPillText,
                        color = colors.inkCtaText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = signal, color = colors.textPrimary, fontSize = 11.sp)
            Text(
                text = battery,
                color = colors.textPrimary,
                fontSize = 10.sp,
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .background(colors.borderStrong, RoundedCornerShape(999.dp))
            )
        }
    }
}