package com.dumb.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White

// Тёмная iOS-like OLED-тема: материалы, стекло, мягкие поверхности.
object BloomColors {
    val Black = Color(0xFF000000)
    val Graphite = Color(0xFF0C0C0E)
    val Surface = Color(0xFF0C0C0E)
    val SurfaceHigh = Color(0xFF1C1C1F)
    val Outline = Color(0xFF2C2C30)
    val TextDim = Color(0xFF8E8E93)
    val Bubble = Color(0xFF1C1C1F)
    val Mine = White
    val MineText = Color.Black
    val Accent = White
    val Glass = Color(0x55121216)
    val Separ = Color(0x22FFFFFF)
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
