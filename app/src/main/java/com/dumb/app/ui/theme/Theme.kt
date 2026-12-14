package com.dumb.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White

// Строго монохромная тёмная тема (OLED): чёрный фон, графитовые поверхности, белый акцент, без цветных пятен.
object BloomColors {
    val Black = Color(0xFF000000)
    val Graphite = Color(0xFF0A0A0A)
    val Surface = Color(0xFF0A0A0A)
    val SurfaceHigh = Color(0xFF1C1C1E)
    val Outline = Color(0xFF1C1C1E)
    val TextDim = Color(0xFF8E8E93)
    val Bubble = Color(0xFF18181A)
    val Mine = White
    val MineText = Color.Black
    val Accent = White
}

private val BloomDark = darkColorScheme(
    background = BloomColors.Black,
    surface = BloomColors.Surface,
    surfaceVariant = BloomColors.SurfaceHigh,
    surfaceContainer = BloomColors.Surface,
    outline = BloomColors.Outline,
    primary = White,
    onPrimary = Color.Black,
    secondary = BloomColors.Accent,
    onBackground = White,
    onSurface = White,
    onSurfaceVariant = BloomColors.TextDim
)

@Composable
fun BloomTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BloomDark, typography = BloomTypography, content = content)
}
