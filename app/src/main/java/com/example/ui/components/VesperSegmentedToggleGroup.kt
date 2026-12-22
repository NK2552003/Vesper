package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
 * Single-choice segmented toggle group inside one unified pill track (iOS 27 / M3 feel).
 * Ideal for compact fixed choices like Theme Mode (System | Dark | Light) or Skip Length.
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
    val spacing = VesperTheme.spacing
    val outerShape = RoundedCornerShape(spacing.itemRadius)
    val segmentShape = RoundedCornerShape(spacing.chipRadius)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(containerColor)
            .padding(spacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = option.value == selectedValue
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) colors.accent else Color.Transparent,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "segment_bg_${option.testTag}"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) colors.onAccent else colors.textSecondary,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "segment_fg_${option.testTag}"
            )
            val interactionSource = remember(option.testTag) {
                androidx.compose.foundation.interaction.MutableInteractionSource()
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(segmentShape)
                    .background(bgColor)
                    .semantics { semanticsSelected = isSelected }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = colors.accent),
                        role = Role.RadioButton,
                        onClick = { onSelect(option.value) }
                    )
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag(option.testTag)
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
