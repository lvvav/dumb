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
    shape: Shape = RoundedCornerShape(16.dp),
    tint: Color? = null,
    elevation: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .then(
                if (elevation > 0.dp) Modifier.shadow(
                    elevation = elevation,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.25f)
                ) else Modifier
            )
            .clip(shape)
            .background(tint ?: BloomColors.Surface)
            .border(0.5.dp, Color.White.copy(alpha = 0.08f), shape)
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
            .shadow(12.dp, shape, clip = false, ambientColor = Color.Black.copy(0.4f), spotColor = Color.Black.copy(0.3f))
            .clip(shape)
            .background(Color(0xE61C1C1E))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(0.12f), Color.White.copy(0.04f), Color.Transparent)
                )
            )
            .border(0.5.dp, Color.White.copy(0.14f), shape)
    ) { content() }
}

@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    GlassSurface(modifier = modifier, shape = RoundedCornerShape(12.dp), content = content)
}
