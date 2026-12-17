package com.dumb.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Монохром: чёрный / серый / белый. Без цветных акцентов.
 */
object BloomColors {
    val Black = Color(0xFF050505)
    val Graphite = Color(0xFF121212)
    val Surface = Color(0xFF1A1A1A)
    val SurfaceHigh = Color(0xFF262626)
    val Outline = Color(0xFF333333)
    val TextDim = Color(0xFF9A9A9A)
    val Separ = Color(0x22FFFFFF)

    val Bubble = Color(0xFF1F1F1F)       // чужие
    val Mine = Color(0xFFE8E8E8)         // свои — светлые
    val MineText = Color(0xFF0A0A0A)
    val Accent = Color(0xFFF2F2F2)       // белый акцент
    val Green = Color(0xFFB0B0B0)
    val Red = Color(0xFFE0E0E0)
    val Orange = Color(0xFFC8C8C8)
    val Glass = Color(0xCC141414)
    val Fill = Color(0xFF141414)
    val Grouped = Color(0xFF050505)
}

private val BloomDark = darkColorScheme(
    background = BloomColors.Black,
    surface = BloomColors.Graphite,
    surfaceVariant = BloomColors.Surface,
    surfaceContainer = BloomColors.Graphite,
    outline = BloomColors.Outline,
    primary = BloomColors.Accent,
    onPrimary = Color.Black,
    secondary = BloomColors.Accent,
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = BloomColors.TextDim,
    error = Color(0xFFCFCFCF)
)

@Composable
fun BloomTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BloomDark, typography = BloomTypography, content = content)
}
