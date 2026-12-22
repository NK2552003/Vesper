package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
 * Floating frosted-glass top header matching [VesperGlassDock].
 *
 * - Displays heading on the left and icon-only actions on the right inside a real-time
 *   blurred glass pill (powered by [VesperBackdropBlurBackground]) so scrolling content
 *   softly blurs right underneath.
 * - On scroll (or when expanded content such as Search is open), smoothly compacts subtitle
 *   and elevates shadow depth using system-aligned Material 3 spacing, margins, and radii.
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

    val isElevated = isScrolled || isExpanded
    val cornerRadius by animateDpAsState(
        targetValue = if (isExpanded) spacing.cardRadius + spacing.xs else spacing.controlBarRadius,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "header_corner_radius"
    )
    val shadowElevation by animateDpAsState(
        targetValue = if (isElevated) 3.dp else 1.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "header_shadow"
    )
    val innerVerticalPadding by animateDpAsState(
        targetValue = if (isElevated) spacing.xxs else spacing.xs,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "header_inner_pad_v"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = spacing.screenMargin, vertical = spacing.xs),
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
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .testTag(headerTestTag)
        ) {
            // Clean Android surface color + backdrop blur only (no gradient/glass shine)
            VesperBackdropBlurBackground(
                backdropState = backdropState,
                shape = shape,
                tintColor = colors.glassDock,
                fallbackTintColor = colors.glassDockFallback,
                blurRadius = 20.dp,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md, vertical = innerVerticalPadding)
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
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        if (leading != null) {
                            leading()
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = if (isElevated) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.headlineSmall
                                },
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                            AnimatedVisibility(
                                visible = !subtitle.isNullOrBlank() && !isElevated,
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
                                .padding(top = spacing.xs, bottom = spacing.xxs),
                            content = expandedContent
                        )
                    }
                }
            }
        }
    }
}
