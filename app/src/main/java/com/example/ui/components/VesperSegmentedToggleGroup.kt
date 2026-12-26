package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VesperTheme

data class SegmentedToggleOption<T>(
    val value: T,
    val label: String,
    val testTag: String
)

/**
 * Unified, mathematically concentric filter/choice pill used everywhere in Vesper
 * (Home media filters, Folder 4K/8K/HD/Long chips, Settings speed/style chips).
 *
 * - Reserves full 48.dp accessible touch target OUTSIDE the visual pill so border and active fill
 *   always share the exact same 36.dp height and 18.dp true-capsule corner radius.
 * - Uses symmetric 16.dp horizontal padding and optical vertical centering for zero padding drift.
 */
@Composable
fun VesperFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    unselectedContainerColor: Color = Color.Transparent,
    showUnselectedBorder: Boolean = true
) {
    val colors = VesperTheme.colors
    val interactionSource = remember(testTag) { MutableInteractionSource() }
    val pillShape = RoundedCornerShape(18.dp)

    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.accent else unselectedContainerColor,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "pill_bg_$testTag"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.textSecondary,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "pill_fg_$testTag"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> colors.accent
            showUnselectedBorder -> colors.divider.copy(alpha = 0.34f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "pill_border_$testTag"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { semanticsSelected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .height(36.dp)
                .clip(pillShape)
                .background(bgColor, pillShape)
                .then(
                    if (borderColor != Color.Transparent) {
                        Modifier.border(width = 0.8.dp, color = borderColor, shape = pillShape)
                    } else {
                        Modifier
                    }
                )
                .indication(interactionSource, ripple(bounded = true, color = colors.accent))
                .padding(horizontal = if (leadingIcon != null) 13.dp else 16.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact single-choice segmented toggle group inside one unified concentric pill track.
 * - Outer track: 40.dp height, 20.dp capsule radius
 * - Inner active pill: 34.dp height, 17.dp capsule radius with exact 3.dp concentric inset all around
 * - Preserves full 48.dp touch targets cleanly without distorting pill roundness
 */
@Composable
fun <T> VesperSegmentedToggleGroup(
    options: List<SegmentedToggleOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = VesperTheme.colors.panelElevated
) {
    val colors = VesperTheme.colors
    val outerShape = RoundedCornerShape(20.dp)
    val segmentShape = RoundedCornerShape(17.dp)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        // Concentric 40.dp capsule track (20.dp radius)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(outerShape)
                .background(containerColor, outerShape)
                .border(0.7.dp, colors.divider.copy(alpha = 0.24f), outerShape)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = option.value == selectedValue
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accent else Color.Transparent,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "segment_bg_${option.testTag}"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onAccent else colors.textSecondary,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "segment_fg_${option.testTag}"
                )
                val interactionSource = remember(option.testTag) { MutableInteractionSource() }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .semantics { semanticsSelected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { onSelect(option.value) }
                        )
                        .testTag(option.testTag)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(segmentShape)
                            .background(bgColor, segmentShape)
                            .indication(interactionSource, ripple(bounded = true, color = colors.accent))
                            .padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
