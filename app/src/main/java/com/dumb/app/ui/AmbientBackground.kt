package com.dumb.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.dumb.app.ui.theme.BloomColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Живой монохромный фон: мягкие «пятна» света, медленно дрейфующие.
 */
@Composable
fun AmbientBackground(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "ambient")
    val phase by t.animateFloat(
        0f, (Math.PI * 2).toFloat(),
        infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    Box(modifier.fillMaxSize().background(BloomColors.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Базовый вертикальный градиент
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0A0A), Color(0xFF050505), Color(0xFF0C0C0C))
                )
            )
            // Пятно 1
            val cx1 = w * (0.25f + 0.08f * sin(phase))
            val cy1 = h * (0.2f + 0.06f * cos(phase * 0.7f))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(0.07f), Color.Transparent),
                    center = Offset(cx1, cy1),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(cx1, cy1)
            )
            // Пятно 2
            val cx2 = w * (0.78f + 0.06f * cos(phase * 1.1f))
            val cy2 = h * (0.65f + 0.08f * sin(phase * 0.9f))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(0.05f), Color.Transparent),
                    center = Offset(cx2, cy2),
                    radius = w * 0.5f
                ),
                radius = w * 0.5f,
                center = Offset(cx2, cy2)
            )
            // Пятно 3 — центр
            val cx3 = w * (0.5f + 0.05f * sin(phase * 0.5f))
            val cy3 = h * (0.45f + 0.04f * cos(phase * 0.6f))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(0.035f), Color.Transparent),
                    center = Offset(cx3, cy3),
                    radius = w * 0.7f
                ),
                radius = w * 0.7f,
                center = Offset(cx3, cy3)
            )
        }
    }
}
