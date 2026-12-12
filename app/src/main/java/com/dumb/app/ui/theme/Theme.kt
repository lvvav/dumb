package com.dumb.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White

// AMOLED: фон чисто чёрный, поверхности почти чёрные, акцент белый.
object DumbColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF0E0E10)
    val SurfaceHigh = Color(0xFF1A1A1E)
    val Outline = Color(0xFF26262B)
    val TextDim = Color(0xFF8A8A93)
    val Bubble = Color(0xFF1C1C21)
    val Mine = White
    val MineText = Color.Black
    val Accent = Color(0xFF7C4DFF)
}

private val DumbDark = darkColorScheme(
    background = DumbColors.Black,
    surface = DumbColors.Surface,
    surfaceVariant = DumbColors.SurfaceHigh,
    surfaceContainer = DumbColors.Surface,
    outline = DumbColors.Outline,
    primary = White,
    onPrimary = Color.Black,
    secondary = DumbColors.Accent,
    onBackground = White,
    onSurface = White,
    onSurfaceVariant = DumbColors.TextDim
)

@Composable
fun DumbTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DumbDark, typography = DumbTypography, content = content)
}
