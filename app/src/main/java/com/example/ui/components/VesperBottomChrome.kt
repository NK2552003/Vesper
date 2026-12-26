package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Shared shape for every main media card (album art + title + subtitle):
 * Only the top corners are rounded to align with the artwork, while the bottom corners
 * stay sharp (0.dp) so card titles and subtitles are never clipped at the lower edge.
 * Artwork inside each card retains its own corner radius and border unchanged.
 */
fun vesperMediaCardShape(topRadius: Dp = 14.dp): RoundedCornerShape =
    RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = 0.dp,
        bottomEnd = 0.dp
    )

/**
 * Pure, non-tappable Apple-style top content title bar.
 * Respects status bar safe area and contains zero interactive controls so all actions stay at the bottom.
 */
@Composable
fun VesperTopTitleHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    maxWidth: Dp = 1080.dp,
    horizontalPadding: Dp = VesperTheme.spacing.screenMargin,
    headerTestTag: String = "vesper_top_title_header"
) {
    val colors = VesperTheme.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = horizontalPadding, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth)
                .testTag(headerTestTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (leading != null) {
                leading()
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Floating circular translucent button matching Vesper's Glass Dock aesthetic.
 * Guaranteed >= 48.dp touch target (56.dp outer orb), hairline border, soft shadow,
 * and interruptible spring press feedback.
 */
@Composable
fun VesperFloatingCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    size: Dp = 56.dp,
    iconSize: Dp = 22.dp,
    backdropState: VesperBackdropState? = null,
    testTag: String? = null
) {
    val colors = VesperTheme.colors
    val resolvedTint = tint ?: colors.textPrimary
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "floating_circle_btn_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = colors.glassShadow,
                spotColor = colors.glassShadow
            )
            .clip(CircleShape)
            .border(0.75.dp, colors.divider.copy(alpha = 0.32f), CircleShape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colors.accent),
                role = Role.Button,
                onClick = onClick
            )
    ) {
        VesperBackdropBlurBackground(
            backdropState = backdropState,
            shape = CircleShape,
            tintColor = colors.panelElevated.copy(alpha = 0.88f),
            fallbackTintColor = colors.panelElevated.copy(alpha = 0.93f),
            modifier = Modifier.matchParentSize()
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Convenience floating circular Back button styled to match the Glass Dock,
 * positioned at the bottom-left on Settings and detail screens.
 */
@Composable
fun VesperFloatingBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdropState: VesperBackdropState? = null,
    testTag: String = "floating_back_button"
) {
    VesperFloatingCircleButton(
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = stringResource(R.string.cd_back),
        onClick = onClick,
        tint = VesperTheme.colors.textPrimary,
        backdropState = backdropState,
        testTag = testTag,
        modifier = modifier
    )
}

/**
 * Translucent floating capsule container matching the Glass Dock for bottom action groups,
 * filters, and toolbars within thumb reach.
 */
@Composable
fun VesperFloatingCapsuleBar(
    modifier: Modifier = Modifier,
    backdropState: VesperBackdropState? = null,
    horizontalPadding: Dp = 6.dp,
    verticalPadding: Dp = 4.dp,
    content: @Composable RowScope.() -> Unit
) {
    val colors = VesperTheme.colors
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = colors.glassShadow,
                spotColor = colors.glassShadow
            )
            .clip(shape)
            .border(0.75.dp, colors.divider.copy(alpha = 0.32f), shape)
    ) {
        VesperBackdropBlurBackground(
            backdropState = backdropState,
            shape = shape,
            tintColor = colors.panelElevated.copy(alpha = 0.88f),
            fallbackTintColor = colors.panelElevated.copy(alpha = 0.93f),
            modifier = Modifier.matchParentSize()
        )
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = content
        )
    }
}

/**
 * Compact 48x48dp circular icon button designed to live inside a [VesperFloatingCapsuleBar].
 */
@Composable
fun VesperFloatingCapsuleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    tint: Color? = null,
    testTag: String? = null
) {
    val colors = VesperTheme.colors
    val resolvedTint = tint ?: if (active) colors.accent else colors.textPrimary
    val bgColor = if (active) colors.accentContainer else Color.Transparent

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bgColor)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resolvedTint,
            modifier = Modifier.size(21.dp)
        )
    }
}

/**
 * Smooth hide/reveal animated wrapper for floating bottom controls.
 */
@Composable
fun VesperFloatingReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ) + slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) { it / 2 },
        exit = fadeOut(
            animationSpec = spring(stiffness = Spring.StiffnessMedium)
        ) + slideOutVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) { it / 2 },
        modifier = modifier
    ) {
        content()
    }
}

/**
 * Standard bottom-first floating chrome bar for screens:
 * Places a bottom-left floating Back button (when [onBack] is non-null) and optional
 * bottom-right floating actions, respecting navigation bar insets, IME keyboard, and dock/mini-player offset.
 */
@Composable
fun VesperBottomFloatingBar(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    bottomExtraPadding: Dp = 0.dp,
    backdropState: VesperBackdropState? = null,
    onBack: (() -> Unit)? = null,
    backTestTag: String = "floating_back_button",
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val spacing = VesperTheme.spacing

    VesperFloatingReveal(
        visible = visible,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(
                start = spacing.screenMargin,
                end = spacing.screenMargin,
                bottom = 12.dp + bottomExtraPadding
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (onBack != null) {
                VesperFloatingBackButton(
                    onClick = onBack,
                    backdropState = backdropState,
                    testTag = backTestTag
                )
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            if (trailingContent != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    content = trailingContent
                )
            }
        }
    }
}

/**
 * Computes scroll-responsive visibility for floating controls on a [LazyListState]:
 * hides gently when scrolling down past the first item, and reveals immediately when scrolling up
 * or near the top.
 */
@Composable
fun rememberFloatingChromeVisible(listState: LazyListState): State<Boolean> {
    val visible = remember { mutableStateOf(true) }
    var prevIndex by remember { mutableIntStateOf(0) }
    var prevOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                if (index == 0 && offset <= 24) {
                    visible.value = true
                } else {
                    val scrollingDown = index > prevIndex || (index == prevIndex && offset > prevOffset + 14)
                    val scrollingUp = index < prevIndex || (index == prevIndex && offset < prevOffset - 10)
                    if (scrollingDown) {
                        visible.value = false
                    } else if (scrollingUp) {
                        visible.value = true
                    }
                }
                prevIndex = index
                prevOffset = offset
            }
    }
    return visible
}

/**
 * Computes scroll-responsive visibility for floating controls on a [LazyGridState].
 */
@Composable
fun rememberFloatingChromeVisible(gridState: LazyGridState): State<Boolean> {
    val visible = remember { mutableStateOf(true) }
    var prevIndex by remember { mutableIntStateOf(0) }
    var prevOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(gridState) {
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                if (index == 0 && offset <= 24) {
                    visible.value = true
                } else {
                    val scrollingDown = index > prevIndex || (index == prevIndex && offset > prevOffset + 14)
                    val scrollingUp = index < prevIndex || (index == prevIndex && offset < prevOffset - 10)
                    if (scrollingDown) {
                        visible.value = false
                    } else if (scrollingUp) {
                        visible.value = true
                    }
                }
                prevIndex = index
                prevOffset = offset
            }
    }
    return visible
}

/**
 * Computes scroll-responsive visibility for floating controls on a [ScrollState].
 */
@Composable
fun rememberFloatingChromeVisible(scrollState: ScrollState): State<Boolean> {
    val visible = remember { mutableStateOf(true) }
    var prevValue by remember { mutableIntStateOf(0) }

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.value }
            .distinctUntilChanged()
            .collect { value ->
                if (value <= 24) {
                    visible.value = true
                } else if (value > prevValue + 16) {
                    visible.value = false
                } else if (value < prevValue - 10) {
                    visible.value = true
                }
                prevValue = value
            }
    }
    return visible
}

/**
 * Standard vertical clearance needed above the shell dock / mini-player when floating screen controls
 * sit inside a main shell tab or overlay.
 */
fun vesperShellBottomOffset(
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean
): Dp = when {
    hasLeftSidebar && hasMiniPlayer -> 90.dp
    hasLeftSidebar -> 0.dp
    hasMiniPlayer -> 148.dp
    else -> 80.dp
}

/**
 * Clean Apple-style action row inside bottom sheets (`ModalBottomSheet`).
 */
@Composable
fun VesperBottomSheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    selected: Boolean = false,
    destructive: Boolean = false,
    testTag: String? = null
) {
    val colors = VesperTheme.colors
    val tint = when {
        destructive -> colors.error
        selected -> colors.accent
        else -> colors.textPrimary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.accentContainer.copy(alpha = 0.55f) else Color.Transparent)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (destructive) colors.error else if (selected) colors.accent else colors.textSecondary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun VesperBottomSheetSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = VesperTheme.colors.textMuted,
        modifier = modifier.padding(start = 14.dp, top = 12.dp, bottom = 6.dp)
    )
}
