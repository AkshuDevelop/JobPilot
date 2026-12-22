package com.jobpilot.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class JobPilotColors(
    val canvas: Color,
    val card: Color,
    val tile: Color,
    val white: Color,
    val glass: Color,
    val glassPill: Color,
    val borderHairline: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val cta: Color,
    val ctaText: Color,
    val emerald: Color,
    val emeraldTint: Color,
    val amber: Color,
    val amberTint: Color,
    val danger: Color,
    val dangerTint: Color,
    val isDark: Boolean
)

val LightJobPilotColors = JobPilotColors(
    canvas = Color(0xFFFBF9F5),
    card = Color(0xFFF3F1EC),
    tile = Color(0xFFEAE8E2),
    white = Color(0xFFFFFFFF),
    glass = Color(0xD6FFFFFF),        // #FFFFFF @ 84%
    glassPill = Color(0xE6FFFFFF),    // #FFFFFF @ 90%
    borderHairline = Color(0x11181817), // #181817 @ 6.5%
    borderStrong = Color(0x21181817),   // #181817 @ 13%
    textPrimary = Color(0xFF181817),
    textSecondary = Color(0xFF5E5C56),
    textMuted = Color(0xFF84817A),
    cta = Color(0xFF181817),
    ctaText = Color(0xFFFAF8F4),
    emerald = Color(0xFF15803D),
    emeraldTint = Color(0xFFE7F5EC),
    amber = Color(0xFFA16207),
    amberTint = Color(0xFFFEF3C7),
    danger = Color(0xFFB91C1C),
    dangerTint = Color(0xFFFEE2E2),
    isDark = false
)

val DarkJobPilotColors = JobPilotColors(
    canvas = Color(0xFF121210),
    card = Color(0xFF1B1A18),
    tile = Color(0xFF252420),
    white = Color(0xFF2C2B27),
    glass = Color(0xD61B1A18),        // #1B1A18 @ 84%
    glassPill = Color(0xE622211E),    // #22211E @ 90%
    borderHairline = Color(0x14FAF8F4), // #FAF8F4 @ 8%
    borderStrong = Color(0x29FAF8F4),   // #FAF8F4 @ 16%
    textPrimary = Color(0xFFF6F4EF),
    textSecondary = Color(0xFFA9A59C),
    textMuted = Color(0xFF7C7971),
    cta = Color(0xFFF6F4EF),
    ctaText = Color(0xFF141412),
    emerald = Color(0xFF4ADE80),
    emeraldTint = Color(0x244ADE80),   // @ 14%
    amber = Color(0xFFFBBF24),
    amberTint = Color(0x29FBBF24),     // @ 16%
    danger = Color(0xFFF87171),
    dangerTint = Color(0x29F87171),
    isDark = true
)

val LocalJobPilotColors = staticCompositionLocalOf { LightJobPilotColors }
