package com.dumb.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dumb.app.data.AuthRepository
import com.dumb.app.ui.pressScale
import com.dumb.app.ui.theme.DumbColors
import com.dumb.app.ui.CrossfadeText
import kotlinx.coroutines.launch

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

    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Dumb", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.dp))
        Text(
            "Общайся голосом, видео и словами. Без лишнего шума.",
            style = MaterialTheme.typography.bodyLarge,
            color = DumbColors.TextDim
        )
        Spacer(Modifier.height(32.dp))

        // Вход через Google
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .pressScale { run { AuthRepository.signInWithGoogle() } }
                .clip(RoundedCornerShape(28.dp))
                .background(DumbColors.SurfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Text("Войти через Google", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        }

        Spacer(Modifier.height(24.dp))
        Text("или по почте", style = MaterialTheme.typography.bodyMedium, color = DumbColors.TextDim)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            enabled = !codeSent && !busy,
            singleLine = true,
            label = { Text("Почта") },
            modifier = Modifier.fillMaxWidth()
        )

        if (codeSent) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter { c -> c.isDigit() }.take(8) },
                enabled = !busy,
                singleLine = true,
                label = { Text("Код") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = Color(0xFFE5484D), style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .pressScale {
                    run {
                        if (!codeSent) {
                            AuthRepository.sendEmailCode(email.trim())
                            codeSent = true
                        } else {
                            AuthRepository.verifyEmailCode(email.trim(), code.trim())
                            onLoggedIn()
                        }
                    }
                }
                .clip(RoundedCornerShape(btnRadius))
                .background(if (busy) DumbColors.SurfaceHigh else MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            CrossfadeText(
                when {
                    busy -> "Подожди…"
                    codeSent -> "Войти"
                    else -> "Получить код на почту"
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (busy) MaterialTheme.colorScheme.onSurface else Color.Black
            )
        }
    }
}
