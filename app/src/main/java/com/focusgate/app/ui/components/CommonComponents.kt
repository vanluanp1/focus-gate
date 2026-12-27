package com.focusgate.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusgate.app.domain.model.WorkCategory
import com.focusgate.app.ui.theme.GlassAuroraCyan
import com.focusgate.app.ui.theme.LocalLiquidGlass
import com.focusgate.app.ui.theme.liquidGlassCardBrush
import com.focusgate.app.ui.theme.liquidGlassRimBrush
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modern borderless floating card with soft ambient shadow — replaces harsh gray wireframe boxes.
 */
@Composable
fun ModernCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    cornerRadius: Dp = 20.dp,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isLiquidGlass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = if (onClick != null) Modifier.bounceClick(onClick = onClick) else Modifier

    if (isLiquidGlass) {
        val isDefaultSurface = containerColor == MaterialTheme.colorScheme.surface
        val isSolidAccent = !isDefaultSurface && containerColor.alpha >= 0.9f
        val glassShadowColor = if (isSolidAccent) {
            containerColor.copy(alpha = 0.28f)
        } else {
            GlassAuroraCyan.copy(alpha = 0.16f)
        }
        val bgBrush = when {
            isDefaultSurface -> liquidGlassCardBrush()
            isSolidAccent -> Brush.linearGradient(
                colors = listOf(
                    containerColor.copy(alpha = 0.94f),
                    containerColor.copy(alpha = 0.80f)
                )
            )
            else -> liquidGlassCardBrush(tint = containerColor.copy(alpha = 1f))
        }
        val effectiveBorderMod = when {
            border != null -> Modifier.border(border, shape)
            isSolidAccent -> Modifier.border(1.25.dp, Color.White.copy(alpha = 0.48f), shape)
            !isDefaultSurface -> Modifier.border(1.25.dp, liquidGlassRimBrush(containerColor.copy(alpha = 1f)), shape)
            else -> Modifier.border(1.25.dp, liquidGlassRimBrush(), shape)
        }

        Box(
            modifier = modifier
                .shadow(
                    elevation = if (isSolidAccent) 14.dp else 10.dp,
                    shape = shape,
                    ambientColor = glassShadowColor,
                    spotColor = glassShadowColor
                )
                .clip(shape)
                .background(bgBrush)
                .then(effectiveBorderMod)
                .then(clickMod)
        ) {
            // Delicate top specular glass reflection sheen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isSolidAccent) 0.55f else 0.95f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(content = content)
        }
    } else {
        val shadowMod = Modifier.shadow(
            elevation = 8.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.05f),
            spotColor = Color.Black.copy(alpha = 0.06f)
        )

        Surface(
            modifier = modifier
                .then(shadowMod)
                .clip(shape)
                .then(clickMod),
            shape = shape,
            color = containerColor,
            border = border
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (actionLabel != null && onActionClick != null) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onActionClick)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun SubtleDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
    )
}

/**
 * Sculpted 3D Liquid Glass Jewel Icon Badge — replaces flat washed-out icon squares
 * with rich glossy jewel gradients, curved top glass reflection, specular rim, and crisp white icon.
 */
@Composable
fun IconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 13.dp
) {
    val badgeShape = RoundedCornerShape(cornerRadius)
    val lightTop = lerp(tint, Color.White, 0.28f)
    val deepBottom = lerp(tint, Color(0xFF0F172A), 0.18f)

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 7.dp,
                shape = badgeShape,
                ambientColor = tint.copy(alpha = 0.34f),
                spotColor = tint.copy(alpha = 0.38f)
            )
            .clip(badgeShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(lightTop, tint, deepBottom)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.80f),
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.45f)
                    )
                ),
                shape = badgeShape
            ),
        contentAlignment = Alignment.Center
    ) {
        // Curved glossy top Liquid Glass sheen
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(size * 0.48f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.38f),
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    )
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Glossy 3D Nano Banana artwork thumbnail medallion for cards, headers, and list anchors.
 */
@Composable
fun ArtThumbBadge(
    @DrawableRes artRes: Int,
    glowColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = glowColor.copy(alpha = 0.30f),
                spotColor = glowColor.copy(alpha = 0.34f)
            )
            .clip(shape)
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        glowColor.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.78f)
                    )
                ),
                shape = shape
            )
    ) {
        Image(
            painter = painterResource(id = artRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(size * 0.42f)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
                    )
                )
        )
    }
}

/**
 * Glossy Liquid Glass pill progress bar with animated gradient tube and top specular sheen.
 */
@Composable
fun LiquidProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "liquidBar"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
    val brightTip = lerp(color, Color.White, 0.32f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
    ) {
        val h = this.size.height
        val w = this.size.width
        val corner = CornerRadius(h / 2f, h / 2f)

        drawRoundRect(color = trackColor, cornerRadius = corner)

        val fillW = (w * animatedProgress).coerceAtLeast(if (animatedProgress > 0f) h else 0f)
        if (fillW > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(color, brightTip),
                    startX = 0f,
                    endX = fillW
                ),
                size = Size(fillW, h),
                cornerRadius = corner
            )
            // Specular white highlight along top of the liquid tube
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(h * 0.45f, h * 0.28f),
                end = Offset((fillW - h * 0.45f).coerceAtLeast(h * 0.45f), h * 0.28f),
                strokeWidth = (h * 0.20f).coerceAtLeast(1.5.dp.toPx()),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun CategoryTag(
    category: WorkCategory,
    modifier: Modifier = Modifier
) {
    val color = category.indicatorColor()
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = category.icon(),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = stringResource(category.labelRes()),
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Full-width modern floating option card with tactile spring bounce & smooth color state transition.
 */
@Composable
fun VisualOptionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showChevron: Boolean = false
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) iconTint.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface,
        animationSpec = tween(200),
        label = "optCardBg"
    )
    val borderStroke = if (selected) BorderStroke(1.8.dp, iconTint) else null

    ModernCard(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp),
        containerColor = containerColor,
        cornerRadius = 18.dp,
        border = borderStroke,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            IconBadge(
                icon = icon,
                tint = iconTint,
                size = 44.dp,
                iconSize = 22.dp,
                cornerRadius = 14.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            } else if (showChevron) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun MetricTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    ModernCard(
        modifier = modifier,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconBadge(
                icon = icon,
                tint = iconTint,
                size = 36.dp,
                iconSize = 18.dp,
                cornerRadius = 11.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 3D Liquid Glass Precision Score Dial with 40 illuminated radial ticks, frosted crystal lens,
 * sweeping luminous tube gradient, top glass glare, and animated count-up score.
 */
@Composable
fun ScoreRingGauge(
    score: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(score) { started = true }

    val animatedFraction by animateFloatAsState(
        targetValue = if (started) score.coerceIn(0, 100) / 100f else 0f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "scoreArc"
    )
    val animatedScore by animateIntAsState(
        targetValue = if (started) score.coerceIn(0, 100) else 0,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "scoreNumber"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val dialTop = if (isDark) Color(0xFF1C2436) else Color.White.copy(alpha = 0.94f)
    val dialBottom = if (isDark) Color(0xFF111827) else Color(0xFFEAF2FF)
    val brightHighlight = lerp(accentColor, Color.White, 0.36f)
    val trackColor = if (isDark) Color(0xFF283349) else Color(0xFFDBE7F6)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val outerR = minDim * 0.48f
            val tickOuterR = minDim * 0.44f
            val tickInnerR = minDim * 0.395f
            val arcR = minDim * 0.34f
            val strokeWidth = 12.dp.toPx()
            val arcTopLeft = Offset(center.x - arcR, center.y - arcR)
            val arcSize = Size(arcR * 2f, arcR * 2f)

            // Ambient colored glow aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.24f), accentColor.copy(alpha = 0.04f), Color.Transparent),
                    center = center,
                    radius = outerR
                ),
                radius = outerR,
                center = center
            )

            // 40 radial precision ticks
            val totalTicks = 40
            val litTicks = (animatedFraction * totalTicks).toInt()
            for (i in 0 until totalTicks) {
                val angleDeg = -90f + (i * (360f / totalTicks))
                val rad = angleDeg * PI / 180.0
                val isMajor = i % 5 == 0
                val isLit = i <= litTicks && animatedFraction > 0.01f
                val rStart = if (isMajor) tickInnerR - 2.dp.toPx() else tickInnerR
                val p1 = Offset(center.x + (rStart * cos(rad)).toFloat(), center.y + (rStart * sin(rad)).toFloat())
                val p2 = Offset(center.x + (tickOuterR * cos(rad)).toFloat(), center.y + (tickOuterR * sin(rad)).toFloat())
                drawLine(
                    color = if (isLit) accentColor.copy(alpha = if (isMajor) 0.95f else 0.65f) else trackColor,
                    start = p1,
                    end = p2,
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Frosted inner crystal lens disc
            drawCircle(
                brush = Brush.verticalGradient(colors = listOf(dialTop, dialBottom)),
                radius = arcR - strokeWidth * 0.55f,
                center = center
            )
            // Specular rim around inner lens
            drawCircle(
                color = Color.White.copy(alpha = if (isDark) 0.16f else 0.90f),
                radius = arcR - strokeWidth * 0.55f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Recessed track groove
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            val sweep = 360f * animatedFraction
            if (sweep > 1f) {
                // Soft outer neon glow behind progress tube
                drawArc(
                    color = accentColor.copy(alpha = 0.25f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                )
                // Main vibrant liquid gradient tube
                drawArc(
                    brush = Brush.linearGradient(colors = listOf(accentColor, brightHighlight, accentColor)),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                // Crisp liquid specular white reflection strand
                drawArc(
                    color = Color.White.copy(alpha = 0.48f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Triple-glow comet tip bead
                val angleRad = ((-90f + sweep) * PI / 180.0)
                val tip = Offset(
                    center.x + (arcR * cos(angleRad)).toFloat(),
                    center.y + (arcR * sin(angleRad)).toFloat()
                )
                drawCircle(color = accentColor.copy(alpha = 0.34f), radius = 12.dp.toPx(), center = tip)
                drawCircle(color = accentColor, radius = 6.5.dp.toPx(), center = tip)
                drawCircle(color = Color.White, radius = 3.2.dp.toPx(), center = tip)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = animatedScore.toString(),
                fontSize = 46.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 46.sp,
                    fontFeatureSettings = "tnum"
                )
            )
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "/ 100",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Luxury 60-Tick Holographic Liquid Glass Precision Chronograph Countdown Timer:
 * - Sculpted frosted crystal outer bezel & inner glass dial with sweeping specular reflection
 * - 60 precision chronograph tick marks illuminating dynamically with elapsed progress
 * - Multi-stop glowing liquid glass progress tube + pure-white caustic highlight strand + comet orb
 * - Breathing focus aura, orbiting serenity particles, live pulsing status LED, and crisp tabular clock
 */
@Composable
fun FocusTimerRing(
    progressFraction: Float,
    timeText: String,
    statusLabel: String,
    ringColor: Color,
    isRunning: Boolean = true,
    modifier: Modifier = Modifier,
    size: Dp = 300.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "timerRing"
    )
    val inf = rememberInfiniteTransition(label = "chronographAnim")
    val breatheScale by inf.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breatheRing"
    )
    val orbitPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chronoOrbit"
    )
    val sheenProgress by inf.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "dialSheen"
    )
    val ledAlpha by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "statusLed"
    )

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val bezelTop = if (isDark) Color(0xFF202A3F) else Color.White.copy(alpha = 0.92f)
    val bezelBottom = if (isDark) Color(0xFF111827) else Color(0xFFE3EEFF)
    val dialTop = if (isDark) Color(0xFF182032) else Color.White.copy(alpha = 0.96f)
    val dialBottom = if (isDark) Color(0xFF0E1422) else Color(0xFFF0F7FF)
    val grooveColor = if (isDark) Color(0xFF263147) else Color(0xFFD5E4F7)
    val secondaryGlow = lerp(ringColor, Color(0xFF06B6D4), 0.45f)
    val brightCore = lerp(ringColor, Color.White, 0.35f)
    val percentText = "${(animatedProgress * 100f).toInt().coerceIn(0, 100)}%"

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val outerAuraR = (minDim * 0.50f) * if (isRunning) breatheScale else 0.98f
            val bezelR = minDim * 0.44f
            val arcR = minDim * 0.39f
            val tickOuterR = minDim * 0.342f
            val tickInnerR = minDim * 0.312f
            val innerDialR = minDim * 0.295f
            val strokeWidth = 14.dp.toPx()
            val arcTopLeft = Offset(center.x - arcR, center.y - arcR)
            val arcSize = Size(arcR * 2f, arcR * 2f)

            // 1. Ambient breathing focus aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = if (isRunning) 0.26f else 0.12f),
                        secondaryGlow.copy(alpha = if (isRunning) 0.10f else 0.03f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerAuraR
                ),
                radius = outerAuraR,
                center = center
            )

            // 2. Orbiting serene focus motes around chronograph outer halo
            if (isRunning) {
                for (m in 0 until 4) {
                    val a = orbitPhase + (m * PI.toFloat() / 2f)
                    val moteR = minDim * 0.472f
                    val pos = Offset(center.x + moteR * cos(a), center.y + moteR * sin(a))
                    drawCircle(color = secondaryGlow.copy(alpha = 0.28f), radius = 5.5.dp.toPx(), center = pos)
                    drawCircle(color = Color.White.copy(alpha = 0.92f), radius = 2.2.dp.toPx(), center = pos)
                }
            }

            // 3. Sculpted Liquid Glass outer chronograph casing
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(bezelTop, bezelBottom),
                    start = Offset(center.x - bezelR, center.y - bezelR),
                    end = Offset(center.x + bezelR, center.y + bezelR)
                ),
                radius = bezelR,
                center = center
            )
            // Specular bevel highlight on outer bezel
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.28f else 0.98f),
                        ringColor.copy(alpha = 0.32f),
                        Color.White.copy(alpha = if (isDark) 0.12f else 0.78f)
                    )
                ),
                radius = bezelR,
                center = center,
                style = Stroke(width = 1.8.dp.toPx())
            )

            // 4. Recessed glass progress groove
            drawArc(
                color = grooveColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // 5. Luminous multi-stop Liquid Glass progress tube
            val sweep = 360f * animatedProgress
            if (sweep > 1.5f) {
                // Soft outer glow bloom
                drawArc(
                    color = ringColor.copy(alpha = 0.28f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth + 7.dp.toPx(), cap = StrokeCap.Round)
                )
                // Primary iridescent liquid tube
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(ringColor, secondaryGlow, brightCore),
                        start = Offset(center.x, center.y - arcR),
                        end = Offset(center.x + arcR, center.y + arcR)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                // Inner glossy white liquid reflection line
                drawArc(
                    color = Color.White.copy(alpha = 0.52f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 6. 60 Precision Chronograph Tick Marks (12 bold cardinal + 48 fine)
            val totalTicks = 60
            val litTicks = (animatedProgress * totalTicks).toInt()
            for (i in 0 until totalTicks) {
                val angleDeg = -90f + (i * 6f)
                val rad = angleDeg * PI / 180.0
                val isCardinal = i % 5 == 0
                val isLit = i <= litTicks && animatedProgress > 0.005f
                val inner = if (isCardinal) tickInnerR - 3.dp.toPx() else tickInnerR
                val p1 = Offset(center.x + (inner * cos(rad)).toFloat(), center.y + (inner * sin(rad)).toFloat())
                val p2 = Offset(center.x + (tickOuterR * cos(rad)).toFloat(), center.y + (tickOuterR * sin(rad)).toFloat())
                drawLine(
                    color = when {
                        isLit && isCardinal -> ringColor
                        isLit -> secondaryGlow.copy(alpha = 0.72f)
                        isCardinal -> grooveColor.copy(alpha = 0.95f)
                        else -> grooveColor.copy(alpha = 0.55f)
                    },
                    start = p1,
                    end = p2,
                    strokeWidth = if (isCardinal) 2.2.dp.toPx() else 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // 7. Frosted Inner Crystal Dial Face + Glossy Top Reflection
            drawCircle(
                brush = Brush.verticalGradient(colors = listOf(dialTop, dialBottom)),
                radius = innerDialR,
                center = center
            )
            // Sweeping subtle glass light sheen across inner dial
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.42f),
                        Color.Transparent
                    ),
                    start = Offset(center.x - innerDialR + innerDialR * 2f * sheenProgress - innerDialR * 0.4f, center.y - innerDialR),
                    end = Offset(center.x - innerDialR + innerDialR * 2f * sheenProgress + innerDialR * 0.4f, center.y + innerDialR)
                ),
                radius = innerDialR,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isDark) 0.16f else 0.92f),
                radius = innerDialR,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            // 8. Triple-layer Glowing Comet Orb riding the exact countdown progress tip
            if (sweep > 1.5f) {
                val angleRad = ((-90f + sweep) * PI / 180.0)
                val tip = Offset(
                    center.x + (arcR * cos(angleRad)).toFloat(),
                    center.y + (arcR * sin(angleRad)).toFloat()
                )
                drawCircle(color = ringColor.copy(alpha = 0.36f), radius = 14.dp.toPx(), center = tip)
                drawCircle(color = secondaryGlow, radius = 7.5.dp.toPx(), center = tip)
                drawCircle(color = Color.White, radius = 3.8.dp.toPx(), center = tip)
            }
        }

        // Center Dial Typography & Live Pulsing Beacon
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = ringColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ringColor.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ringColor.copy(alpha = if (isRunning) ledAlpha else 0.55f))
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ringColor
                    )
                }
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = percentText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Pill-style tactile selectable chip with soft surface fill (no harsh gray outlines).
 */
@Composable
fun SelectableOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    leadingIcon: ImageVector? = null
) {
    val isLiquidGlass = LocalLiquidGlass.current
    val accent = dotColor ?: MaterialTheme.colorScheme.primary
    val containerColor by animateColorAsState(
        targetValue = when {
            selected && isLiquidGlass -> accent.copy(alpha = 0.18f)
            selected -> accent.copy(alpha = 0.14f)
            isLiquidGlass -> Color.White.copy(alpha = 0.72f)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(180),
        label = "chipBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) accent else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(180),
        label = "chipText"
    )
    val chipBorder = when {
        selected -> BorderStroke(1.5.dp, accent)
        isLiquidGlass -> BorderStroke(1.1.dp, Color.White.copy(alpha = 0.92f))
        else -> BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(CircleShape)
            .bounceClick(scaleDown = 0.96f, onClick = onClick),
        shape = CircleShape,
        color = containerColor,
        border = chipBorder
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            } else if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = textColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> SingleChoiceChipGroup(
    options: List<T>,
    selected: T,
    labelProvider: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    dotColorProvider: ((T) -> Color?)? = null,
    iconProvider: ((T) -> ImageVector?)? = null
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            SelectableOptionChip(
                label = labelProvider(option),
                selected = option == selected,
                onClick = { onSelect(option) },
                dotColor = dotColorProvider?.invoke(option),
                leadingIcon = iconProvider?.invoke(option)
            )
        }
    }
}

@Composable
fun FlatNoticeBanner(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Info,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val isLiquidGlass = LocalLiquidGlass.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isLiquidGlass) Color.White.copy(alpha = 0.78f) else accentColor.copy(alpha = 0.09f),
        border = if (isLiquidGlass) BorderStroke(1.2.dp, accentColor.copy(alpha = 0.38f)) else null
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconBadge(
                icon = icon,
                tint = accentColor,
                size = 34.dp,
                iconSize = 18.dp,
                cornerRadius = 10.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (actionLabel != null && onActionClick != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clickable(role = Role.Button, onClick = onActionClick),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Animated illustrated empty state with gentle floating SVG art & clear CTA.
 */
@Composable
fun IllustratedEmptyState(
    @DrawableRes illustrationRes: Int,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AnimatedIllustrationStage(
            illustrationRes = illustrationRes,
            size = 152.dp
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = actionLabel,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor
        )
    }
}
