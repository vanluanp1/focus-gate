package com.focusgate.app.ui.theme

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exposes whether the bright, colorful Liquid Glass visual style is currently active.
 */
val LocalLiquidGlass = staticCompositionLocalOf { false }

/**
 * Transparent scaffold/top-bar color when Liquid Glass is active so the animated aurora shines through.
 */
@Composable
fun screenScaffoldBackground(): Color =
    if (LocalLiquidGlass.current) Color.Transparent else MaterialTheme.colorScheme.background

/**
 * Bright, sunlit, colorful ambient aurora backdrop behind all Liquid Glass frosted surfaces.
 * Uses smooth, low-cost GPU radial gradients so translucent glass cards refract vibrant light
 * while keeping dark text razor-sharp and readable on every Android device (API 26+).
 */
@Composable
fun LiquidGlassAmbientBackdrop(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "liquidGlassAurora")
    val orbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraOrbit"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auroraPulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Bright pearl-sky base canvas
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFF2F9FF),
                    Color(0xFFFAF5FF),
                    Color(0xFFFFF8F5),
                    Color(0xFFECFEFF)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // 2. Luminous Sky-Cyan orb (top-left)
        val c1 = Offset(
            x = w * (0.14f + 0.08f * cos(orbit)),
            y = h * (0.12f + 0.04f * sin(orbit))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GlassAuroraCyan.copy(alpha = 0.36f),
                    GlassAuroraCyan.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = c1,
                radius = w * 0.72f * pulse
            ),
            radius = w * 0.72f * pulse,
            center = c1
        )

        // 3. Radiant Lavender-Violet orb (top-right)
        val c2 = Offset(
            x = w * (0.88f + 0.06f * sin(orbit)),
            y = h * (0.20f + 0.05f * cos(orbit))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GlassAuroraViolet.copy(alpha = 0.30f),
                    GlassAuroraViolet.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = c2,
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = c2
        )

        // 4. Warm Rose-Coral prism glow (mid-right)
        val c3 = Offset(
            x = w * (0.82f - 0.07f * cos(orbit * 0.8f)),
            y = h * (0.56f + 0.05f * sin(orbit * 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GlassAuroraRose.copy(alpha = 0.24f),
                    GlassAuroraRose.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = c3,
                radius = w * 0.64f * pulse
            ),
            radius = w * 0.64f * pulse,
            center = c3
        )

        // 5. Fresh Emerald-Mint orb (lower-left)
        val c4 = Offset(
            x = w * (0.16f + 0.07f * sin(orbit * 0.7f)),
            y = h * (0.76f - 0.05f * cos(orbit * 0.7f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GlassAuroraMint.copy(alpha = 0.30f),
                    GlassAuroraMint.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = c4,
                radius = w * 0.70f
            ),
            radius = w * 0.70f,
            center = c4
        )

        // 6. Sunny Amber-Gold gleam (lower-center)
        val c5 = Offset(
            x = w * (0.52f + 0.08f * cos(orbit + 1.4f)),
            y = h * (0.90f + 0.03f * sin(orbit + 1.4f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GlassAuroraAmber.copy(alpha = 0.24f),
                    Color.Transparent
                ),
                center = c5,
                radius = w * 0.56f
            ),
            radius = w * 0.56f,
            center = c5
        )
    }
}

/**
 * Standard frosted translucent sheen gradient for Liquid Glass cards.
 */
fun liquidGlassCardBrush(tint: Color? = null): Brush {
    return if (tint == null) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.82f),
                Color(0xFFF6FAFF).copy(alpha = 0.66f),
                Color.White.copy(alpha = 0.74f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.86f),
                tint.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.72f)
            )
        )
    }
}

/**
 * Prismatic specular rim border catching white skylight at top-left and pastel cyan/violet below.
 */
fun liquidGlassRimBrush(accent: Color? = null): Brush {
    return if (accent == null) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0xFFBAE6FD).copy(alpha = 0.72f),
                Color(0xFFE9D5FF).copy(alpha = 0.62f),
                Color.White.copy(alpha = 0.90f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                accent.copy(alpha = 0.78f),
                Color.White.copy(alpha = 0.82f)
            )
        )
    }
}
