package com.focusgate.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.focusgate.app.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = AccentBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF334155),
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceSubtle,
    onSecondaryContainer = LightPrimaryText,
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightSurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightSurfaceSubtle,
    onSurfaceVariant = LightSecondaryText,
    outline = LightDivider,
    outlineVariant = LightDivider,
    error = ErrorRed,
    onError = Color.White
)

private val LiquidGlassColorScheme = lightColorScheme(
    primary = GlassPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EAFF),
    onPrimaryContainer = Color(0xFF173680),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    background = GlassBackgroundBase,
    onBackground = GlassPrimaryText,
    surface = GlassSurfaceFrosted,
    onSurface = GlassPrimaryText,
    surfaceVariant = GlassSurfaceSubtle,
    onSurfaceVariant = GlassSecondaryText,
    outline = GlassDivider,
    outlineVariant = GlassDivider,
    error = ErrorRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = AccentBlueDark,
    onPrimary = Color(0xFF0A192F),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = DarkSecondaryText,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceSubtle,
    onSecondaryContainer = DarkPrimaryText,
    tertiary = SuccessGreenDark,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSurfaceSubtle,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkDivider,
    outlineVariant = DarkDivider,
    error = ErrorRedDark,
    onError = DarkBackground
)

// Clean modern geometry
private val FocusGateShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun FocusGateTheme(
    themeMode: ThemeMode = ThemeMode.LIQUID_GLASS,
    content: @Composable () -> Unit
) {
    val isLiquidGlass = themeMode == ThemeMode.LIQUID_GLASS
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.LIQUID_GLASS -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        isLiquidGlass -> LiquidGlassColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalLiquidGlass provides isLiquidGlass) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FocusGateTypography,
            shapes = FocusGateShapes,
            content = content
        )
    }
}
