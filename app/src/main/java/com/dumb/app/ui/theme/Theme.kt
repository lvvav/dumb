package com.dumb.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * iOS Dark Mode–like palette (Messages / Settings / system materials).
 */
object BloomColors {
    val Black = Color(0xFF000000)
    val Graphite = Color(0xFF1C1C1E)
    val Surface = Color(0xFF2C2C2E)
    val SurfaceHigh = Color(0xFF3A3A3C)
    val Outline = Color(0xFF48484A)
    val TextDim = Color(0xFF8E8E93)
    val Separ = Color(0x33FFFFFF)

    // iMessage-style bubbles
    val Bubble = Color(0xFF3A3A3C)
    val Mine = Color(0xFF0A84FF)
    val MineText = Color.White
    val Accent = Color(0xFF0A84FF)
    val Green = Color(0xFF30D158)
    val Red = Color(0xFFFF453A)
    val Orange = Color(0xFFFF9F0A)
    val Glass = Color(0xCC1C1C1E)
    val Fill = Color(0xFF1C1C1E)
    val Grouped = Color(0xFF000000)
}

private val BloomDark = darkColorScheme(
    background = BloomColors.Black,
    surface = BloomColors.Graphite,
    surfaceVariant = BloomColors.Surface,
    surfaceContainer = BloomColors.Graphite,
    outline = BloomColors.Outline,
    primary = BloomColors.Accent,
    onPrimary = Color.White,
    secondary = BloomColors.Accent,
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = BloomColors.TextDim,
    error = BloomColors.Red
)

@Composable
fun BloomTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BloomDark, typography = BloomTypography, content = content)
}
