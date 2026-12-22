package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.SubtitleStylePreset
import com.example.ui.theme.VesperMotion

/**
 * High-contrast live subtitle renderer supporting all user-selectable style presets,
 * live text color swatches, and customizable font size.
 */
@Composable
fun SubtitleOverlay(
    cueTexts: List<String>,
    enabled: Boolean,
    fontSizeSp: Float,
    subtitleStyle: SubtitleStylePreset,
    controlsVisible: Boolean,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
    subtitleColor: SubtitleColorOption = SubtitleColorOption.WHITE
) {
    val combinedText = cueTexts.joinToString("\n").trim()
    val bottomPadding by animateDpAsState(
        targetValue = if (controlsVisible) 156.dp else 32.dp,
        animationSpec = tween(VesperMotion.StandardDurationMs),
        label = "subtitle_bottom_offset"
    )

    val bgColor = when (subtitleStyle) {
        SubtitleStylePreset.MINIMAL -> Color(0xBD0C0C0E)
        SubtitleStylePreset.CINEMA -> Color.Transparent
        SubtitleStylePreset.HIGH_CONTRAST -> Color(0xFF000000)
        SubtitleStylePreset.WARM_GOLD -> Color(0xEB0C0C0E)
    }
    val textColor = if (subtitleColor != SubtitleColorOption.WHITE) {
        subtitleColor.swatchColor
    } else when (subtitleStyle) {
        SubtitleStylePreset.MINIMAL -> Color(0xFFF5F4F0)
        SubtitleStylePreset.CINEMA -> Color(0xFFFFFFFF)
        SubtitleStylePreset.HIGH_CONTRAST -> Color(0xFFFFFFFF)
        SubtitleStylePreset.WARM_GOLD -> Color(0xFFEAD8B5)
    }
    val shadow = if (subtitleStyle == SubtitleStylePreset.CINEMA) {
        Shadow(color = Color.Black, blurRadius = 10f)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (!isFullscreen) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 24.dp)
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = enabled && combinedText.isNotEmpty(),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .background(
                        color = bgColor,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("subtitle_overlay_text")
            ) {
                Text(
                    text = combinedText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.32f).sp,
                        fontWeight = if (subtitleStyle == SubtitleStylePreset.HIGH_CONTRAST) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        },
                        shadow = shadow
                    ),
                    color = textColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
