package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lightweight backdrop state token retained for floating surfaces.
 * Avoids per-frame offscreen GraphicsLayer recording & GPU RenderEffect blur passes
 * so scrolling, folder navigation, and slide-up/down player transitions stay locked at 60–120fps.
 */
@Stable
class VesperBackdropState internal constructor()

@Composable
fun rememberVesperBackdropState(): VesperBackdropState {
    return remember { VesperBackdropState() }
}

/**
 * Zero-overhead pass-through modifier (no offscreen full-screen layer re-recording per scroll pixel).
 */
fun Modifier.vesperBackdropSource(
    state: VesperBackdropState?
): Modifier = this

/**
 * Draws a crisp, zero-lag translucent frosted surface background for floating overlays
 * (top headers, bottom dock, action orb, and mini player).
 */
@Composable
fun VesperBackdropBlurBackground(
    backdropState: VesperBackdropState?,
    shape: Shape,
    tintColor: Color,
    fallbackTintColor: Color,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 20.dp
) {
    // Use high-legibility translucent tinted surface with zero per-frame GPU blur overhead
    val effectiveColor = if (fallbackTintColor.alpha >= tintColor.alpha) {
        fallbackTintColor.copy(alpha = fallbackTintColor.alpha.coerceIn(0.84f, 0.94f))
    } else {
        tintColor.copy(alpha = tintColor.alpha.coerceIn(0.84f, 0.94f))
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(effectiveColor)
    )
}
