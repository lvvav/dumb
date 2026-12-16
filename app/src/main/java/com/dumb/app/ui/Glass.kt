package com.dumb.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeChild

val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * Liquid Glass в духе iOS: мягкая тень, specular-блик, полупрозрачная подложка.
 * Если доступен HazeState — подключаем blur через hazeChild.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    tint: Color? = null,
    elevation: Dp = 16.dp,
    content: @Composable () -> Unit
) {
    val haze = LocalHazeState.current

    val body = Modifier
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.5f),
            spotColor = Color.Black.copy(alpha = 0.4f)
        )
        .clip(shape)
        .then(
            if (haze != null) Modifier.hazeChild(state = haze)
            else Modifier
        )
        .background(Color(0x55121216))
        .background(
            Brush.verticalGradient(
                listOf(
                    Color(0x55FFFFFF),
                    Color(0x18FFFFFF),
                    Color(0x0AFFFFFF)
                )
            )
        )
        .then(if (tint != null) Modifier.background(tint) else Modifier)
        .border(
            width = 0.8.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color(0xA6FFFFFF),
                    Color(0x33FFFFFF),
                    Color(0x14FFFFFF)
                )
            ),
            shape = shape
        )

    Box(modifier.then(body)) { content() }
}

@Composable
fun LiquidBar(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(34.dp),
    content: @Composable () -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        elevation = 22.dp,
        content = content
    )
}
