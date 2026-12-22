package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Holds a live GPU [GraphicsLayer] recording of scrollable content so floating Android bars
 * (top header, bottom navigation bar, action button, and mini player) can apply a clean
 * background blur behind a flat Android surface color — with zero gradients or glass gloss.
 *
 * Surfaces calling [VesperBackdropBlurBackground] must be siblings drawn *above* the
 * composable marked with [vesperBackdropSource], never descendants of it.
 */
@Stable
class VesperBackdropState internal constructor(
    internal val contentLayer: GraphicsLayer
) {
    internal var sourceOriginInRoot by mutableStateOf(Offset.Zero)
    internal var hasRecordedContent by mutableStateOf(false)
}

@Composable
fun rememberVesperBackdropState(): VesperBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { VesperBackdropState(layer) }
}

/**
 * Marks a container (e.g., a screen's scrollable body or the root pager) as the live source
 * whose pixels are sampled and blurred behind sibling floating surfaces.
 */
fun Modifier.vesperBackdropSource(
    state: VesperBackdropState?
): Modifier = if (state == null) {
    this
} else {
    this
        .onGloballyPositioned { coords ->
            state.sourceOriginInRoot = coords.positionInRoot()
        }
        .drawWithContent {
            if (size.width > 0f && size.height > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                state.contentLayer.record {
                    this@drawWithContent.drawContent()
                }
                state.hasRecordedContent = true
                drawLayer(state.contentLayer)
            } else {
                drawContent()
            }
        }
}

/**
 * Draws a clean Android surface background with real-time backdrop blur and pure solid/translucent
 * color tint only — strictly zero gradients and zero glass shine.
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
    val blurRadiusPx = with(LocalDensity.current) { blurRadius.toPx() }
    var surfaceOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .clip(shape)
            .onGloballyPositioned { coords ->
                surfaceOriginInRoot = coords.positionInRoot()
            }
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropState != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        clip = true
                        if (blurRadiusPx > 0f) {
                            renderEffect = BlurEffect(
                                radiusX = blurRadiusPx,
                                radiusY = blurRadiusPx,
                                edgeTreatment = TileMode.Clamp
                            )
                        }
                    }
                    .drawBehind {
                        if (backdropState.hasRecordedContent && size.width > 0f && size.height > 0f) {
                            val dx = backdropState.sourceOriginInRoot.x - surfaceOriginInRoot.x
                            val dy = backdropState.sourceOriginInRoot.y - surfaceOriginInRoot.y
                            translate(left = dx, top = dy) {
                                runCatching {
                                    drawLayer(backdropState.contentLayer)
                                }
                            }
                        }
                    }
            )
            // Pure flat Android background color tint — no gradients
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(tintColor)
            )
        } else {
            // Pure flat Android background color fallback — no gradients
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(fallbackTintColor)
            )
        }
    }
}
