package com.example.ui.theme

import androidx.compose.material3.Typography

/**
 * Android / Material 3 system default typography scale.
 * Uses the platform default font family and system default sizes/line-heights so every text
 * element scales natively with the user's Android system font and display size settings.
 * Tabular numerals (`tnum`) are enabled on `labelMedium` so playback timecodes stay steady.
 */
private val SystemDefaultTypography = Typography()

val VesperTypography = Typography(
    displayLarge = SystemDefaultTypography.displayLarge,
    displayMedium = SystemDefaultTypography.displayMedium,
    displaySmall = SystemDefaultTypography.displaySmall,
    headlineLarge = SystemDefaultTypography.headlineLarge,
    headlineMedium = SystemDefaultTypography.headlineMedium,
    headlineSmall = SystemDefaultTypography.headlineSmall,
    titleLarge = SystemDefaultTypography.titleLarge,
    titleMedium = SystemDefaultTypography.titleMedium,
    titleSmall = SystemDefaultTypography.titleSmall,
    bodyLarge = SystemDefaultTypography.bodyLarge,
    bodyMedium = SystemDefaultTypography.bodyMedium,
    bodySmall = SystemDefaultTypography.bodySmall,
    labelLarge = SystemDefaultTypography.labelLarge,
    labelMedium = SystemDefaultTypography.labelMedium.copy(
        fontFeatureSettings = "tnum"
    ),
    labelSmall = SystemDefaultTypography.labelSmall
)
