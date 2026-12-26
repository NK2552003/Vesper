package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme

/**
 * Primary navigation tabs: Search is merged into Browse so there are 3 focused top-level destinations.
 */
enum class VesperDockTab {
    HOME,
    BROWSE,
    LIBRARY
}

/**
 * Apple-style floating translucent bottom navigation dock + detached Settings orb.
 * - 3 focused tabs (Home, Browse, Library) inside a frosted capsule
 * - Single detached floating circular Settings orb (eliminates repeated Settings buttons across screens)
 * - >= 48.dp touch targets and interruptible spring animations
 */
@Composable
fun VesperGlassDock(
    activeTab: VesperDockTab,
    onSelectTab: (VesperDockTab) -> Unit,
    onActionOrbClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdropState: VesperBackdropState? = null
) {
    val colors = VesperTheme.colors
    val dockShape = RoundedCornerShape(28.dp)

    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("vesper_glass_dock"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .shadow(
                    elevation = 8.dp,
                    shape = dockShape,
                    ambientColor = colors.glassShadow,
                    spotColor = colors.glassShadow
                )
                .clip(dockShape)
                .border(0.75.dp, colors.divider.copy(alpha = 0.32f), dockShape)
        ) {
            VesperBackdropBlurBackground(
                backdropState = backdropState,
                shape = dockShape,
                tintColor = colors.panelElevated.copy(alpha = 0.88f),
                fallbackTintColor = colors.panelElevated.copy(alpha = 0.93f),
                modifier = Modifier.matchParentSize()
            )

            Row(
                modifier = Modifier.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GlassDockItem(
                    icon = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.dock_home),
                    selected = activeTab == VesperDockTab.HOME,
                    onClick = { onSelectTab(VesperDockTab.HOME) },
                    testTag = "dock_tab_home"
                )
                GlassDockItem(
                    icon = Icons.Rounded.Explore,
                    contentDescription = stringResource(R.string.dock_browse),
                    selected = activeTab == VesperDockTab.BROWSE,
                    onClick = { onSelectTab(VesperDockTab.BROWSE) },
                    testTag = "dock_tab_browse"
                )
                GlassDockItem(
                    icon = Icons.Rounded.LibraryMusic,
                    contentDescription = stringResource(R.string.dock_library),
                    selected = activeTab == VesperDockTab.LIBRARY,
                    onClick = { onSelectTab(VesperDockTab.LIBRARY) },
                    testTag = "dock_tab_library"
                )
            }
        }

        // Single detached Settings orb in thumb reach across all main tabs
        VesperFloatingCircleButton(
            icon = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.cd_open_settings),
            tint = colors.textPrimary,
            backdropState = backdropState,
            onClick = onActionOrbClick,
            testTag = "dock_action_orb"
        )
    }
}

/**
 * Adaptive left sidebar navigation for tablets and desktop viewports (>= 720.dp).
 */
@Composable
fun VesperGlassSidebar(
    activeTab: VesperDockTab,
    expanded: Boolean,
    onSelectTab: (VesperDockTab) -> Unit,
    onActionOrbClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val sidebarWidth = if (expanded) 224.dp else 84.dp

    Column(
        modifier = modifier
            .width(sidebarWidth)
            .fillMaxHeight()
            .background(colors.panel)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = spacing.lg)
            .testTag("vesper_glass_sidebar"),
        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier.padding(horizontal = if (expanded) 8.dp else 0.dp)
        ) {
            VesperLogoMark(size = 38.dp)
            if (expanded) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.xl))

        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
            modifier = Modifier.fillMaxWidth()
        ) {
            SidebarNavItem(
                icon = Icons.Rounded.Home,
                label = stringResource(R.string.dock_home),
                expanded = expanded,
                selected = activeTab == VesperDockTab.HOME,
                onClick = { onSelectTab(VesperDockTab.HOME) },
                testTag = "dock_tab_home"
            )
            SidebarNavItem(
                icon = Icons.Rounded.Explore,
                label = stringResource(R.string.dock_browse),
                expanded = expanded,
                selected = activeTab == VesperDockTab.BROWSE,
                onClick = { onSelectTab(VesperDockTab.BROWSE) },
                testTag = "dock_tab_browse"
            )
            SidebarNavItem(
                icon = Icons.Rounded.LibraryMusic,
                label = stringResource(R.string.dock_library),
                expanded = expanded,
                selected = activeTab == VesperDockTab.LIBRARY,
                onClick = { onSelectTab(VesperDockTab.LIBRARY) },
                testTag = "dock_tab_library"
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        SidebarNavItem(
            icon = Icons.Rounded.Settings,
            label = stringResource(R.string.dock_settings),
            expanded = expanded,
            selected = false,
            onClick = onOpenSettings ?: onActionOrbClick,
            testTag = "sidebar_settings_button"
        )
    }
}

@Composable
private fun SidebarNavItem(
    icon: ImageVector,
    label: String,
    expanded: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = VesperTheme.colors
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.accentContainer else Color.Transparent,
        animationSpec = tween(VesperMotion.FastDurationMs),
        label = "sidebar_item_bg"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.textSecondary,
        animationSpec = tween(VesperMotion.FastDurationMs),
        label = "sidebar_item_tint"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(VesperTheme.spacing.itemRadius))
            .background(containerColor)
            .testTag(testTag)
            .semantics {
                this.contentDescription = label
                semanticsSelected = selected
            }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = if (expanded) 14.dp else 0.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier.size(22.dp)
        )
        if (expanded) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.onAccentContainer else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GlassDockItem(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = VesperTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.88f
            selected -> 1.04f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dock_item_scale"
    )

    val pillColor by animateColorAsState(
        targetValue = if (selected) colors.accentContainer else Color.Transparent,
        animationSpec = tween(VesperMotion.FastDurationMs),
        label = "dock_pill_color"
    )

    val iconTint by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.textSecondary,
        animationSpec = tween(VesperMotion.FastDurationMs),
        label = "dock_icon_tint"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .scale(scale)
            .width(56.dp)
            .height(48.dp)
            .clip(CircleShape)
            .background(pillColor)
            .testTag(testTag)
            .semantics {
                this.contentDescription = contentDescription
                semanticsSelected = selected
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colors.accent),
                role = Role.Tab,
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
    }
}
