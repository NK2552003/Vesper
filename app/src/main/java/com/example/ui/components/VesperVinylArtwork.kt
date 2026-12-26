package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Redesigned Vinyl Sleeve + Album Art Cover Component:
 * - When album art exists: full-bleed rounded-square album jacket on the left with a
 *   rotating grooved black vinyl LP disc peeking smoothly out on the right side behind it
 *   (matching the iconic jacket + peeking vinyl silhouette).
 * - When no album art exists: pearl-white Collector's Edition sleeve jacket on the left
 *   with the same rotating grooved black vinyl LP disc peeking out on the right.
 * - [fullCoverMode] = true (toggled via long-press): retracts the vinyl smoothly behind
 *   the jacket and centers the crisp full-bleed square cover art (or clean white sleeve).
 * - Single tap invokes [onTap] (toggles real-time visualizer in NowPlayingAudioScreen).
 * - Long press invokes [onLongPress] (toggles full album cover showcase mode).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VesperVinylArtwork(
    isPlaying: Boolean,
    centerArt: Bitmap? = null,
    fullCoverMode: Boolean = false,
    onTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var pausedAngle by remember { mutableFloatStateOf(0f) }

    // Continuous GPU-driven rotation while playing; holds exact resting angle when paused
    val spinAngle = if (isPlaying && !fullCoverMode) {
        val spinTransition = rememberInfiniteTransition(label = "vinyl_spin")
        spinTransition.animateFloat(
            initialValue = pausedAngle,
            targetValue = pausedAngle + 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vinyl_spin_angle"
        ).value
    } else {
        pausedAngle
    }
    val rotationDegrees = spinAngle % 360f
    DisposableEffect(isPlaying, fullCoverMode) {
        onDispose { pausedAngle = rotationDegrees }
    }

    // Smoothly slide vinyl out on the right in vinyl mode, or retract cleanly behind cover in fullCoverMode
    val discExtendFraction by animateFloatAsState(
        targetValue = if (fullCoverMode) 0f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "vinyl_disc_extend"
    )

    // Center jacket horizontally when fullCoverMode = true; shift gently left when vinyl peeks right
    val jacketCenterBias by animateFloatAsState(
        targetValue = if (fullCoverMode) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "jacket_center_bias"
    )

    val clickModifier = if (onTap != null || onLongPress != null) {
        Modifier.combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { onTap?.invoke() },
            onLongClick = { onLongPress?.invoke() }
        )
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1.26f)
            .then(clickModifier),
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidth = maxWidth
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val totalHeight = maxHeight
        val totalHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Square album cover jacket matches available height (~79% of total width on 1.26 aspect ratio)
        val jacketSize = minOf(totalHeight, totalWidth * 0.79f)
        val jacketSizePx = minOf(totalHeightPx, totalWidthPx * 0.79f)
        val discSize = jacketSize * 0.90f
        val discSizePx = jacketSizePx * 0.90f

        // Compute horizontal positions so the pair is optically balanced in both modes
        val pairWidthPx = jacketSizePx + (discSizePx * 0.34f * discExtendFraction)
        val leftBasePx = ((totalWidthPx - pairWidthPx) / 2f).coerceAtLeast(0f)
        val centeredJacketPx = ((totalWidthPx - jacketSizePx) / 2f).coerceAtLeast(0f)
        val jacketLeftPx = leftBasePx + (centeredJacketPx - leftBasePx) * jacketCenterBias

        // Disc peeks smoothly out to the right of the album jacket
        val discTuckedLeftPx = jacketLeftPx + (jacketSizePx - discSizePx) / 2f
        val discExtendedLeftPx = jacketLeftPx + jacketSizePx - (discSizePx * 0.64f)
        val discLeftPx = discTuckedLeftPx + (discExtendedLeftPx - discTuckedLeftPx) * discExtendFraction

        // 1. Rotating Grooved Black Vinyl LP Disc peeking out behind the right edge of the jacket
        if (discExtendFraction > 0.01f) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(discLeftPx.roundToInt(), 0) }
                    .size(discSize)
                    .shadow(
                        elevation = 14.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.60f)
                    )
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(rotationDegrees)
                ) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Rich obsidian vinyl body
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1D1D21),
                                Color(0xFF0C0C0F),
                                Color(0xFF141418),
                                Color(0xFF08080A)
                            ),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    // Fine concentric vinyl grooves (matching clean studio dark disc rings)
                    listOf(0.92f, 0.84f, 0.75f, 0.66f, 0.57f, 0.48f, 0.40f).forEachIndexed { idx, frac ->
                        drawCircle(
                            color = Color.White.copy(alpha = if (idx % 2 == 0) 0.10f else 0.055f),
                            radius = radius * frac,
                            center = center,
                            style = Stroke(width = 1.05f)
                        )
                    }

                    // Outer glossy bevel rim
                    drawCircle(
                        color = Color.White.copy(alpha = 0.18f),
                        radius = radius - 1f,
                        center = center,
                        style = Stroke(width = 1.4f)
                    )

                    // Center label base (brushed silver if no art)
                    val labelRadius = radius * 0.33f
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFFDCDFE5),
                                Color(0xFF9EA2AB),
                                Color(0xFFF3F5F8),
                                Color(0xFFB5BAC4),
                                Color(0xFFDCDFE5)
                            ),
                            center = center
                        ),
                        radius = labelRadius,
                        center = center
                    )
                }

                // Embedded miniature album art on vinyl center label (visible at the disc peek edge!)
                if (centerArt != null) {
                    Image(
                        bitmap = centerArt.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(discSize * 0.33f)
                            .rotate(rotationDegrees)
                            .clip(CircleShape)
                            .border(1.dp, Color.Black.copy(alpha = 0.5f), CircleShape)
                    )
                }

                // Stationary studio specular highlight & center spindle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0.00f to Color.Transparent,
                                0.08f to Color.White.copy(alpha = 0.14f),
                                0.16f to Color.Transparent,
                                0.56f to Color.Transparent,
                                0.64f to Color.White.copy(alpha = 0.12f),
                                0.72f to Color.Transparent,
                                1.00f to Color.Transparent
                            ),
                            center = center
                        ),
                        radius = radius,
                        center = center
                    )
                    val collarR = radius * 0.11f
                    drawCircle(color = Color(0xFF141518), radius = collarR, center = center)
                    drawCircle(color = Color(0xFFF4F5F8), radius = collarR * 0.45f, center = center)
                }
            }
        }

        // 2. Front Rounded-Square Album Cover Jacket (or Pearl-White Collector Sleeve when no art)
        val jacketCorner = (jacketSize * 0.135f).coerceIn(18.dp, 28.dp)
        val jacketShape = RoundedCornerShape(jacketCorner)

        Box(
            modifier = Modifier
                .offset { IntOffset(jacketLeftPx.roundToInt(), 0) }
                .size(jacketSize)
                .shadow(
                    elevation = if (fullCoverMode) 24.dp else 18.dp,
                    shape = jacketShape,
                    ambientColor = Color.Black.copy(alpha = 0.42f),
                    spotColor = Color.Black.copy(alpha = 0.48f)
                )
                .clip(jacketShape)
        ) {
            if (centerArt != null) {
                // Full-bleed vibrant album artwork jacket (matching user reference screenshot)
                Image(
                    bitmap = centerArt.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Crisp subtle specular jacket rim & soft right-edge vinyl cast depth
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 0.85.dp,
                            color = Color.White.copy(alpha = 0.20f),
                            shape = jacketShape
                        )
                )
            } else {
                // Pearl-White Collector's Edition Sleeve when track has no embedded album art
                PearlWhiteCollectorSleeve(
                    jacketSize = jacketSize,
                    jacketSizePx = jacketSizePx,
                    jacketShape = jacketShape
                )
            }
        }
    }
}

@Composable
private fun PearlWhiteCollectorSleeve(
    jacketSize: androidx.compose.ui.unit.Dp,
    jacketSizePx: Float,
    jacketShape: RoundedCornerShape
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF),
                        Color(0xFFF6F7FA),
                        Color(0xFFE7E9EF)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(jacketSizePx, jacketSizePx)
                )
            )
    ) {
        // Sculpted subtle sleeve pocket accent + cursive studio signature
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sx = size.width / 400f
            val sy = size.height / 400f

            // Subtle vinyl-sleeve thumb cutout crescent on top edge
            val pocketPath = Path().apply {
                moveTo(0f, 196f * sy)
                lineTo(96f * sx, 196f * sy)
                cubicTo(122f * sx, 196f * sy, 146f * sx, 224f * sy, 200f * sx, 224f * sy)
                cubicTo(254f * sx, 224f * sy, 278f * sx, 196f * sy, 304f * sx, 196f * sy)
                lineTo(400f * sx, 196f * sy)
                lineTo(400f * sx, 400f * sy)
                lineTo(0f, 400f * sy)
                close()
            }
            val lipPath = Path().apply {
                moveTo(0f, 196f * sy)
                lineTo(96f * sx, 196f * sy)
                cubicTo(122f * sx, 196f * sy, 146f * sx, 224f * sy, 200f * sx, 224f * sy)
                cubicTo(254f * sx, 224f * sy, 278f * sx, 196f * sy, 304f * sx, 196f * sy)
                lineTo(400f * sx, 196f * sy)
            }

            drawPath(
                path = lipPath,
                color = Color.Black.copy(alpha = 0.08f),
                style = Stroke(width = 6f * sy, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = pocketPath,
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.48f to Color(0xFFFFFFFF),
                        0.76f to Color(0xFFF5F6F9),
                        1.00f to Color(0xFFE6E8EE)
                    )
                )
            )
            drawPath(
                path = lipPath,
                color = Color.White.copy(alpha = 0.96f),
                style = Stroke(width = 2.2f * sy, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Center brushed silver vinyl emblem disc embossed gently inside white cover
            val emblemCenter = Offset(size.width * 0.5f, size.height * 0.36f)
            val emblemRadius = size.minDimension * 0.22f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF222328), Color(0xFF0E0F12)),
                    center = emblemCenter,
                    radius = emblemRadius
                ),
                radius = emblemRadius,
                center = emblemCenter
            )
            listOf(0.82f, 0.66f, 0.50f).forEach { frac ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = emblemRadius * frac,
                    center = emblemCenter,
                    style = Stroke(width = 1f)
                )
            }
            drawCircle(
                color = Color(0xFFD9DCE2),
                radius = emblemRadius * 0.32f,
                center = emblemCenter
            )
            drawCircle(
                color = Color(0xFFF6F7FA),
                radius = emblemRadius * 0.10f,
                center = emblemCenter
            )

            // Minimal handwritten signature bottom-left
            val sigPath = Path().apply {
                moveTo(46f * sx, 338f * sy)
                cubicTo(56f * sx, 324f * sy, 66f * sx, 314f * sy, 70f * sx, 310f * sy)
                cubicTo(74f * sx, 306f * sy, 67f * sx, 332f * sy, 73f * sx, 336f * sy)
                cubicTo(79f * sx, 340f * sy, 88f * sx, 322f * sy, 96f * sx, 324f * sy)
                cubicTo(104f * sx, 326f * sy, 100f * sx, 338f * sy, 110f * sx, 336f * sy)
                cubicTo(120f * sx, 334f * sy, 130f * sx, 320f * sy, 140f * sx, 324f * sy)
                cubicTo(150f * sx, 328f * sy, 158f * sx, 335f * sy, 170f * sx, 329f * sy)
            }
            drawPath(
                path = sigPath,
                color = Color(0xFF1F222A).copy(alpha = 0.68f),
                style = Stroke(width = 2.2f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Bottom-right Holographic Collector's Edition Badge
        val badgeWidth = (jacketSize * 0.30f).coerceIn(62.dp, 88.dp)
        val badgeHeight = (jacketSize * 0.185f).coerceIn(38.dp, 54.dp)
        val badgeShape = RoundedCornerShape(6.dp)

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = jacketSize * 0.075f, bottom = jacketSize * 0.07f)
                .size(width = badgeWidth, height = badgeHeight)
                .shadow(2.dp, badgeShape, ambientColor = Color.Black.copy(alpha = 0.22f))
                .clip(badgeShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.65f)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFC5F2FA),
                                Color(0xFFE7C6FA),
                                Color(0xFFFAD7E6),
                                Color(0xFFFCF3C5),
                                Color(0xFFC2F5DC)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "PLAY | LISTEN",
                        color = Color(0xFF14151A),
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        lineHeight = 7.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "VESPER",
                        color = Color(0xFF14151A),
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                        lineHeight = 9.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.35f)
                    .background(Color(0xFF121215)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "COLLECTOR'S EDITION",
                    color = Color(0xFFEBEEF5),
                    fontSize = 5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontStyle = FontStyle.Normal,
                    letterSpacing = 0.4.sp,
                    maxLines = 1
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, Color.White.copy(alpha = 0.72f), jacketShape)
        )
    }
}

/**
 * Compact spinning mini vinyl disc thumbnail for audio file cards, folder previews,
 * and the minimized Mini Player bar whenever a track has no embedded album cover art.
 */
@Composable
fun MiniVinylDiscThumb(
    isPlaying: Boolean = false,
    accentColor: Color = Color(0xFFD6A64E),
    modifier: Modifier = Modifier
) {
    val effectiveAngle = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "mini_vinyl_spin")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "mini_vinyl_angle"
        ).value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF202026), Color(0xFF0A0A0D)),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        listOf(0.84f, 0.72f, 0.60f, 0.48f).forEach { frac ->
            drawCircle(
                color = Color.White.copy(alpha = 0.11f),
                radius = radius * frac,
                center = center,
                style = Stroke(width = 1f)
            )
        }

        drawCircle(
            brush = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.12f to Color.White.copy(alpha = 0.18f),
                    0.24f to Color.Transparent,
                    0.62f to Color.White.copy(alpha = 0.15f),
                    0.74f to Color.Transparent,
                    1.0f to Color.Transparent
                ),
                center = center
            ),
            radius = radius,
            center = center
        )

        val labelR = radius * 0.36f
        val rad = Math.toRadians(effectiveAngle.toDouble())
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE7EAF0),
                    accentColor.copy(alpha = 0.85f),
                    Color(0xFFADB3BD)
                ),
                start = Offset(
                    center.x - labelR * cos(rad).toFloat(),
                    center.y - labelR * sin(rad).toFloat()
                ),
                end = Offset(
                    center.x + labelR * cos(rad).toFloat(),
                    center.y + labelR * sin(rad).toFloat()
                )
            ),
            radius = labelR,
            center = center
        )

        drawCircle(color = Color(0xFF141518), radius = labelR * 0.42f, center = center)
        drawCircle(color = Color(0xFFF6F7F9), radius = labelR * 0.18f, center = center)
    }
}
