package com.jobpilot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.applyDefaultAppTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.StringPreferencesKey
import androidx.datastore.preferences.core.preferencesKey
import androidx.datastore.preferences.rxjava3.RxDataStore
import androidx.datastore.preferences.rxjava3.RxPreferenceDataStoreBuilder
import androidx.lifecycle.ViewModel
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers

// ============================================================================
// DESIGN TOKENS — Light Mode (Architectural Warm Alabaster)
// ============================================================================

private val LightColorPalette = lightColorScheme(
    // Stage / Background
    surfaceContainerLowest = Color(0xFFFEFDFB), // --surface-canvas #FBF9F5
    surfaceContainerLow = Color(0xFFF3F1EC),     // --surface-card #F3F1EC
    surfaceContainer = Color(0xFFEAE8E2),        // --surface-tile #EAE8E2
    surfaceContainerHigh = Color(0xFFFFFFFF),    // --surface-white #FFFFFF

    // Primary = Obsidian Ink
    primary = Color(0xFF181817),                 // --ink-cta #181817
    onPrimary = Color(0xFFFAF8F4),               // --ink-cta-text #FAF8F4
    primaryContainer = Color(0xFF2C2B29),        // --ink-cta-hover #2C2B29
    onPrimaryContainer = Color(0xFFFAF8F4),

    // Secondary = Emerald Accent
    secondary = Color(0xFF15803D),               // --accent-emerald #15803D
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7F5EC),      // --accent-emerald-tint #E7F5EC
    onSecondaryContainer = Color(0xFF15803D),

    // Tertiary = Amber Accent
    tertiary = Color(0xFFA16207),                // --accent-amber #A16207
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),       // --accent-amber-tint #FEF3C7
    onTertiaryContainer = Color(0xFFA16207),

    // Surface variants
    surface = Color(0xFFF3F1EC),
    onSurface = Color(0xFF181817),               // --text-primary #181817
    surfaceVariant = Color(0xFFEAE8E2),
    onSurfaceVariant = Color(0xFF5E5C56),        // --text-secondary #5E5C56

    // Outline / Borders
    outline = Color(0x10181817),                 // --border-hairline rgba(24,24,23,0.065)
    outlineVariant = Color(0x21181817),          // --border-strong rgba(24,24,23,0.13)

    // Error
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEF2F2),
    onErrorContainer = Color(0xFFDC2626),

    // Scrim / Shadow
    scrim = Color(0xFF181817),
    surfaceTint = Color(0xFF15803D),
    inverseSurface = Color(0xFF121210),
    inverseOnSurface = Color(0xFFF6F4EF),
    inversePrimary = Color(0xFF4ADE80)
)

// ============================================================================
// DESIGN TOKENS — Dark Mode (Warm Basalt Architectural)
// ============================================================================

private val DarkColorPalette = darkColorScheme(
    // Stage / Background
    surfaceContainerLowest = Color(0xFF121210),  // --surface-canvas #121210
    surfaceContainerLow = Color(0xFF1B1A18),     // --surface-card #1B1A18
    surfaceContainer = Color(0xFF252420),        // --surface-tile #252420
    surfaceContainerHigh = Color(0xFF2C2B27),    // --surface-white #2C2B27

    // Primary = Warm Basalt Ink-CTA (light)
    primary = Color(0xFFF6F4EF),                 // --ink-cta #F6F4EF
    onPrimary = Color(0xFF141412),               // --ink-cta-text #141412
    primaryContainer = Color(0xFFE6E3DC),        // --ink-cta-hover #E6E3DC
    onPrimaryContainer = Color(0xFF141412),

    // Secondary = Emerald Accent (brightened)
    secondary = Color(0xFF4ADE80),               // --accent-emerald #4ADE80
    onSecondary = Color(0xFF141412),
    secondaryContainer = Color(0x144ADE80),      // --accent-emerald-tint rgba(74,222,128,0.14)
    onSecondaryContainer = Color(0xFF4ADE80),

    // Tertiary = Amber Accent (brightened)
    tertiary = Color(0xFFFBBF24),                // --accent-amber #FBBF24
    onTertiary = Color(0xFF141412),
    tertiaryContainer = Color(0x16FBBF24),       // --accent-amber-tint rgba(251,191,36,0.16)
    onTertiaryContainer = Color(0xFFFBBF24),

    // Surface variants
    surface = Color(0xFF1B1A18),
    onSurface = Color(0xFFF6F4EF),               // --text-primary #F6F4EF
    surfaceVariant = Color(0xFF252420),
    onSurfaceVariant = Color(0xFFA9A59C),        // --text-secondary #A9A59C

    // Outline / Borders
    outline = Color(0x14FAF8F4),                 // --border-hairline rgba(250,248,244,0.08)
    outlineVariant = Color(0x29FAF8F4),          // --border-strong rgba(250,248,244,0.16)

    // Error
    error = Color(0xFFF87171),
    onError = Color(0xFF141412),
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFF87171),

    // Scrim / Shadow
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF4ADE80),
    inverseSurface = Color(0xFFF3F1EC),
    inverseOnSurface = Color(0xFF181817),
    inversePrimary = Color(0xFF15803D)
)

// ============================================================================
// SEMANTIC COLOR EXTENSIONS — Glass / Pill / Card surfaces
// ============================================================================

data class JobPilotColors(
    val surfaceGlass: Color,              // rgba(255,255,255,0.84) light / rgba(27,26,24,0.84) dark
    val surfaceGlassPill: Color,          // rgba(255,255,255,0.90) light / rgba(34,33,30,0.90) dark
    val borderHairline: Color,            // rgba(24,24,23,0.065) light / rgba(250,248,244,0.08) dark
    val borderStrong: Color,              // rgba(24,24,23,0.13) light / rgba(250,248,244,0.16) dark
    val shadowSoft: Shadow,               // 0 2px 10px rgba(24,24,23,0.04), 0 10px 28px -8px rgba(24,24,23,0.07)
    val shadowDock: Shadow,               // 0 10px 30px -6px rgba(24,24,23,0.12), 0 1px 3px rgba(24,24,23,0.06)
    val shadowPill: Shadow,               // 0 2px 8px rgba(24,24,23,0.08)
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentEmerald: Color,
    val accentEmeraldTint: Color,
    val accentAmber: Color,
    val accentAmberTint: Color,
    val inkCta: Color,
    val inkCtaHover: Color,
    val inkCtaText: Color,
    val phoneBezel: Color,
)

val LightJobPilotColors = JobPilotColors(
    surfaceGlass = Color(0xD6FFFFFF),        // 0.84 * 255 = 215
    surfaceGlassPill = Color(0xE6FFFFFF),    // 0.90 * 255 = 230
    borderHairline = Color(0x10181817),
    borderStrong = Color(0x21181817),
    shadowSoft = Shadow(
        ambient = Color(0x0A181817),  // 0.04
        spot = Color(0x12181817),     // 0.07
        blurRadius = 28.dp,
        offset = androidx.compose.ui.geometry.Offset(0f, 10f)
    ),
    shadowDock = Shadow(
        ambient = Color(0x1F181817),  // 0.12
        spot = Color(0x0F181817),     // 0.06
        blurRadius = 30.dp,
        offset = androidx.compose.ui.geometry.Offset(0f, 10f)
    ),
    shadowPill = Shadow(
        ambient = Color(0x00000000),
        spot = Color(0x14181817),     // 0.08
        blurRadius = 8.dp,
        offset = androidx.compose.ui.geometry.Offset(0f, 2f)
    ),
    textPrimary = Color(0xFF181817),
    textSecondary = Color(0xFF5E5C56),
    textMuted = Color(0xFF84817A),
    accentEmerald = Color(0xFF15803D),
    accentEmeraldTint = Color(0xFFE7F5EC),
    accentAmber = Color(0xFFA16207),
    accentAmberTint = Color(0xFFFEF3C7),
    inkCta = Color(0xFF181817),
    inkCtaHover = Color(0xFF2C2B29),
    inkCtaText = Color(0xFFFAF8F4),
    phoneBezel = Color(0xFF1A1918)
)

val DarkJobPilotColors = JobPilotColors(
    surfaceGlass = Color(0xD61B1A18),       // rgba(27,26,24,0.84)
    surfaceGlassPill = Color(0xE622211E),   // rgba(34,33,30,0.90)
    borderHairline = Color(0x14FAF8F4),
    borderStrong = Color(0x29FAF8F4),
    shadowSoft = Shadow(
        ambient = Color(0x00000000),
        spot = Color(0x5C000000),    // 0.36
        blurRadius = 18.dp,
        offset = androidx.compose.ui.geometry.Offset(0f, 4f)
    ),
    shadowDock = Shadow(
        ambient = Color(0x99000000),  // 0.6
        spot = Color(0x14FFFFFF),     // 0.08
        blurRadius = 36.dp,
        offset = androidx.compose.ui.geometry.Offset(0f, 14f)
    ),
    shadowPill = Shadow(
        ambient = Color(0x00000000),
        spot = Color(0x66000000),    // 0.4
        blurRadius = 10.dp,
        offset = androidx.compose.ui.geometry.Offset(0f, 2f)
    ),
    textPrimary = Color(0xFFF6F4EF),
    textSecondary = Color(0xFFA9A59C),
    textMuted = Color(0xFF7C7971),
    accentEmerald = Color(0xFF4ADE80),
    accentEmeraldTint = Color(0x244ADE80),  // 0.14
    accentAmber = Color(0xFFFBBF24),
    accentAmberTint = Color(0x29FBBF24),    // 0.16
    inkCta = Color(0xFFF6F4EF),
    inkCtaHover = Color(0xFFE6E3DC),
    inkCtaText = Color(0xFF141412),
    phoneBezel = Color(0xFF050504)
)

// ============================================================================
// SHAPES — Rounded corners matching UI spec
// ============================================================================

val JobPilotShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),   // Chips, badges
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),       // Buttons, small cards
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),      // Tiles, monogram containers
    large = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),       // Cards (arch-card)
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(999.dp)  // Pills, nav items
)

// ============================================================================
// TYPOGRAPHY — SF Pro Display / Inter with -0.025em tracking for display
// ============================================================================

val JobPilotTypography = Typography(
    // Display: SF Pro Display / Inter, -0.025em tracking
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        letterSpacing = -0.8.sp,  // -0.025em ≈ -0.8sp at 32sp
        lineHeight = 40.sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = -0.6.sp,
        lineHeight = 32.sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = -0.45.sp,
        lineHeight = 26.sp
    ),

    // Headline
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = -0.4.sp,
        lineHeight = 28.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        letterSpacing = -0.3.sp,
        lineHeight = 24.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        letterSpacing = -0.25.sp,
        lineHeight = 22.sp
    ),

    // Title
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        letterSpacing = -0.15.sp,
        lineHeight = 22.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        letterSpacing = -0.1.sp,
        lineHeight = 20.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        letterSpacing = -0.1.sp,
        lineHeight = 18.sp
    ),

    // Body
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        letterSpacing = -0.1.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        letterSpacing = -0.05.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        letterSpacing = 0.sp,
        lineHeight = 16.sp
    ),

    // Label
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        letterSpacing = -0.05.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        letterSpacing = 0.sp,
        lineHeight = 14.sp
    )
)

// Tabular numbers style
val TabularNumbersStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontFeatureSettings = "tnum"
)

// ============================================================================
// SPRING ANIMATION SPEC — cubic-bezier(0.32, 0.72, 0, 1)
// ============================================================================

object JobPilotAnimation {
    // Spring spec matching cubic-bezier(0.32, 0.72, 0, 1)
    // DampingRatio = 0.32, Stiffness = 0.72 → SpringSpec
    val SpringSpec = androidx.compose.animation.core.spring<Float>(
        dampingRatio = 0.32f,
        stiffness = 200f  // approximate for 0.72 feel
    )

    val FastSpring = androidx.compose.animation.core.spring<Float>(
        dampingRatio = 0.4f,
        stiffness = 300f
    )

    val SlowSpring = androidx.compose.animation.core.spring<Float>(
        dampingRatio = 0.28f,
        stiffness = 150f
    )
}

// ============================================================================
// APPEARANCE MODE — Light / Dark / System (persisted in DataStore)
// ============================================================================

enum class AppearanceMode {
    LIGHT, DARK, SYSTEM
}

const val APPEARANCE_MODE_KEY = "appearance_mode"
val AppearanceModeKey = preferencesKey<AppearanceMode>(APPEARANCE_MODE_KEY)

class AppearanceViewModel(private val dataStore: RxDataStore<Preferences>) : ViewModel() {

    private val _appearanceMode = mutableStateOf(AppearanceMode.SYSTEM)
    val appearanceMode: androidx.compose.runtime.State<AppearanceMode> = _appearanceMode

    init {
        observeAppearanceMode()
    }

    private fun observeAppearanceMode() {
        dataStore.data
            .map { prefs -> prefs[AppearanceModeKey] ?: AppearanceMode.SYSTEM }
            .subscribeOn(Schedulers.io())
            .subscribe { mode ->
                _appearanceMode.value = mode
            }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        dataStore.updateDataAsync { prefs ->
            prefs.toMutablePreferences().apply { put(AppearanceModeKey, mode) }
        }.subscribeOn(Schedulers.io()).subscribe()
    }

    fun resolveToBoolean(isSystemDark: Boolean): Boolean {
        return when (appearanceMode.value) {
            AppearanceMode.LIGHT -> false
            AppearanceMode.DARK -> true
            AppearanceMode.SYSTEM -> isSystemDark
        }
    }
}

// ============================================================================
// THEME ENTRY POINT
// ============================================================================

@Composable
fun JobPilotTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorPalette else LightColorPalette
    val jobPilotColors = if (darkTheme) DarkJobPilotColors else LightJobPilotColors

    CompositionLocalProviders(
        LocalJobPilotColors provides jobPilotColors,
        LocalTabularNumbersStyle provides TabularNumbersStyle
    ) {
        MaterialTheme(
            colorScheme = colors,
            shapes = JobPilotShapes,
            typography = JobPilotTypography,
            content = content
        )
    }
}

// ============================================================================
// COMPOSITION LOCALS FOR SEMANTIC COLORS
// ============================================================================

val LocalJobPilotColors = staticCompositionLocalOf { LightJobPilotColors }
val LocalTabularNumbersStyle = staticCompositionLocalOf { TabularNumbersStyle }

@Composable
fun JobPilotColors(): JobPilotColors = LocalJobPilotColors.current

@Composable
fun TabularNumbersStyle(): TextStyle = LocalTabularNumbersStyle.current

// ============================================================================
// HELPER EXTENSIONS
// ============================================================================

@Composable
fun <T> rememberJobPilotColors(crossinline light: () -> T, crossinline dark: () -> T): T {
    val colors = JobPilotColors()
    // Use a simple check - in practice you'd check MaterialTheme.colorScheme.isDark
    return if (colors.inkCta == LightJobPilotColors.inkCta) light() else dark()
}

@Composable
fun isSystemDarkTheme(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    return (context.resources.configuration.uiMode and
        android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES
}