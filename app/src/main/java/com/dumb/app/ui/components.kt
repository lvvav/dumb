package com.dumb.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dumb.app.ui.theme.BloomColors

// Пружинистое нажатие: элемент немного сжимается и возвращается.
fun Modifier.pressScale(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "press"
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}

// Перегрузка: завершающая лямбда передаётся в onClick, а не в filled.
@Composable
fun CircleButton(icon: ImageVector, description: String, onClick: () -> Unit) =
    CircleButton(icon, description, onClick, false)

@Composable
fun CircleButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    filled: Boolean = false
) {
    // Стеклянная круглая кнопка в шапках; filled — белая акцентная
    GlassSurface(
        Modifier.size(40.dp).pressScale(onClick),
        shape = CircleShape,
        tint = if (filled) BloomColors.Accent else BloomColors.Surface
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = description,
                tint = if (filled) Color.White else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

// Появление экрана: fade + лёгкий подъём + soft scale (iOS-like).
@Composable
fun EnterAnimation(content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(380)) +
            slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 14 } +
            scaleIn(tween(420, easing = FastOutSlowInEasing), initialScale = 0.98f)
    ) { content() }
}

// Плавная смена иконки: новая появляется с поворотом и масштабом, старая уходит.
@Composable
fun <T> IconSwap(state: T, content: @Composable (T) -> Unit) {
    AnimatedContent(
        targetState = state,
        transitionSpec = {
            (fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.5f) +
                slideInVertically(tween(240)) { it / 3 }) togetherWith
                (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.5f) +
                    slideOutVertically(tween(180)) { -it / 3 })
        },
        label = "iconSwap"
    ) { content(it) }
}

// Кнопка с поворотом: например, «+» плавно становится «×», когда открыто меню.
@Composable
fun RotatingIconButton(icon: ImageVector, description: String, rotated: Boolean, onClick: () -> Unit) {
    val angle by animateFloatAsState(
        targetValue = if (rotated) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "rotate"
    )
    Box(
        Modifier
            .size(44.dp)
            .pressScale(onClick)
            .clip(CircleShape)
            .background(BloomColors.Surface),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.graphicsLayer { rotationZ = angle }
        )
    }
}
