package com.jobpilot.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.jobpilot.app.data.model.AppearanceMode

private fun buildLightScheme(c: JobPilotColors) = lightColorScheme(
    primary = c.cta,
    onPrimary = c.ctaText,
    primaryContainer = c.tile,
    onPrimaryContainer = c.textPrimary,
    secondary = c.emerald,
    onSecondary = c.white,
    secondaryContainer = c.emeraldTint,
    onSecondaryContainer = c.emerald,
    tertiary = c.amber,
    onTertiary = c.white,
    tertiaryContainer = c.amberTint,
    onTertiaryContainer = c.amber,
    background = c.canvas,
    onBackground = c.textPrimary,
    surface = c.card,
    onSurface = c.textPrimary,
    surfaceVariant = c.tile,
    onSurfaceVariant = c.textSecondary,
    outline = c.borderStrong,
    outlineVariant = c.borderHairline,
    error = c.danger,
    onError = c.white,
    errorContainer = c.dangerTint,
    onErrorContainer = c.danger
)

private fun buildDarkScheme(c: JobPilotColors) = darkColorScheme(
    primary = c.cta,
    onPrimary = c.ctaText,
    primaryContainer = c.tile,
    onPrimaryContainer = c.textPrimary,
    secondary = c.emerald,
    onSecondary = c.ctaText,
    secondaryContainer = c.emeraldTint,
    onSecondaryContainer = c.emerald,
    tertiary = c.amber,
    onTertiary = c.ctaText,
    tertiaryContainer = c.amberTint,
    onTertiaryContainer = c.amber,
    background = c.canvas,
    onBackground = c.textPrimary,
    surface = c.card,
    onSurface = c.textPrimary,
    surfaceVariant = c.tile,
    onSurfaceVariant = c.textSecondary,
    outline = c.borderStrong,
    outlineVariant = c.borderHairline,
    error = c.danger,
    onError = c.ctaText,
    errorContainer = c.dangerTint,
    onErrorContainer = c.danger
)

object JobPilotTheme {
    val colors: JobPilotColors
        @Composable
        @ReadOnlyComposable
        get() = LocalJobPilotColors.current
}

@Composable
fun JobPilotTheme(
    appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (appearanceMode) {
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }

    val palette = if (darkTheme) DarkJobPilotColors else LightJobPilotColors
    val colorScheme = if (darkTheme) buildDarkScheme(palette) else buildLightScheme(palette)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalJobPilotColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JobPilotTypography,
            content = content
        )
    }
}
