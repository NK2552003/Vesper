package com.example.ui.components

import android.graphics.Bitmap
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateOf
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
import kotlin.math.roundToInt

/**
 * 3D Tactile Pearl-White Vinyl Sleeve & Rotating Grooved LP Disc Artwork.
 * Faithfully modeled after the collector's edition vinyl sleeve aesthetic:
 * - Sculpted squircle pearl-white sleeve with warm interior cavity lighting
 * - Rotating grooved black vinyl LP with smooth play/pause rotational inertia
 * - Stationary overhead specular conic reflection + brushed iridescent metallic center label
 *   (or centered album art inside the disc label when provided)
 * - Sculpted curved front sleeve pocket with subtle upward shadow & crisp white specular lip
 * - Handwritten cursive accent bottom-left & shimmering holographic Collector's Choice badge bottom-right
 * - Tap to peek the vinyl record smoothly upward out of the sleeve
 */
@Composable
fun VesperVinylArtwork(
    isPlaying: Boolean,
    centerArt: Bitmap? = null,
    modifier: Modifier = Modifier
) {
    var isPeeking by remember { mutableStateOf(false) }
    var pausedAngle by remember { mutableFloatStateOf(0f) }

    // Continuous GPU-driven rotation while playing; holds exact resting angle when paused
    val spinAngle = if (isPlaying) {
        val spinTransition = rememberInfiniteTransition(label = "vinyl_spin")
        spinTransition.animateFloat(
            initialValue = pausedAngle,
            targetValue = pausedAngle + 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 10_800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vinyl_spin_angle"
        ).value
    } else {
        pausedAngle
    }
    val rotationDegrees = spinAngle % 360f
    DisposableEffect(isPlaying) {
        onDispose { pausedAngle = rotationDegrees }
    }

    val peekLiftFraction by animateFloatAsState(
        targetValue = if (isPeeking) -0.068f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "vinyl_peek_lift"
    )

    val holoTransition = rememberInfiniteTransition(label = "holo_badge_shimmer")
    val holoShift by holoTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "holo_shift"
    )

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { isPeeking = !isPeeking }
            )
    ) {
        val cardWidth = maxWidth
        val cardSizePx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val cornerRadius = (cardWidth * 0.225f).coerceAtLeast(24.dp)
        val cardShape = RoundedCornerShape(cornerRadius)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 22.dp,
                    shape = cardShape,
                    ambientColor = Color.Black.copy(alpha = 0.36f),
                    spotColor = Color.Black.copy(alpha = 0.42f)
                )
                .clip(cardShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFF6F7F9),
                            Color(0xFFE8EAEF)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(cardSizePx, cardSizePx)
                    )
                )
        ) {
            // 1. Interior cavity soft depth lighting
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFF4F5F8),
                            Color(0xFFE4E7ED)
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.32f),
                        radius = size.width * 0.72f
                    )
                )
            }

            // 2. Rotating Vinyl Disc (86.4% diameter, peeks upward smoothly on tap)
            val discFraction = 0.864f
            val discSize = cardWidth * discFraction
            val baseTopOffsetPx = (cardSizePx * 0.074f) + (cardSizePx * peekLiftFraction)
            val baseLeftOffsetPx = cardSizePx * 0.068f

            Box(
                modifier = Modifier
                    .offset { IntOffset(baseLeftOffsetPx.roundToInt(), baseTopOffsetPx.roundToInt()) }
                    .size(discSize)
                    .shadow(
                        elevation = 16.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.60f)
                    )
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Rotating grooved vinyl body + label
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(rotationDegrees)
                ) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Base obsidian vinyl body
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1A1A1D),
                                Color(0xFF0A0A0C),
                                Color(0xFF121215),
                                Color(0xFF060608)
                            ),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    // Concentric micro-grooves
                    var r = radius * 0.39f
                    val step = (radius * 0.017f).coerceAtLeast(1.8f)
                    var ringIdx = 0
                    while (r < radius * 0.965f) {
                        val alpha = if (ringIdx % 2 == 0) 0.11f else 0.045f
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = r,
                            center = center,
                            style = Stroke(width = 0.85f)
                        )
                        r += step
                        ringIdx++
                    }

                    // 3 LP track separation rings
                    listOf(0.55f, 0.72f, 0.875f).forEach { band ->
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.82f),
                            radius = radius * band,
                            center = center,
                            style = Stroke(width = 2.6f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.11f),
                            radius = radius * band + 1.5f,
                            center = center,
                            style = Stroke(width = 0.8f)
                        )
                    }

                    // Outer glossy bevel rim
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = radius - 1f,
                        center = center,
                        style = Stroke(width = 1.6f)
                    )

                    // Rotating subtle brushed sheen on the label area
                    val labelRadius = radius * 0.345f
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFFDCDFE5),
                                Color(0xFF9EA2AB),
                                Color(0xFFF3F5F8),
                                Color(0xFFB5BAC4),
                                Color(0xFFE7E9EF),
                                Color(0xFF8C919B),
                                Color(0xFFDCDFE5)
                            ),
                            center = center
                        ),
                        radius = labelRadius,
                        center = center
                    )

                    // Subtle metallic label edge ring
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.55f),
                        radius = labelRadius,
                        center = center,
                        style = Stroke(width = 1.4f)
                    )
                }

                // Optional centered album artwork embedded cleanly inside the rotating vinyl label!
                val labelDiameter = discSize * 0.345f
                if (centerArt != null) {
                    Image(
                        bitmap = centerArt.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(labelDiameter)
                            .rotate(rotationDegrees)
                            .clip(CircleShape)
                            .border(1.2.dp, Color.Black.copy(alpha = 0.5f), CircleShape)
                    )
                }

                // Stationary overhead studio specular reflection sweep (stays fixed as disc spins!)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0.00f to Color.Transparent,
                                0.07f to Color.White.copy(alpha = 0.17f),
                                0.14f to Color.White.copy(alpha = 0.03f),
                                0.36f to Color.Transparent,
                                0.55f to Color.Transparent,
                                0.62f to Color.White.copy(alpha = 0.16f),
                                0.69f to Color.White.copy(alpha = 0.02f),
                                1.00f to Color.Transparent
                            ),
                            center = center
                        ),
                        radius = radius,
                        center = center
                    )

                    // Dark spindle collar & crisp white center spindle hole
                    val collarRadius = radius * 0.345f * 0.40f
                    val holeRadius = collarRadius * 0.44f
                    drawCircle(
                        color = Color(0xFF141518),
                        radius = collarRadius,
                        center = center
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = collarRadius,
                        center = center,
                        style = Stroke(width = 1.2f)
                    )
                    drawCircle(
                        color = Color(0xFFF6F7F9),
                        radius = holeRadius,
                        center = center
                    )
                }
            }

            // 3. Sculpted Front Pearl-White Curved Sleeve Pocket (SVG cubic-bezier contour)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sx = size.width / 400f
                val sy = size.height / 400f

                val pocketPath = Path().apply {
                    moveTo(0f, 212f * sy)
                    lineTo(88f * sx, 212f * sy)
                    cubicTo(110f * sx, 212f * sy, 122f * sx, 224f * sy, 140f * sx, 236f * sy)
                    cubicTo(161f * sx, 250f * sy, 180f * sx, 256f * sy, 200f * sx, 256f * sy)
                    cubicTo(220f * sx, 256f * sy, 239f * sx, 250f * sy, 260f * sx, 236f * sy)
                    cubicTo(278f * sx, 224f * sy, 290f * sx, 212f * sy, 312f * sx, 212f * sy)
                    lineTo(400f * sx, 212f * sy)
                    lineTo(400f * sx, 400f * sy)
                    lineTo(0f, 400f * sy)
                    close()
                }

                val lipPath = Path().apply {
                    moveTo(0f, 212f * sy)
                    lineTo(88f * sx, 212f * sy)
                    cubicTo(110f * sx, 212f * sy, 122f * sx, 224f * sy, 140f * sx, 236f * sy)
                    cubicTo(161f * sx, 250f * sy, 180f * sx, 256f * sy, 200f * sx, 256f * sy)
                    cubicTo(220f * sx, 256f * sy, 239f * sx, 250f * sy, 260f * sx, 236f * sy)
                    cubicTo(278f * sx, 224f * sy, 290f * sx, 212f * sy, 312f * sx, 212f * sy)
                    lineTo(400f * sx, 212f * sy)
                }

                // Soft upward cast shadow along sleeve lip
                drawPath(
                    path = lipPath,
                    color = Color.Black.copy(alpha = 0.22f),
                    style = Stroke(width = 8f * sy, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Pearl-white sculpted sleeve fill
                drawPath(
                    path = pocketPath,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.52f to Color(0xFFFFFFFF),
                            0.74f to Color(0xFFF6F7F9),
                            1.00f to Color(0xFFE7E9EE)
                        )
                    )
                )

                // Crisp white top specular highlight edge
                drawPath(
                    path = lipPath,
                    color = Color.White.copy(alpha = 0.96f),
                    style = Stroke(width = 2.4f * sy, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Subtle bottom-left handwritten cursive emblem stroke
                val sigPath = Path().apply {
                    moveTo(56f * sx, 336f * sy)
                    cubicTo(64f * sx, 326f * sy, 73f * sx, 316f * sy, 77f * sx, 312f * sy)
                    cubicTo(81f * sx, 308f * sy, 74f * sx, 332f * sy, 79f * sx, 336f * sy)
                    cubicTo(84f * sx, 340f * sy, 92f * sx, 322f * sy, 99f * sx, 324f * sy)
                    cubicTo(106f * sx, 326f * sy, 102f * sx, 338f * sy, 110f * sx, 336f * sy)
                    cubicTo(118f * sx, 334f * sy, 126f * sx, 319f * sy, 134f * sx, 323f * sy)
                    cubicTo(142f * sx, 327f * sy, 136f * sx, 338f * sy, 147f * sx, 334f * sy)
                    cubicTo(158f * sx, 330f * sy, 168f * sx, 324f * sy, 178f * sx, 329f * sy)
                }
                drawPath(
                    path = sigPath,
                    color = Color(0xFF1F222A).copy(alpha = 0.72f),
                    style = Stroke(width = 2.4f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 4. Bottom-right Holographic Collector's Choice Sticker Badge
            val badgeWidth = (cardWidth * 0.275f).coerceAtLeast(72.dp)
            val badgeHeight = (cardWidth * 0.175f).coerceAtLeast(46.dp)
            val badgeShape = RoundedCornerShape(6.dp)

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = cardWidth * 0.085f, bottom = cardWidth * 0.075f)
                    .size(width = badgeWidth, height = badgeHeight)
                    .shadow(2.dp, badgeShape, ambientColor = Color.Black.copy(alpha = 0.25f))
                    .clip(badgeShape)
            ) {
                // Top 68%: Iridescent pastel holographic foil
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.66f)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFC5F2FA),
                                    Color(0xFFE7C6FA),
                                    Color(0xFFFAD7E6),
                                    Color(0xFFFCF3C5),
                                    Color(0xFFC2F5DC)
                                ),
                                start = Offset(cardSizePx * 0.1f * holoShift, 0f),
                                end = Offset(cardSizePx * 0.35f, cardSizePx * 0.18f)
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
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            lineHeight = 8.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "VESPER",
                            color = Color(0xFF14151A),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            lineHeight = 10.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Bottom 34%: Sleek obsidian footer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.34f)
                        .background(Color(0xFF121215)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "COLLECTOR'S EDITION",
                        color = Color(0xFFEBEEF5),
                        fontSize = 5.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Normal,
                        letterSpacing = 0.45.sp,
                        maxLines = 1
                    )
                }
            }

            // 5. Outer subtle bevel highlight
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.65f),
                        shape = cardShape
                    )
            )
        }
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
    val infiniteTransition = rememberInfiniteTransition(label = "mini_vinyl_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_vinyl_angle"
    )
    val effectiveAngle = if (isPlaying) angle else 0f

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Pearl sleeve subtle backdrop circle or rounded glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF202026), Color(0xFF0A0A0D)),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // Concentric vinyl grooves
        listOf(0.84f, 0.72f, 0.60f, 0.48f).forEach { frac ->
            drawCircle(
                color = Color.White.copy(alpha = 0.11f),
                radius = radius * frac,
                center = center,
                style = Stroke(width = 1f)
            )
        }

        // Specular gloss sweep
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

        // Brushed metallic silver/accent center label
        val labelR = radius * 0.36f
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE7EAF0),
                    accentColor.copy(alpha = 0.85f),
                    Color(0xFFADB3BD)
                ),
                start = Offset(
                    center.x - labelR * kotlin.math.cos(Math.toRadians(effectiveAngle.toDouble())).toFloat(),
                    center.y - labelR * kotlin.math.sin(Math.toRadians(effectiveAngle.toDouble())).toFloat()
                ),
                end = Offset(
                    center.x + labelR * kotlin.math.cos(Math.toRadians(effectiveAngle.toDouble())).toFloat(),
                    center.y + labelR * kotlin.math.sin(Math.toRadians(effectiveAngle.toDouble())).toFloat()
                )
            ),
            radius = labelR,
            center = center
        )

        // Dark collar & spindle hole
        drawCircle(color = Color(0xFF141518), radius = labelR * 0.42f, center = center)
        drawCircle(color = Color(0xFFF6F7F9), radius = labelR * 0.18f, center = center)
    }
}
