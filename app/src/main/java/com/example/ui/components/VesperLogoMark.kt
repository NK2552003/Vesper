package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VesperTheme

/**
 * Minimal architectural Vesper emblem rendered cleanly without borders or gradients.
 * Automatically adapts to Dark (Champagne Gold) and Light (Brushed Bronze) themes.
 */
@Composable
fun VesperLogoMark(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val logoCd = stringResource(R.string.cd_app_logo)
    val radius = (size.value * 0.28f).dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(colors.accentContainer)
            .semantics { contentDescription = logoCd }
    ) {
        Canvas(modifier = Modifier.size(size * 0.48f)) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.18f, h * 0.10f)
                lineTo(w * 0.90f, h * 0.50f)
                lineTo(w * 0.18f, h * 0.90f)
                close()
            }
            drawPath(
                path = path,
                color = colors.accent,
                style = Fill
            )
            // Subtle architectural cut line inside the emblem
            drawRoundRect(
                color = colors.accentContainer,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.14f, h * 0.38f),
                size = androidx.compose.ui.geometry.Size(w * 0.16f, h * 0.24f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
        }
    }
}
