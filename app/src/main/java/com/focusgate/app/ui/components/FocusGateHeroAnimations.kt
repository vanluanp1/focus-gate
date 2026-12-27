package com.focusgate.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusgate.app.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Behavioral visual mood driving BOTH the full-screen theme tint AND the Nano Banana 3D hero morph
 * so "Không" (Negative/Alert) and "Chưa rõ" (Uncertain/Caution) deliver unmistakable
 * visual contrast and prevent autopilot distractions.
 */
enum class GateMood {
    NEUTRAL,
    POSITIVE,
    UNCERTAIN,
    DELEGATE,
    NEGATIVE
}

/**
 * Unified Nano Banana 3D Spatial Motion Hero for Focus Gate questions (Q1–Q5):
 * - NEUTRAL / POSITIVE / DELEGATE: Showcases the topic's bespoke 3D Liquid Glass Nano Banana render
 *   inside a live tilting, shimmering crystal stage with floating orbiting sparkles & status badge.
 * - UNCERTAIN / NEGATIVE: Morphs with spring physics directly into the ruby-crimson 3D Warning Shield
 *   (`art_warning_distraction`) with pulsing shockwave rings and rapid attention shake!
 */
@Composable
private fun NanoBananaMoodHero(
    @DrawableRes topicArtRes: Int,
    topicAccent: Color,
    mood: GateMood,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp
) {
    val isAlert = mood == GateMood.NEGATIVE
    val isCaution = mood == GateMood.UNCERTAIN
    val isWarning = isAlert || isCaution

    val auraColor by animateColorAsState(
        targetValue = when (mood) {
            GateMood.NEUTRAL -> topicAccent
            GateMood.POSITIVE -> Color(0xFF16A34A)
            GateMood.UNCERTAIN -> Color(0xFFD97706)
            GateMood.NEGATIVE -> Color(0xFFDC2626)
            GateMood.DELEGATE -> Color(0xFF7C3AED)
        },
        animationSpec = tween(360),
        label = "moodAura"
    )

    val badgeSpec: Pair<ImageVector, Color>? = when (mood) {
        GateMood.POSITIVE -> Icons.Outlined.Check to Color(0xFF16A34A)
        GateMood.DELEGATE -> Icons.Outlined.SmartToy to Color(0xFF7C3AED)
        GateMood.UNCERTAIN -> Icons.Outlined.WarningAmber to Color(0xFFD97706)
        GateMood.NEGATIVE -> Icons.Outlined.PriorityHigh to Color(0xFFDC2626)
        GateMood.NEUTRAL -> null
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isWarning,
            transitionSpec = {
                (scaleIn(
                    initialScale = 0.78f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(tween(220))) togetherWith
                    (scaleOut(targetScale = 0.85f, animationSpec = tween(180)) + fadeOut(tween(180)))
            },
            label = "nanoHeroMorph"
        ) { warningState ->
            NanoBananaArtStage(
                artRes = if (warningState) R.drawable.art_warning_distraction else topicArtRes,
                size = size,
                auraColor = auraColor,
                isAlertMode = warningState && isAlert,
                isCautionMode = warningState && isCaution,
                showOrbitParticles = true
            )
        }

        // Crisp floating semantic pill badge at bottom-right corner of the 3D crystal stage
        if (badgeSpec != null) {
            val (badgeIcon, badgeBg) = badgeSpec
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 14.dp)
                    .size(40.dp)
                    .shadow(10.dp, CircleShape, ambientColor = badgeBg.copy(alpha = 0.45f), spotColor = badgeBg.copy(alpha = 0.45f))
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Q1 — Cash Flow: 3D Liquid-Gold Coins & Emerald Crystal Banknotes (morphs to Warning Shield on No/Unclear).
 */
@Composable
fun CashFlowMoneyHero(
    mood: GateMood,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp
) {
    NanoBananaMoodHero(
        topicArtRes = R.drawable.art_cashflow,
        topicAccent = Color(0xFF16A34A),
        mood = mood,
        modifier = modifier,
        size = size
    )
}

/**
 * Q2 — Strategic Goal: 3D Sapphire & Pearl Archery Bullseye with Golden Glass Arrow.
 */
@Composable
fun StrategyTargetHero(
    mood: GateMood,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp
) {
    NanoBananaMoodHero(
        topicArtRes = R.drawable.art_strategy,
        topicAccent = Color(0xFF2563EB),
        mood = mood,
        modifier = modifier,
        size = size
    )
}

/**
 * Q3 — Long-Term Asset Building: Stacked 3D Amethyst & Cyan Crystal Cubes Tower.
 */
@Composable
fun AssetBlocksHero(
    mood: GateMood,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp
) {
    NanoBananaMoodHero(
        topicArtRes = R.drawable.art_asset,
        topicAccent = Color(0xFF7C3AED),
        mood = mood,
        modifier = modifier,
        size = size
    )
}

/**
 * Q4 — Bottleneck: 3D Amber Crystal Hourglass Unlocked by Golden Key.
 */
@Composable
fun BottleneckHero(
    mood: GateMood,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp
) {
    NanoBananaMoodHero(
        topicArtRes = R.drawable.art_bottleneck,
        topicAccent = Color(0xFFD97706),
        mood = mood,
        modifier = modifier,
        size = size
    )
}

/**
 * Q5 — Necessity Now: 3D Electric-Cyan Lightning Bolt inside Crystal Stopwatch.
 */
@Composable
fun NecessityHero(
    mood: GateMood,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp
) {
    NanoBananaMoodHero(
        topicArtRes = R.drawable.art_necessity,
        topicAccent = Color(0xFF0284C7),
        mood = mood,
        modifier = modifier,
        size = size
    )
}

/**
 * Luxury 3D Liquid Glass Precision Stopwatch Hero (Step 8 — Duration):
 * Sculpted metallic-glass crown & pusher, 24 radial minute ticks, glowing translucent sapphire-cyan
 * time wedge sweep, glass specular reflection, comet orb, and spring-popping minutes readout!
 */
@Composable
fun LiveDurationHero(
    selectedMinutes: Int,
    modifier: Modifier = Modifier,
    size: Dp = 204.dp
) {
    val targetSweep = ((selectedMinutes.coerceIn(5, 120) / 120f) * 360f).coerceIn(25f, 360f)
    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "durSweep"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val accent = Color(0xFF2563EB)
    val cyanAccent = Color(0xFF06B6D4)
    val dialTop = if (isDark) Color(0xFF1B2438) else Color.White.copy(alpha = 0.96f)
    val dialBottom = if (isDark) Color(0xFF0F1626) else Color(0xFFEAF3FF)
    val trackColor = if (isDark) Color(0xFF2A3650) else Color(0xFFD5E5F8)

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val cx = w / 2f
            val cy = this.size.height * 0.54f
            val dialR = w * 0.37f
            val bezelR = w * 0.42f
            val centerPt = Offset(cx, cy)

            // Ambient prism aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cyanAccent.copy(alpha = 0.28f), accent.copy(alpha = 0.10f), Color.Transparent),
                    center = centerPt,
                    radius = w * 0.50f
                ),
                radius = w * 0.50f,
                center = centerPt
            )

            // Top metallic-glass stopwatch stem & crown
            drawLine(
                brush = Brush.verticalGradient(listOf(cyanAccent, accent)),
                start = Offset(cx, cy - bezelR + 2.dp.toPx()),
                end = Offset(cx, cy - bezelR - 11.dp.toPx()),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.horizontalGradient(listOf(accent, cyanAccent, accent)),
                start = Offset(cx - 17.dp.toPx(), cy - bezelR - 13.dp.toPx()),
                end = Offset(cx + 17.dp.toPx(), cy - bezelR - 13.dp.toPx()),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Side 45-degree stopwatch pusher button
            val pushRad = -42.0 * PI / 180.0
            val pStart = Offset(cx + ((bezelR - 1.dp.toPx()) * cos(pushRad)).toFloat(), cy + ((bezelR - 1.dp.toPx()) * sin(pushRad)).toFloat())
            val pEnd = Offset(cx + ((bezelR + 9.dp.toPx()) * cos(pushRad)).toFloat(), cy + ((bezelR + 9.dp.toPx()) * sin(pushRad)).toFloat())
            drawLine(
                color = cyanAccent,
                start = pStart,
                end = pEnd,
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Outer sculpted frosted glass bezel
            drawCircle(
                brush = Brush.linearGradient(colors = listOf(dialTop, dialBottom)),
                radius = bezelR,
                center = centerPt
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.96f), cyanAccent.copy(alpha = 0.45f), Color.White.copy(alpha = 0.80f))
                ),
                radius = bezelR,
                center = centerPt,
                style = Stroke(width = 2.dp.toPx())
            )

            // Dynamic luminous translucent time wedge
            drawArc(
                brush = Brush.radialGradient(
                    colors = listOf(cyanAccent.copy(alpha = 0.36f), accent.copy(alpha = 0.22f)),
                    center = centerPt,
                    radius = dialR
                ),
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = true,
                topLeft = Offset(cx - dialR, cy - dialR),
                size = Size(dialR * 2f, dialR * 2f)
            )

            // 24 radial precision ticks (every 5 minutes)
            val litTicks = ((animatedSweep / 360f) * 24f).toInt()
            for (i in 0 until 24) {
                val rad = (-90f + i * 15f) * PI / 180.0
                val major = i % 6 == 0
                val inner = dialR - (if (major) 10.dp.toPx() else 6.dp.toPx())
                val outer = dialR - 2.dp.toPx()
                drawLine(
                    color = if (i <= litTicks) accent else trackColor,
                    start = Offset(cx + (inner * cos(rad)).toFloat(), cy + (inner * sin(rad)).toFloat()),
                    end = Offset(cx + (outer * cos(rad)).toFloat(), cy + (outer * sin(rad)).toFloat()),
                    strokeWidth = if (major) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Outer progress ring & glowing comet orb
            drawCircle(
                color = trackColor,
                radius = dialR,
                center = centerPt,
                style = Stroke(width = 7.dp.toPx())
            )
            drawArc(
                brush = Brush.linearGradient(listOf(accent, cyanAccent)),
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(cx - dialR, cy - dialR),
                size = Size(dialR * 2f, dialR * 2f),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = 0.50f),
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(cx - dialR, cy - dialR),
                size = Size(dialR * 2f, dialR * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Center frosted glass pill behind minutes readout
            drawCircle(
                brush = Brush.verticalGradient(listOf(dialTop, dialBottom)),
                radius = dialR * 0.54f,
                center = centerPt
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isDark) 0.18f else 0.90f),
                radius = dialR * 0.54f,
                center = centerPt,
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Leading comet beacon on the arc
            val tipRad = (-90f + animatedSweep) * PI / 180.0
            val tip = Offset(cx + (dialR * cos(tipRad)).toFloat(), cy + (dialR * sin(tipRad)).toFloat())
            drawCircle(color = cyanAccent.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = tip)
            drawCircle(color = accent, radius = 5.5.dp.toPx(), center = tip)
            drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = tip)
        }

        Column(
            modifier = Modifier.padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.unit_minutes_short, selectedMinutes),
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 30.sp,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}

/**
 * Emphatic Animated Reaction Callout Card that pops & gently shakes when user chooses
 * "Không" or "Chưa rõ" (or rewards cleanly on "Có").
 */
@Composable
fun BehavioralReactionBanner(
    mood: GateMood,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    var shakeTrigger by remember(mood, title) { mutableFloatStateOf(0f) }
    val shakeOffset by animateFloatAsState(
        targetValue = shakeTrigger,
        animationSpec = keyframes {
            durationMillis = 420
            0f at 0
            -12f at 70
            12f at 140
            -8f at 220
            8f at 300
            0f at 420
        },
        label = "bannerShake"
    )
    LaunchedEffect(mood, title) {
        if (mood == GateMood.NEGATIVE || mood == GateMood.UNCERTAIN) {
            shakeTrigger = 1f
        }
    }

    val accent = when (mood) {
        GateMood.POSITIVE -> Color(0xFF16A34A)
        GateMood.UNCERTAIN -> Color(0xFFD97706)
        GateMood.NEGATIVE -> Color(0xFFDC2626)
        GateMood.DELEGATE -> Color(0xFF7C3AED)
        GateMood.NEUTRAL -> Color(0xFF2563EB)
    }
    val icon = when (mood) {
        GateMood.POSITIVE -> Icons.Outlined.Check
        GateMood.UNCERTAIN -> Icons.Outlined.WarningAmber
        GateMood.NEGATIVE -> Icons.Outlined.PriorityHigh
        GateMood.DELEGATE -> Icons.Outlined.SmartToy
        GateMood.NEUTRAL -> Icons.Outlined.Bolt
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                translationX = if (mood == GateMood.NEGATIVE || mood == GateMood.UNCERTAIN) shakeOffset else 0f
            },
        shape = RoundedCornerShape(18.dp),
        color = if (mood == GateMood.NEGATIVE || mood == GateMood.UNCERTAIN) {
            accent.copy(alpha = 0.18f)
        } else {
            accent.copy(alpha = 0.13f)
        },
        border = BorderStroke(
            width = if (mood == GateMood.NEGATIVE || mood == GateMood.UNCERTAIN) 2.dp else 1.4.dp,
            color = accent.copy(alpha = 0.75f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
