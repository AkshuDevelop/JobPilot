package com.jobpilot.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.app.data.model.PortalType
import com.jobpilot.app.data.security.PortalSessionStatus
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.CompanyMonogram
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme

/**
 * Full-screen Connected Portals & Logins hub showing real cookie-verified status
 * across all 7 supported job portals (including Indeed).
 */
@Composable
fun PortalLoginsScreen(
    statuses: Map<PortalType, PortalSessionStatus>,
    onBack: () -> Unit,
    onSignInPortal: (PortalType) -> Unit,
    onReverifyPortal: (PortalType) -> Unit,
    onSignOutPortal: (PortalType) -> Unit,
    onSignInAllUnsigned: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    val portals = PortalType.entries
    val signedInCount = portals.count { statuses[it] == PortalSessionStatus.SIGNED_IN }
    val hasUnsigned = signedInCount < portals.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.tile)
                    .border(0.75.dp, colors.borderHairline, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Connected Portals",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = "$signedInCount / ${portals.size} signed in",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero") {
                ArchitecturalCard(
                    containerColor = colors.cta,
                    borderColor = colors.cta,
                    contentPadding = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "AUTHENTICATED SESSIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.ctaText.copy(alpha = 0.65f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$signedInCount of ${portals.size} portals ready",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.ctaText
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Sign in once using your real browser session. Cookies stay locally on-device — JobPilot never sees or stores passwords.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ctaText.copy(alpha = 0.78f)
                    )
                    if (hasUnsigned) {
                        Spacer(Modifier.height(12.dp))
                        SecondaryPillButton(
                            text = "Sign in to all portals",
                            leadingIcon = Icons.Outlined.Login,
                            onClick = onSignInAllUnsigned,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            items(portals, key = { it.name }) { portal ->
                val status = statuses[portal] ?: PortalSessionStatus.NOT_SIGNED_IN
                ArchitecturalCard(contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CompanyMonogram(company = portal.label, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = portal.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = when (status) {
                                    PortalSessionStatus.SIGNED_IN -> "Auth cookie verified"
                                    PortalSessionStatus.SESSION_EXPIRED -> "Session expired — sign in again"
                                    PortalSessionStatus.NOT_SIGNED_IN -> "Sign in to crawl individual listings"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                        StatusPill(
                            text = status.label,
                            containerColor = when (status) {
                                PortalSessionStatus.SIGNED_IN -> colors.emeraldTint
                                PortalSessionStatus.SESSION_EXPIRED -> colors.amberTint
                                PortalSessionStatus.NOT_SIGNED_IN -> colors.tile
                            },
                            contentColor = when (status) {
                                PortalSessionStatus.SIGNED_IN -> colors.emerald
                                PortalSessionStatus.SESSION_EXPIRED -> colors.amber
                                PortalSessionStatus.NOT_SIGNED_IN -> colors.textSecondary
                            },
                            dotColor = when (status) {
                                PortalSessionStatus.SIGNED_IN -> colors.emerald
                                PortalSessionStatus.SESSION_EXPIRED -> colors.amber
                                PortalSessionStatus.NOT_SIGNED_IN -> colors.textMuted
                            }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (status == PortalSessionStatus.SIGNED_IN) {
                            SecondaryPillButton(
                                text = "Re-verify",
                                leadingIcon = Icons.Outlined.Refresh,
                                onClick = { onReverifyPortal(portal) },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryPillButton(
                                text = "Sign out",
                                leadingIcon = Icons.Outlined.Logout,
                                onClick = { onSignOutPortal(portal) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            PrimaryPillButton(
                                text = "Sign in to ${portal.label}",
                                leadingIcon = Icons.Outlined.Login,
                                onClick = { onSignInPortal(portal) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
