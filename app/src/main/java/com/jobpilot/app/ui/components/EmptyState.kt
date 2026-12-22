package com.jobpilot.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jobpilot.app.ui.theme.JobPilotTheme

data class EmptyStateAction(
    val label: String,
    val icon: ImageVector? = null,
    val primary: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    actions: List<EmptyStateAction> = emptyList(),
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    ArchitecturalCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 24.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.tile)
                    .border(0.75.dp, colors.borderHairline, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            if (actions.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                val primaryAction = actions.firstOrNull { it.primary } ?: actions.first()
                PrimaryPillButton(
                    text = primaryAction.label,
                    leadingIcon = primaryAction.icon,
                    onClick = primaryAction.onClick,
                    modifier = Modifier.fillMaxWidth()
                )
                val secondaryActions = actions.filter { it !== primaryAction }
                if (secondaryActions.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        secondaryActions.forEach { action ->
                            SecondaryPillButton(
                                text = action.label,
                                leadingIcon = action.icon,
                                onClick = action.onClick,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
