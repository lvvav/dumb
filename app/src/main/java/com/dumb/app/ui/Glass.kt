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
import com.dumb.app.ui.theme.BloomColors
import dev.chrisbanes.haze.HazeState

val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    tint: Color? = null,
    elevation: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(0.55f),
                spotColor = Color.Black.copy(0.4f)
            )
            .clip(shape)
            .background(tint ?: Color(0xE6181818))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(0.10f),
                        Color.White.copy(0.03f),
                        Color.Transparent
                    )
                )
            )
            .border(
                0.7.dp,
                Brush.verticalGradient(
                    listOf(Color.White.copy(0.22f), Color.White.copy(0.06f))
                ),
                shape
            )
    ) { content() }
}

@Composable
fun LiquidBar(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(999.dp),
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .shadow(18.dp, shape, clip = false, ambientColor = Color.Black.copy(0.5f), spotColor = Color.Black.copy(0.35f))
            .clip(shape)
            .background(Color(0xF0151515))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(0.14f), Color.White.copy(0.04f), Color.Transparent)
                )
            )
            .border(0.8.dp, Brush.verticalGradient(listOf(Color.White.copy(0.28f), Color.White.copy(0.08f))), shape)
    ) { content() }
}

@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    GlassSurface(modifier = modifier, shape = RoundedCornerShape(16.dp), elevation = 4.dp, content = content)
}
