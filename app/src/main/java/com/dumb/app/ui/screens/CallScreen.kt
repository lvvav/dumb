package com.dumb.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dumb.app.data.CallRepository
import com.dumb.app.ui.EnterAnimation
import com.dumb.app.ui.pressScale
import com.dumb.app.ui.AmbientBackground
import com.dumb.app.ui.theme.BloomColors
import com.dumb.app.ui.CrossfadeText
import kotlinx.coroutines.launch
import org.jitsi.meet.sdk.JitsiMeetActivity
import org.jitsi.meet.sdk.JitsiMeetConferenceOptions
import java.net.URL

// Звонок: сигнализация (звонит / ответили / завершён) через базу, сам разговор — Jitsi.
// Микрофон, камера, аудио/видео и демонстрация экрана — кнопками внутри Jitsi.
@Composable
fun CallScreen(callId: String, chatId: String, incoming: Boolean, onEnd: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("ringing") }
    var error by remember { mutableStateOf<String?>(null) }
    val room = "dumb-$callId"

    fun openConference() {
        val options = JitsiMeetConferenceOptions.Builder()
            .setServerURL(URL("https://meet.jit.si"))
            .setRoom(room)
            .setAudioMuted(false)
            .setVideoMuted(false)
            .setWelcomePageEnabled(false)
            .build()
        JitsiMeetActivity.launch(context, options)
    }

    LaunchedEffect(callId) {
        runCatching {
            CallRepository.listen(callId) { s ->
                status = s
                if (s == "ended") onEnd()
            }
        }
    }

    // Как только звонок принят, открываем разговор (у обоих участников)
    var opened by remember { mutableStateOf(false) }
    LaunchedEffect(status) {
        if (status == "active" && !opened) {
            opened = true
            openConference()
        }
    }

    val transition = rememberInfiniteTransition(label = "ring")
    val ringScale by transition.animateFloat(1f, 1.9f, infiniteRepeatable(tween(1800), RepeatMode.Restart), label = "scale")
    val ringAlpha by transition.animateFloat(0.35f, 0f, infiniteRepeatable(tween(1800), RepeatMode.Restart), label = "alpha")

    EnterAnimation {
        Box(Modifier.fillMaxSize()) {
        AmbientBackground()
        Box(Modifier.fillMaxSize().padding(28.dp)) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (status != "active") {
                    Box(
                        Modifier.size(120.dp)
                            .graphicsLayer { scaleX = ringScale; scaleY = ringScale; alpha = ringAlpha }
                            .clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                    )
                }
                Box(Modifier.size(120.dp).clip(CircleShape).background(BloomColors.SurfaceHigh), contentAlignment = Alignment.Center) {
                    Text("?", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                }
            }
            Spacer(Modifier.height(20.dp))
            CrossfadeText(
                when {
                    status == "active" -> "Звонок идёт"
                    incoming -> "Входящий звонок"
                    else -> "Вызов…"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = Color(0xFFCFCFCF))
            }
            Spacer(Modifier.height(48.dp))

            when {
                status == "ringing" && incoming -> Row(
                    horizontalArrangement = Arrangement.spacedBy(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundAction(Color(0xFFCFCFCF), "Отклонить") {
                        scope.launch { runCatching { CallRepository.setStatus(callId, "ended") }; onEnd() }
                    }
                    RoundAction(Color(0xFFE8E8E8), "Ответить") {
                        scope.launch {
                            runCatching { CallRepository.setStatus(callId, "active") }
                                .onSuccess { status = "active" }
                                .onFailure { error = "Не удалось ответить, попробуй ещё раз" }
                        }
                    }
                }
                status == "active" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TextButton(onClick = { openConference() }) {
                        Text("Открыть разговор", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Spacer(Modifier.height(24.dp))
                    RoundAction(Color(0xFFCFCFCF), "Завершить") {
                        scope.launch { runCatching { CallRepository.setStatus(callId, "ended") }; onEnd() }
                    }
                }
                else -> RoundAction(Color(0xFFCFCFCF), "Отменить") {
                    scope.launch { runCatching { CallRepository.setStatus(callId, "ended") }; onEnd() }
                }
            }
        }
        } // padded content
        } // root box
    }
}

@Composable
private fun RoundAction(color: Color, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(68.dp).pressScale(onClick).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Rounded.Call, contentDescription = description, tint = Color.Black) }
}
