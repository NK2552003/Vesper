package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

enum class AccentOption {
    CHAMPAGNE,
    PLATINUM,
    EMERALD,
    TERRACOTTA,
    SAPPHIRE
}

enum class SubtitleStylePreset {
    MINIMAL,
    CINEMA,
    HIGH_CONTRAST,
    WARM_GOLD
}

enum class SubtitleColorOption(val swatchColor: Color) {
    WHITE(Color(0xFFF5F4F0)),
    CHAMPAGNE(Color(0xFFEAD8B5)),
    YELLOW(Color(0xFFF5DF7A)),
    CYAN(Color(0xFF9DE3F5)),
    MINT(Color(0xFFB3E8C8))
}

@Immutable
data class AccentTokens(
    val accent: Color,
    val onAccent: Color,
    val container: Color,
    val onContainer: Color
)

fun accentTokensFor(option: AccentOption, isDark: Boolean): AccentTokens {
    return if (isDark) {
        when (option) {
            AccentOption.CHAMPAGNE -> AccentTokens(
                accent = Color(0xFFC9A96E),
                onAccent = Color(0xFF14110B),
                container = Color(0xFF2A241A),
                onContainer = Color(0xFFEAD8B5)
            )
            AccentOption.PLATINUM -> AccentTokens(
                accent = Color(0xFFC6CBD6),
                onAccent = Color(0xFF111317),
                container = Color(0xFF252830),
                onContainer = Color(0xFFE8ECF4)
            )
            AccentOption.EMERALD -> AccentTokens(
                accent = Color(0xFF63AD88),
                onAccent = Color(0xFF0A1710),
                container = Color(0xFF182920),
                onContainer = Color(0xFFC8EBD9)
            )
            AccentOption.TERRACOTTA -> AccentTokens(
                accent = Color(0xFFD68D6D),
                onAccent = Color(0xFF1B0E08),
                container = Color(0xFF2D1E18),
                onContainer = Color(0xFFF3D4C5)
            )
            AccentOption.SAPPHIRE -> AccentTokens(
                accent = Color(0xFF72A0D4),
                onAccent = Color(0xFF0B141E),
                container = Color(0xFF1A2533),
                onContainer = Color(0xFFD0E3F8)
            )
        }
    } else {
        when (option) {
            AccentOption.CHAMPAGNE -> AccentTokens(
                accent = Color(0xFF967032),
                onAccent = Color(0xFFFFFFFF),
                container = Color(0xFFEFE6D6),
                onContainer = Color(0xFF3E2C0F)
            )
            AccentOption.PLATINUM -> AccentTokens(
                accent = Color(0xFF475060),
                onAccent = Color(0xFFFFFFFF),
                container = Color(0xFFE5E8EE),
                onContainer = Color(0xFF1E232C)
            )
            AccentOption.EMERALD -> AccentTokens(
                accent = Color(0xFF2A6F4E),
                onAccent = Color(0xFFFFFFFF),
                container = Color(0xFFDCECE3),
                onContainer = Color(0xFF103422)
            )
            AccentOption.TERRACOTTA -> AccentTokens(
                accent = Color(0xFFA25636),
                onAccent = Color(0xFFFFFFFF),
                container = Color(0xFFF3E2DA),
                onContainer = Color(0xFF421E0F)
            )
            AccentOption.SAPPHIRE -> AccentTokens(
                accent = Color(0xFF2F5E94),
                onAccent = Color(0xFFFFFFFF),
                container = Color(0xFFDDE7F3),
                onContainer = Color(0xFF122B47)
            )
        }
    }
}

/**
 * Clean native Android Material 3 semantic palette for Vesper.
 * Uses pure Android Material 3 neutral surface tones (plus Android 12+ Material You dynamic
 * surfaces when available), flat color fills or clean backdrop blur only — zero glass shine,
 * zero decorative gradients, and zero heavy shadows.
 */
@Immutable
data class VesperPalette(
    val isDark: Boolean,
    val background: Color,
    val panel: Color,
    val panelElevated: Color,
    val panelTranslucent: Color,
    val glassDock: Color,
    val glassDockFallback: Color,
    val glassPillActive: Color,
    val glassActionOrb: Color,
    val glassShadow: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val trackBackground: Color,
    val trackBuffered: Color,
    val videoStageBackground: Color,
    val divider: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color
)

fun buildVesperPalette(
    isDark: Boolean,
    accentOption: AccentOption,
    systemColorScheme: ColorScheme? = null
): VesperPalette {
    val accent = accentTokensFor(accentOption, isDark)
    if (systemColorScheme != null) {
        val barSurface = systemColorScheme.surfaceContainerHigh
        return VesperPalette(
            isDark = isDark,
            background = systemColorScheme.background,
            panel = systemColorScheme.surfaceContainerLow,
            panelElevated = systemColorScheme.surfaceContainerHigh,
            panelTranslucent = systemColorScheme.surfaceContainer.copy(alpha = 0.88f),
            glassDock = barSurface.copy(alpha = if (isDark) 0.78f else 0.82f),
            glassDockFallback = barSurface.copy(alpha = 0.96f),
            glassPillActive = systemColorScheme.secondaryContainer,
            glassActionOrb = barSurface.copy(alpha = if (isDark) 0.84f else 0.88f),
            glassShadow = Color(if (isDark) 0x33000000 else 0x1A000000),
            accent = accent.accent,
            onAccent = accent.onAccent,
            accentContainer = accent.container,
            onAccentContainer = accent.onContainer,
            textPrimary = systemColorScheme.onBackground,
            textSecondary = systemColorScheme.onSurfaceVariant,
            textMuted = systemColorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            trackBackground = systemColorScheme.onSurface.copy(alpha = 0.20f),
            trackBuffered = systemColorScheme.onSurface.copy(alpha = 0.36f),
            videoStageBackground = Color(0xFF000000),
            divider = systemColorScheme.outlineVariant,
            error = systemColorScheme.error,
            onError = systemColorScheme.onError,
            errorContainer = systemColorScheme.errorContainer,
            onErrorContainer = systemColorScheme.onErrorContainer
        )
    }

    return if (isDark) {
        // Native Android Material 3 baseline Dark surfaces
        val barSurface = Color(0xFF282A2F)
        VesperPalette(
            isDark = true,
            background = Color(0xFF111318),
            panel = Color(0xFF191C20),
            panelElevated = Color(0xFF24272C),
            panelTranslucent = Color(0xE01D2024),
            glassDock = barSurface.copy(alpha = 0.78f),
            glassDockFallback = barSurface.copy(alpha = 0.96f),
            glassPillActive = Color(0x26FFFFFF),
            glassActionOrb = barSurface.copy(alpha = 0.84f),
            glassShadow = Color(0x33000000),
            accent = accent.accent,
            onAccent = accent.onAccent,
            accentContainer = accent.container,
            onAccentContainer = accent.onContainer,
            textPrimary = Color(0xFFE2E2E9),
            textSecondary = Color(0xFFC4C6D0),
            textMuted = Color(0xFF8E9099),
            trackBackground = Color(0x33E2E2E9),
            trackBuffered = Color(0x5CE2E2E9),
            videoStageBackground = Color(0xFF000000),
            divider = Color(0x33FFFFFF),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
        )
    } else {
        // Native Android Material 3 baseline Light surfaces
        val barSurface = Color(0xFFE7E8EE)
        VesperPalette(
            isDark = false,
            background = Color(0xFFF9F9FF),
            panel = Color(0xFFFFFFFF),
            panelElevated = Color(0xFFEDEDF4),
            panelTranslucent = Color(0xE6F3F3FA),
            glassDock = barSurface.copy(alpha = 0.82f),
            glassDockFallback = barSurface.copy(alpha = 0.96f),
            glassPillActive = Color(0x16191C20),
            glassActionOrb = barSurface.copy(alpha = 0.88f),
            glassShadow = Color(0x1A000000),
            accent = accent.accent,
            onAccent = accent.onAccent,
            accentContainer = accent.container,
            onAccentContainer = accent.onContainer,
            textPrimary = Color(0xFF191C20),
            textSecondary = Color(0xFF44474E),
            textMuted = Color(0xFF74777F),
            trackBackground = Color(0x26191C20),
            trackBuffered = Color(0x47191C20),
            videoStageBackground = Color(0xFF000000),
            divider = Color(0x26191C20),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )
    }
}

val VesperDarkPalette = buildVesperPalette(isDark = true, accentOption = AccentOption.CHAMPAGNE)
val VesperLightPalette = buildVesperPalette(isDark = false, accentOption = AccentOption.CHAMPAGNE)
