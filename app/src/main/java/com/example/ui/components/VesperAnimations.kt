package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VesperMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Smooth item-wise staggered entrance reveal (fade + gentle 12.dp vertical lift).
 * Stagger is capped cleanly so large grids/lists remain responsive during fast scrolls.
 */
@Composable
fun VesperStaggeredReveal(
    index: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val alpha = remember { Animatable(if (enabled) 0f else 1f) }
    val slideOffsetPx = with(LocalDensity.current) { 12.dp.toPx() }
    val translationY = remember { Animatable(if (enabled) slideOffsetPx else 0f) }

    LaunchedEffect(enabled) {
        if (!enabled) {
            alpha.snapTo(1f)
            translationY.snapTo(0f)
            return@LaunchedEffect
        }
        val staggerMs = (index.coerceIn(0, 7) * 32L)
        if (staggerMs > 0L) delay(staggerMs)
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = VesperMotion.StandardDurationMs,
                    easing = FastOutSlowInEasing
                )
            )
        }
        launch {
            translationY.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = VesperMotion.EmphasizedDurationMs,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = translationY.value
        }
    ) {
        content()
    }
}

/**
 * Smooth vertical expand/collapse + fade container for appearing/dismissing sections and banners.
 */
@Composable
fun VesperSectionReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(VesperMotion.StandardDurationMs, easing = FastOutSlowInEasing)) +
            expandVertically(tween(VesperMotion.EmphasizedDurationMs, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(VesperMotion.FastDurationMs)) +
            shrinkVertically(tween(VesperMotion.StandardDurationMs, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        content()
    }
}
