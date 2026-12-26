package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VesperTheme

/**
 * Pure background-free architectural Vesper emblem:
 * - Zero container box or backdrop fill — floats directly on any surface
 * - Sculpted satin-gold geometric play-aperture silhouette with precision inner prism facet
 * - Automatically adapts to Dark (Champagne Gold) and Light (Brushed Bronze) themes
 */
@Composable
fun VesperLogoMark(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val logoCd = stringResource(R.string.cd_app_logo)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = logoCd }
    ) {
        Canvas(modifier = Modifier.size(size * 0.78f)) {
            val w = this.size.width
            val h = this.size.height

            val outerPath = buildVesperOuterAperturePath(w, h)
            val innerFacetPath = buildVesperInnerFacetPath(w, h)

            val satinGoldBrush = Brush.linearGradient(
                colors = listOf(
                    colors.accent.copy(alpha = 0.96f),
                    colors.accent,
                    colors.accent.copy(alpha = 0.78f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )

            drawPath(
                path = outerPath,
                brush = satinGoldBrush,
                style = Fill
            )
            // Precision architectural inner hollow facet matching background tone cleanly
            drawPath(
                path = innerFacetPath,
                color = colors.background,
                style = Fill
            )
            // Crisp specular rim along the outer aperture contour
            drawPath(
                path = outerPath,
                color = colors.accent,
                style = Stroke(
                    width = (w * 0.045f).coerceAtLeast(1.1f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

/**
 * Shared geometric outer play-aperture contour used by both [VesperLogoMark] and
 * [VesperLaunchAnimationOverlay] so static and animated logos match pixel-for-pixel.
 */
internal fun buildVesperOuterAperturePath(w: Float, h: Float): Path {
    return Path().apply {
        moveTo(w * 0.20f, h * 0.14f)
        quadraticTo(w * 0.20f, h * 0.08f, w * 0.26f, h * 0.11f)
        lineTo(w * 0.86f, h * 0.46f)
        quadraticTo(w * 0.92f, h * 0.50f, w * 0.86f, h * 0.54f)
        lineTo(w * 0.26f, h * 0.89f)
        quadraticTo(w * 0.20f, h * 0.92f, w * 0.20f, h * 0.86f)
        close()
    }
}

/**
 * Shared inner architectural prism facet contour carved cleanly inside the Vesper mark.
 */
internal fun buildVesperInnerFacetPath(w: Float, h: Float): Path {
    return Path().apply {
        moveTo(w * 0.35f, h * 0.34f)
        lineTo(w * 0.63f, h * 0.50f)
        lineTo(w * 0.35f, h * 0.66f)
        close()
    }
}
