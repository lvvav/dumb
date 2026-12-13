package com.dumb.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dumb.app.data.ProfileRepository
import com.dumb.app.ui.EnterAnimation
import com.dumb.app.ui.pressScale
import com.dumb.app.ui.theme.BloomColors
import com.dumb.app.ui.CrossfadeText
import kotlinx.coroutines.launch

// Показывается один раз после первого входа: имя и никнейм, по которому тебя найдут.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupScreen(onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    EnterAnimation {
        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center) {
            Text("Как тебя зовут?", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(8.dp))
            Text(
                "По никнейму тебя смогут найти друзья. Только латиница, цифры и «_», от 3 символов.",
                style = MaterialTheme.typography.bodyLarge,
                color = BloomColors.TextDim
            )
            Spacer(Modifier.height(32.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                singleLine = true,
                label = { Text("Имя") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.lowercase().filter { c -> c.isLetterOrDigit() && c.code < 128 || c == '_' }.take(24) },
                singleLine = true,
                label = { Text("Никнейм") },
                modifier = Modifier.fillMaxWidth()
            )

            error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = Color(0xFFE5484D), style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(24.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .pressScale {
                        if (busy) return@pressScale
                        error = null
                        when {
                            name.isBlank() -> error = "Введи имя"
                            username.length < 3 -> error = "Никнейм должен быть от 3 символов"
                            else -> {
                                busy = true
                                scope.launch {
                                    runCatching { ProfileRepository.update(name.trim(), username) }
                                        .onSuccess { onDone() }
                                        .onFailure { error = "Этот никнейм занят, попробуй другой" }
                                    busy = false
                                }
                            }
                        }
                    }
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (busy) BloomColors.SurfaceHigh else MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                CrossfadeText(if (busy) "Сохраняем…" else "Продолжить", style = MaterialTheme.typography.titleMedium, color = if (busy) MaterialTheme.colorScheme.onSurface else Color.Black)
            }
        }
    }
}
