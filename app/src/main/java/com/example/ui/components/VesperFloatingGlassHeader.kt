package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VesperTheme

/**
 * Unified floating Android top header capsule:
 * - Clean and completely transparent at the top of a screen (blending with page background)
 * - Smoothly morphs into a mathematically concentric 28.dp-radius floating capsule pill on scroll
 *   (exact 4.dp ring around 48.dp circular icon buttons: 28dp - 4dp = 24dp button radius)
 * - Uses consistent 24.dp rounded card shape when expanded with inline Search, matching all
 *   other floating Vesper overlays (Mini Player, Glass Dock, and dialogs)
 */
@Composable
fun VesperFloatingGlassHeader(
    title: String,
    isScrolled: Boolean,
    modifier: Modifier = Modifier,
    backdropState: VesperBackdropState? = null,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    leadingIsIconButton: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    isExpanded: Boolean = false,
    expandedContent: (@Composable ColumnScope.() -> Unit)? = null,
    maxWidth: Dp = 1080.dp,
    headerTestTag: String = "vesper_floating_header"
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    val showFloating = isScrolled || isExpanded
    val fastSpec = tween<Dp>(durationMillis = 180, easing = FastOutSlowInEasing)

    // Uniform floating geometry:
    // - Collapsed floating pill = 28.dp true capsule (56.dp height = 48.dp icon + 4.dp top/bottom)
    // - Expanded search overlay = 24.dp unified floating card radius
    val cornerRadius by animateDpAsState(
        targetValue = when {
            isExpanded -> 24.dp
            showFloating -> 28.dp
            else -> 0.dp
        },
        animationSpec = fastSpec,
        label = "header_corner_radius"
    )
    val shadowElevation by animateDpAsState(
        targetValue = if (showFloating) 6.dp else 0.dp,
        animationSpec = fastSpec,
        label = "header_shadow"
    )
    val outerHorizontalPadding by animateDpAsState(
        targetValue = if (showFloating) 12.dp else spacing.screenMargin,
        animationSpec = fastSpec,
        label = "header_outer_pad_h"
    )
    val outerTopPadding by animateDpAsState(
        targetValue = if (showFloating) 6.dp else 14.dp,
        animationSpec = fastSpec,
        label = "header_outer_pad_top"
    )
    // Concentric circular symmetry:
    // - If leading is a 48.dp IconButton (like Back in secondary folder header), use 4.dp start/end
    //   so both ends have identical 4.dp concentric rings inside the 28.dp pill capsule!
    // - If leading is absent or a small logo, give balanced 16.dp start and 4.dp end.
    val innerStartPadding by animateDpAsState(
        targetValue = when {
            !showFloating -> 0.dp
            leadingIsIconButton -> 4.dp
            leading != null -> 12.dp
            else -> 16.dp
        },
        animationSpec = fastSpec,
        label = "header_inner_pad_start"
    )
    val innerEndPadding by animateDpAsState(
        targetValue = if (showFloating) 4.dp else 0.dp,
        animationSpec = fastSpec,
        label = "header_inner_pad_end"
    )
    val innerVerticalPadding by animateDpAsState(
        targetValue = if (showFloating) 4.dp else 0.dp,
        animationSpec = fastSpec,
        label = "header_inner_pad_v"
    )
    val floatingBgAlpha by animateFloatAsState(
        targetValue = if (showFloating) 1f else 0f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "header_bg_alpha"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = outerHorizontalPadding,
                end = outerHorizontalPadding,
                top = outerTopPadding,
                bottom = 4.dp
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth)
                .shadow(
                    elevation = shadowElevation,
                    shape = shape,
                    ambientColor = colors.glassShadow,
                    spotColor = colors.glassShadow
                )
                .clip(shape)
                .then(
                    if (floatingBgAlpha > 0.05f) {
                        Modifier.border(
                            width = 0.7.dp,
                            color = colors.divider.copy(alpha = 0.30f * floatingBgAlpha),
                            shape = shape
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag(headerTestTag)
        ) {
            if (floatingBgAlpha > 0.01f) {
                VesperBackdropBlurBackground(
                    backdropState = backdropState,
                    shape = shape,
                    tintColor = colors.panelElevated.copy(alpha = 0.88f),
                    fallbackTintColor = colors.panelElevated.copy(alpha = 0.92f),
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(floatingBgAlpha)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = innerStartPadding,
                        end = innerEndPadding,
                        top = innerVerticalPadding,
                        bottom = innerVerticalPadding
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (leadingIsIconButton) 2.dp else 10.dp)
                    ) {
                        if (leading != null) {
                            leading()
                        }
                        if (title.isNotBlank() || !subtitle.isNullOrBlank()) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp)
                            ) {
                                if (title.isNotBlank()) {
                                    Text(
                                        text = title,
                                        style = if (showFloating) {
                                            MaterialTheme.typography.titleMedium
                                        } else {
                                            MaterialTheme.typography.titleLarge
                                        },
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                }
                                AnimatedVisibility(
                                    visible = !subtitle.isNullOrBlank() && !showFloating,
                                    enter = expandVertically(tween(150)) + fadeIn(tween(150)),
                                    exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                                ) {
                                    Text(
                                        text = subtitle.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        content = actions
                    )
                }

                if (expandedContent != null) {
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) +
                            fadeIn(tween(150)),
                        exit = shrinkVertically(tween(160, easing = FastOutSlowInEasing)) +
                            fadeOut(tween(120))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (leadingIsIconButton) 8.dp else 0.dp,
                                    end = 8.dp,
                                    top = 4.dp,
                                    bottom = 6.dp
                                ),
                            content = expandedContent
                        )
                    }
                }
            }
        }
    }
}
