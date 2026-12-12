package com.dumb.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.animation.core.Spring

// Текст, который плавно сменяется при изменении (подпись кнопки, статус, заголовок).
@Composable
fun CrossfadeText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 4 }) togetherWith
                (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 4 })
        },
        label = "crossfadeText",
        modifier = modifier
    ) { t -> Text(t, style = style, color = color) }
}

// Цвет, который плавно перетекает в новый.
@Composable
fun animatedColor(target: Color): Color =
    animateColorAsState(target, tween(260), label = "animatedColor").value

// Масштаб выбранного элемента: выбранный чуть больше, с пружинкой.
@Composable
fun animatedScale(selected: Boolean): Float =
    animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "animatedScale"
    ).value
