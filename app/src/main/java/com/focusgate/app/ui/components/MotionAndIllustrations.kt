package com.focusgate.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.focusgate.app.R
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile spring-scale feedback on press — gives buttons and cards a crisp, modern feel.
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.97f,
    onClick: () -> Unit
): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            while (true) {
                awaitPointerEventScope {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
        .clickable(
            enabled = enabled,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
}

/**
 * Smooth entrance glide animation for sections and cards.
 */
@Composable
fun StaggeredFadeSlideIn(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "staggerAlpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 18f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "staggerY"
    )

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY
        }
    ) {
        content()
    }
}

/**
 * Next-gen 3D Spatial Liquid Glass Stage for Nano Banana 3 studio artworks:
 * - Dual-axis harmonic 3D perspective tilt (`rotationX`, `rotationY`) + gentle levitation
 * - Continuous diagonal prismatic specular light sheen gliding across the glass lens
 * - Ambient breathing halo, shockwave pulse rings for alerts, and floating crystal sparkles
 */
@Composable
fun NanoBananaArtStage(
    @DrawableRes artRes: Int,
    modifier: Modifier = Modifier,
    size: Dp = 164.dp,
    auraColor: Color = MaterialTheme.colorScheme.primary,
    isCircular: Boolean = false,
    isAlertMode: Boolean = false,
    isCautionMode: Boolean = false,
    showOrbitParticles: Boolean = true
) {
    val inf = rememberInfiniteTransition(label = "nanoGlassStage")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spatialPhase"
    )
    val shimmerProgress by inf.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "glassShimmer"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isAlertMode) 950 else 2800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stagePulse"
    )
    val alertShake by inf.animateFloat(
        initialValue = -5.5f,
        targetValue = 5.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isAlertMode) 320 else 560, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alertShake"
    )

    val animatedAura by animateColorAsState(
        targetValue = auraColor,
        animationSpec = tween(350),
        label = "stageAuraColor"
    )

    val cardSize = size * 0.78f
    val frameShape = if (isCircular) CircleShape else RoundedCornerShape(cardSize * 0.27f)
    val isWarning = isAlertMode || isCautionMode

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Breathing ambient aura + concentric glass ripple rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val outerR = (minDim * 0.49f) * pulse

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedAura.copy(alpha = if (isWarning) 0.34f else 0.22f),
                        animatedAura.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerR
                ),
                radius = outerR,
                center = center
            )

            // Subtle holographic ripple ring
            drawCircle(
                color = animatedAura.copy(alpha = if (isWarning) 0.36f else 0.18f),
                radius = minDim * 0.45f * (0.96f + 0.04f * sin(phase)),
                center = center,
                style = Stroke(width = if (isWarning) 2.2.dp.toPx() else 1.4.dp.toPx())
            )
            if (isWarning) {
                drawCircle(
                    color = animatedAura.copy(alpha = 0.20f),
                    radius = minDim * 0.49f * pulse,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        // Layer 2: 3D Tilting Crystal Medallion housing the Nano Banana 3 artwork
        Box(
            modifier = Modifier
                .size(cardSize)
                .graphicsLayer {
                    cameraDistance = 14f * density
                    if (isWarning) {
                        rotationZ = alertShake
                        scaleX = 0.99f + 0.03f * pulse
                        scaleY = 0.99f + 0.03f * pulse
                    } else {
                        rotationY = 6.5f * sin(phase)
                        rotationX = -4.2f * cos(phase)
                        translationY = -4.5f * sin(phase * 1.2f)
                        val breath = 0.99f + 0.018f * sin(phase)
                        scaleX = breath
                        scaleY = breath
                    }
                }
                .shadow(
                    elevation = if (isWarning) 20.dp else 16.dp,
                    shape = frameShape,
                    ambientColor = animatedAura.copy(alpha = 0.32f),
                    spotColor = animatedAura.copy(alpha = 0.34f)
                )
                .clip(frameShape)
                .border(
                    width = if (isWarning) 2.2.dp else 1.6.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            animatedAura.copy(alpha = if (isWarning) 0.85f else 0.55f),
                            Color.White.copy(alpha = 0.88f)
                        )
                    ),
                    shape = frameShape
                )
        ) {
            Image(
                painter = painterResource(id = artRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Sweeping diagonal Liquid Glass specular highlight glint
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val sweepStart = Offset(w * shimmerProgress - w * 0.35f, 0f)
                val sweepEnd = Offset(w * shimmerProgress + w * 0.35f, h)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        start = sweepStart,
                        end = sweepEnd
                    )
                )
            }
        }

        // Layer 3: Orbiting crystal sparks & diamond light motes
        if (showOrbitParticles) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val minDim = this.size.minDimension
                val orbitR = minDim * 0.45f

                val p1 = Offset(
                    center.x + orbitR * cos(phase),
                    center.y + orbitR * sin(phase)
                )
                drawFourPointGlint(
                    center = p1,
                    radius = (minDim * 0.048f).coerceAtLeast(5.dp.toPx()),
                    color = Color.White.copy(alpha = 0.92f),
                    haloColor = animatedAura.copy(alpha = 0.35f)
                )

                val p2 = Offset(
                    center.x + (orbitR * 0.92f) * cos(-phase + 2.3f),
                    center.y + (orbitR * 0.92f) * sin(-phase + 2.3f)
                )
                drawCircle(
                    color = animatedAura.copy(alpha = 0.32f),
                    radius = 6.5.dp.toPx(),
                    center = p2
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = 2.8.dp.toPx(),
                    center = p2
                )
            }
        }
    }
}

/**
 * Wraps any illustration (upgraded to 3D Spatial Liquid Glass Motion for Nano Banana artworks).
 */
@Composable
fun AnimatedIllustrationStage(
    @DrawableRes illustrationRes: Int,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    auraColor: Color = MaterialTheme.colorScheme.primary
) {
    NanoBananaArtStage(
        artRes = illustrationRes,
        modifier = modifier,
        size = size,
        auraColor = auraColor
    )
}

/**
 * Living Focus Gate Hero Emblem for the Today screen:
 * Nano Banana 3 crystalline portal orb floating inside concentric holographic rings
 * with counter-orbiting emerald focus & liquid-gold value sparks.
 */
@Composable
fun LivingFocusGateEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 108.dp,
    accentColor: Color = Color(0xFF67E8F9)
) {
    val transition = rememberInfiniteTransition(label = "heroGate")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val shimmer by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "heroGleam"
    )

    val rad = orbitAngle * PI / 180.0

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val outerR = (minDim * 0.48f) * breathe
            val innerR = minDim * 0.40f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.34f),
                        accentColor.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerR * 1.15f
                ),
                radius = outerR * 1.15f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.30f),
                radius = outerR,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.42f),
                radius = innerR,
                center = center,
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Orbiting emerald focus orb
            val dot1 = Offset(
                center.x + (outerR * cos(rad)).toFloat(),
                center.y + (outerR * sin(rad)).toFloat()
            )
            drawCircle(color = Color(0xFF34D399).copy(alpha = 0.38f), radius = 8.dp.toPx(), center = dot1)
            drawCircle(color = Color(0xFF6EE7B7), radius = 3.8.dp.toPx(), center = dot1)

            // Counter-orbiting golden value orb
            val rad2 = ((-orbitAngle + 140f) * PI / 180.0)
            val dot2 = Offset(
                center.x + (innerR * cos(rad2)).toFloat(),
                center.y + (innerR * sin(rad2)).toFloat()
            )
            drawCircle(color = Color(0xFFFDE047).copy(alpha = 0.38f), radius = 7.dp.toPx(), center = dot2)
            drawCircle(color = Color(0xFFFEF08A), radius = 3.4.dp.toPx(), center = dot2)
        }

        // 3D Tilting Crystal Portal Medallion
        Box(
            modifier = Modifier
                .size(size * 0.72f)
                .graphicsLayer {
                    cameraDistance = 12f * density
                    rotationY = (7f * sin(rad)).toFloat()
                    rotationX = (-4.5f * cos(rad)).toFloat()
                }
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = accentColor.copy(alpha = 0.4f),
                    spotColor = Color(0xFF7C3AED).copy(alpha = 0.4f)
                )
                .clip(CircleShape)
                .border(1.6.dp, Color.White.copy(alpha = 0.85f), CircleShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.art_app_logo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        start = Offset(w * shimmer - w * 0.3f, 0f),
                        end = Offset(w * shimmer + w * 0.3f, h)
                    )
                )
            }
        }
    }
}

/**
 * Sleek segmented pill progress bar for Focus Gate steps:
 * active step expands into a smooth capsule, completed steps fill with brand accent.
 */
@Composable
fun SegmentedStepProgressBar(
    currentStepIndex: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (idx in 0 until totalSteps) {
            val isActive = idx == currentStepIndex
            val isCompleted = idx < currentStepIndex
            val width by animateDpAsState(
                targetValue = if (isActive) 28.dp else 10.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "stepPillWidth"
            )
            val color = when {
                isActive -> accentColor
                isCompleted -> accentColor.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

private fun DrawScope.drawFourPointGlint(
    center: Offset,
    radius: Float,
    color: Color,
    haloColor: Color
) {
    drawCircle(color = haloColor, radius = radius * 1.4f, center = center)
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}
