package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme

/**
 * Compact Android top header that stays completely clean and transparent at the top of a screen
 * (blending seamlessly with the page background), and smoothly morphs into a floating blurred
 * pill with heading on the left and icons on the right when the user scrolls down or expands
 * an inline control (such as Search).
 */
@Composable
fun VesperFloatingGlassHeader(
    title: String,
    isScrolled: Boolean,
    modifier: Modifier = Modifier,
    backdropState: VesperBackdropState? = null,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    isExpanded: Boolean = false,
    expandedContent: (@Composable ColumnScope.() -> Unit)? = null,
    maxWidth: Dp = 1080.dp,
    headerTestTag: String = "vesper_floating_header"
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    val showFloating = isScrolled || isExpanded
    val cornerRadius by animateDpAsState(
        targetValue = when {
            isExpanded -> spacing.cardRadius + spacing.xxs
            showFloating -> spacing.controlBarRadius
            else -> 0.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "header_corner_radius"
    )
    val shadowElevation by animateDpAsState(
        targetValue = if (showFloating) 3.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "header_shadow"
    )
    val outerHorizontalPadding by animateDpAsState(
        targetValue = if (showFloating) spacing.sm else spacing.screenMargin,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "header_outer_pad_h"
    )
    val outerTopPadding by animateDpAsState(
        targetValue = if (showFloating) spacing.xxs else spacing.md,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "header_outer_pad_top"
    )
    val innerHorizontalPadding by animateDpAsState(
        targetValue = if (showFloating) spacing.md else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "header_inner_pad_h"
    )
    val floatingBgAlpha by animateFloatAsState(
        targetValue = if (showFloating) 1f else 0f,
        animationSpec = tween(VesperMotion.FastDurationMs),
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
                bottom = spacing.xxs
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
                            width = 0.6.dp,
                            color = colors.divider.copy(alpha = 0.24f * floatingBgAlpha),
                            shape = shape
                        )
                    } else {
                        Modifier
                    }
                )
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .testTag(headerTestTag)
        ) {
            // Transparent at top so background matches screen cleanly; translucent frosted pill on scroll
            if (floatingBgAlpha > 0.01f) {
                VesperBackdropBlurBackground(
                    backdropState = backdropState,
                    shape = shape,
                    tintColor = colors.background.copy(alpha = 0.54f),
                    fallbackTintColor = colors.background.copy(alpha = 0.72f),
                    blurRadius = 22.dp,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(floatingBgAlpha)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = innerHorizontalPadding, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = spacing.touchTargetMin),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        if (leading != null) {
                            leading()
                        }
                        Column(modifier = Modifier.weight(1f)) {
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
                            AnimatedVisibility(
                                visible = !subtitle.isNullOrBlank() && !showFloating,
                                enter = expandVertically(tween(VesperMotion.FastDurationMs)) +
                                    fadeIn(tween(VesperMotion.FastDurationMs)),
                                exit = shrinkVertically(tween(VesperMotion.FastDurationMs)) +
                                    fadeOut(tween(VesperMotion.FastDurationMs))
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        content = actions
                    )
                }

                if (expandedContent != null) {
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) + fadeIn(tween(VesperMotion.FastDurationMs)),
                        exit = shrinkVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ) + fadeOut(tween(VesperMotion.FastDurationMs))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = spacing.xxs, bottom = spacing.xs),
                            content = expandedContent
                        )
                    }
                }
            }
        }
    }
}
