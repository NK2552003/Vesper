package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Android / Material 3 system-aligned spacing, margin, inner padding, and corner radius tokens.
 *
 * At 1.0x system font scale, values follow the standard Android Material 3 4.dp / 8.dp grid:
 * - Screen margin: 16.dp (compact) / 24.dp (wide)
 * - Card inner padding: 16.dp
 * - Standard radii: 4.dp (extraSmall), 8.dp (small/chip), 12.dp (medium/item),
 *   16.dp (large/card/panel), 28.dp (extraLarge/sheet/floating bar)
 *
 * All metrics adapt proportionally to the user's Android system font scale so padding, margins,
 * inner spacing, and border radii remain harmoniously proportioned with system text size.
 */
@Immutable
data class VesperSpacingTokens(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 48.dp,
    val screenMargin: Dp = 16.dp,
    val screenMarginWide: Dp = 24.dp,
    val cardPadding: Dp = 16.dp,
    val sectionSpacing: Dp = 20.dp,
    val touchTargetMin: Dp = 48.dp,
    val centralPlaySize: Dp = 72.dp,
    val badgeRadius: Dp = 6.dp,
    val chipRadius: Dp = 8.dp,
    val itemRadius: Dp = 12.dp,
    val cardRadius: Dp = 16.dp,
    val panelRadius: Dp = 16.dp,
    val controlBarRadius: Dp = 28.dp
)

fun buildSystemSpacingTokens(fontScale: Float): VesperSpacingTokens {
    // Follow Android system font scale proportionally while clamping to keep layouts ergonomic
    val scale = fontScale.coerceIn(0.88f, 1.25f)
    fun scaled(baseDp: Int): Dp = (baseDp * scale).roundToInt().coerceAtLeast(2).dp
    fun scaledRadius(baseDp: Int): Dp = (baseDp * scale).roundToInt().coerceAtLeast(4).dp

    return VesperSpacingTokens(
        xxs = scaled(4),
        xs = scaled(8),
        sm = scaled(12),
        md = scaled(16),
        lg = scaled(20),
        xl = scaled(24),
        xxl = 48.dp,
        screenMargin = scaled(16),
        screenMarginWide = scaled(24),
        cardPadding = scaled(16),
        sectionSpacing = scaled(20),
        touchTargetMin = 48.dp,
        centralPlaySize = 72.dp,
        badgeRadius = scaledRadius(6),
        chipRadius = scaledRadius(8),
        itemRadius = scaledRadius(12),
        cardRadius = scaledRadius(16),
        panelRadius = scaledRadius(16),
        controlBarRadius = scaledRadius(28)
    )
}

fun buildSystemShapes(spacing: VesperSpacingTokens): Shapes = Shapes(
    extraSmall = RoundedCornerShape(spacing.xxs),
    small = RoundedCornerShape(spacing.chipRadius),
    medium = RoundedCornerShape(spacing.itemRadius),
    large = RoundedCornerShape(spacing.panelRadius),
    extraLarge = RoundedCornerShape(spacing.controlBarRadius)
)

object VesperMotion {
    const val FastDurationMs: Int = 200
    const val StandardDurationMs: Int = 250
    const val EmphasizedDurationMs: Int = 300
    const val ControlsAutoHideDelayMs: Long = 3_000L
    const val SkipFeedbackDurationMs: Long = 650L
    const val VolumeHudDurationMs: Long = 1_100L
}

val LocalVesperSpacing = staticCompositionLocalOf { VesperSpacingTokens() }
val LocalVesperPalette = staticCompositionLocalOf { VesperDarkPalette }

private fun VesperPalette.toMaterialColorScheme(): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = panelElevated,
            onSecondaryContainer = textPrimary,
            background = background,
            onBackground = textPrimary,
            surface = panel,
            onSurface = textPrimary,
            surfaceVariant = panelElevated,
            onSurfaceVariant = textSecondary,
            surfaceContainerLowest = background,
            surfaceContainerLow = panel,
            surfaceContainer = panel,
            surfaceContainerHigh = panelElevated,
            outline = panelElevated,
            outlineVariant = panelElevated,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = panelElevated,
            onSecondaryContainer = textPrimary,
            background = background,
            onBackground = textPrimary,
            surface = panel,
            onSurface = textPrimary,
            surfaceVariant = panelElevated,
            onSurfaceVariant = textSecondary,
            surfaceContainerLowest = panel,
            surfaceContainerLow = background,
            surfaceContainer = panel,
            surfaceContainerHigh = panelElevated,
            outline = panelElevated,
            outlineVariant = panelElevated,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer
        )
    }
}

val VesperShapes = buildSystemShapes(VesperSpacingTokens())

object VesperTheme {
    val spacing: VesperSpacingTokens
        @Composable get() = LocalVesperSpacing.current

    val colors: VesperPalette
        @Composable get() = LocalVesperPalette.current

    val timecodeStyle: TextStyle
        @Composable get() = MaterialTheme.typography.labelMedium
}

@Composable
fun VesperTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentOption: AccentOption = AccentOption.CHAMPAGNE,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val fontScale = LocalDensity.current.fontScale
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val dynamicScheme = remember(context, useDark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }.getOrNull()
        } else {
            null
        }
    }
    val palette = remember(useDark, accentOption, dynamicScheme) {
        buildVesperPalette(
            isDark = useDark,
            accentOption = accentOption,
            systemColorScheme = dynamicScheme
        )
    }
    val spacing = remember(fontScale) { buildSystemSpacingTokens(fontScale) }
    val shapes = remember(spacing) { buildSystemShapes(spacing) }
    val colorScheme = remember(palette) { palette.toMaterialColorScheme() }

    CompositionLocalProvider(
        LocalVesperSpacing provides spacing,
        LocalVesperPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VesperTypography,
            shapes = shapes,
            content = content
        )
    }
}
