package com.dumb.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dumb.app.data.AuthRepository
import com.dumb.app.ui.pressScale
import com.dumb.app.ui.AmbientBackground
import com.dumb.app.ui.theme.BloomColors
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(onLoggedIn: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var codeSent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val btnRadius by animateDpAsState(if (busy) 16.dp else 28.dp, tween(260), label = "btn")

    fun run(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            runCatching { action() }.onFailure {
                error = it.message ?: "Что-то пошло не так, попробуй ещё раз"
            }
            busy = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        AmbientBackground()
        Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                WaveLogo(Modifier.size(120.dp))
                Spacer(Modifier.height(24.dp))
                Text(
                    "Bloom",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Общайся голосом, видео и словами.\nБез лишнего шума.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = BloomColors.TextDim,
                    textAlign = TextAlign.Center
                )
            }

            // Плавающая стеклянная панель входа
            com.dumb.app.ui.LiquidBar(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .pressScale { run { AuthRepository.signInWithGoogle() } }
                            .clip(RoundedCornerShape(btnRadius))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (busy) "Входим…" else "Войти через Google",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.Black
                        )
                    }
                    if (error != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(error!!, color = Color(0xFFCFCFCF), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
    }
}

// Логотип: две белые волны, которые медленно плывут. Тот же мотив, что и иконка приложения.
@Composable
private fun WaveLogo(modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "logo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "logoPhase"
    )
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun wave(baseY: Float, amp: Float, shift: Float, color: Color, width: Float) {
            val path = Path()
            var x = 0f
            path.moveTo(0f, baseY + amp * sin(shift))
            while (x <= w) {
                path.lineTo(x, baseY + amp * sin((x / w) * 2f * PI.toFloat() + shift))
                x += 2f
            }
            drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round))
        }
        wave(h * 0.42f, h * 0.14f, phase, Color.White, h * 0.07f)
        wave(h * 0.62f, h * 0.12f, phase + PI.toFloat() / 2, Color.White.copy(alpha = 0.45f), h * 0.05f)
    }
}
