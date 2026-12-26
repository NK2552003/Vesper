package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VesperTheme

enum class VesperIllustrationKind {
    EMPTY_MEDIA,
    EMPTY_LIBRARY,
    EMPTY_NETWORK,
    ERROR_PLAYBACK
}

/**
 * Shared architectural Empty / Error / Loading state surfaces with bespoke geometric
 * theme-adaptive vector illustrations (adapting automatically to Dark/Light mode and
 * all 5 luxury accents without borders or gradients).
 */
@Composable
fun VesperEmptyStateCard(
    illustration: VesperIllustrationKind,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    actionTestTag: String = "state_primary_action",
    onActionClick: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    secondaryActionIcon: ImageVector? = null,
    secondaryActionTestTag: String = "state_secondary_action",
    onSecondaryActionClick: (() -> Unit)? = null,
    fillFullHeight: Boolean = false
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val hasSecondary = secondaryActionLabel != null && onSecondaryActionClick != null

    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(spacing.panelRadius),
        modifier = modifier
            .widthIn(max = if (fillFullHeight) 760.dp else 460.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = if (fillFullHeight) spacing.xl else spacing.cardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            VesperStateIllustration(
                kind = illustration,
                modifier = Modifier.size(width = 132.dp, height = 92.dp)
            )

            Spacer(modifier = Modifier.height(spacing.md))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(spacing.xs))

            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(spacing.lg))
                Button(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                    modifier = Modifier
                        .then(if (hasSecondary) Modifier.fillMaxWidth() else Modifier)
                        .heightIn(min = 50.dp)
                        .testTag(actionTestTag)
                ) {
                    if (actionIcon != null) {
                        Icon(
                            imageVector = actionIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (secondaryActionLabel != null && onSecondaryActionClick != null) {
                Spacer(modifier = Modifier.height(spacing.sm))
                androidx.compose.material3.FilledTonalButton(
                    onClick = onSecondaryActionClick,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.panelElevated,
                        contentColor = colors.textPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag(secondaryActionTestTag)
                ) {
                    if (secondaryActionIcon != null) {
                        Icon(
                            imageVector = secondaryActionIcon,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = secondaryActionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun VesperLoadingStateCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(spacing.panelRadius),
        modifier = modifier
            .widthIn(max = 380.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            CircularProgressIndicator(
                color = colors.accent,
                trackColor = colors.panelElevated,
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun VesperStateIllustration(
    kind: VesperIllustrationKind,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val primary = colors.accent
    val surface = colors.panelElevated
    val muted = colors.textMuted
    val error = colors.error

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            when (kind) {
                VesperIllustrationKind.EMPTY_MEDIA -> {
                    // Architectural film frame + acoustic wave bars + chamfered play prism
                    drawRoundRect(
                        color = surface,
                        topLeft = Offset(w * 0.14f, h * 0.12f),
                        size = Size(w * 0.72f, h * 0.76f),
                        cornerRadius = CornerRadius(h * 0.22f, h * 0.22f)
                    )
                    // Minimal cinema aperture ring
                    drawCircle(
                        color = primary.copy(alpha = 0.20f),
                        radius = h * 0.25f,
                        center = Offset(cx, cy)
                    )
                    val playPath = Path().apply {
                        val r = h * 0.13f
                        moveTo(cx - r * 0.45f, cy - r * 0.85f)
                        lineTo(cx + r * 0.95f, cy)
                        lineTo(cx - r * 0.45f, cy + r * 0.85f)
                        close()
                    }
                    drawPath(playPath, color = primary)

                    // Side timeline ticks
                    val barY = h * 0.76f
                    drawLine(
                        color = muted.copy(alpha = 0.4f),
                        start = Offset(w * 0.26f, barY),
                        end = Offset(w * 0.74f, barY),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = primary,
                        start = Offset(w * 0.26f, barY),
                        end = Offset(w * 0.48f, barY),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }

                VesperIllustrationKind.EMPTY_LIBRARY -> {
                    // Stacked media cards suggesting a local library archive
                    drawRoundRect(
                        color = surface.copy(alpha = 0.65f),
                        topLeft = Offset(w * 0.22f, h * 0.08f),
                        size = Size(w * 0.56f, h * 0.62f),
                        cornerRadius = CornerRadius(18f, 18f)
                    )
                    drawRoundRect(
                        color = surface,
                        topLeft = Offset(w * 0.14f, h * 0.20f),
                        size = Size(w * 0.72f, h * 0.68f),
                        cornerRadius = CornerRadius(22f, 22f)
                    )
                    drawRoundRect(
                        color = primary.copy(alpha = 0.22f),
                        topLeft = Offset(w * 0.22f, h * 0.30f),
                        size = Size(w * 0.24f, h * 0.34f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    drawLine(
                        color = primary,
                        start = Offset(w * 0.54f, h * 0.40f),
                        end = Offset(w * 0.76f, h * 0.40f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = muted.copy(alpha = 0.45f),
                        start = Offset(w * 0.54f, h * 0.54f),
                        end = Offset(w * 0.70f, h * 0.54f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }

                VesperIllustrationKind.EMPTY_NETWORK -> {
                    // Concentric clean signal arcs around a broadcast core
                    drawCircle(
                        color = surface,
                        radius = h * 0.42f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = primary.copy(alpha = 0.25f),
                        radius = h * 0.30f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 4f)
                    )
                    drawCircle(
                        color = primary.copy(alpha = 0.48f),
                        radius = h * 0.19f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 4f)
                    )
                    drawCircle(
                        color = primary,
                        radius = h * 0.08f,
                        center = Offset(cx, cy)
                    )
                }

                VesperIllustrationKind.ERROR_PLAYBACK -> {
                    // Broken signal circle with calm error accent
                    drawCircle(
                        color = surface,
                        radius = h * 0.42f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = error.copy(alpha = 0.22f),
                        radius = h * 0.28f,
                        center = Offset(cx, cy)
                    )
                    drawLine(
                        color = error,
                        start = Offset(cx, cy - h * 0.14f),
                        end = Offset(cx, cy + h * 0.04f),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = error,
                        radius = 4.5f,
                        center = Offset(cx, cy + h * 0.14f)
                    )
                }
            }
        }
    }
}
