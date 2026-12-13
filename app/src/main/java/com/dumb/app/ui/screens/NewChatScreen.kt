package com.dumb.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dumb.app.data.ChatRepository
import com.dumb.app.data.ProfileRepository
import com.dumb.app.ui.CircleButton
import com.dumb.app.ui.EnterAnimation
import com.dumb.app.ui.pressScale
import com.dumb.app.ui.theme.BloomColors
import com.dumb.app.ui.CrossfadeText
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewChatScreen(onBack: () -> Unit, onCreated: (String, String) -> Unit) {
    var isGroup by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var usernames by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    EnterAnimation {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(Modifier.statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Назад", onBack)
                Spacer(Modifier.width(12.dp))
                Text("Новый чат", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
            Spacer(Modifier.height(24.dp))

            // Переключатель: личный чат или группа
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(BloomColors.Surface).padding(4.dp)
            ) {
                listOf("Личный" to false, "Группа" to true).forEach { (label, group) ->
                        val segColor by animateColorAsState(if (isGroup == group) MaterialTheme.colorScheme.primary else Color.Transparent, tween(260), label = "seg")
                    Box(
                        Modifier
                            .weight(1f)
                            .pressScale { isGroup = group }
                            .clip(RoundedCornerShape(20.dp))
                            .background(segColor)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (isGroup == group) Color.Black else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            if (isGroup) {
                OutlinedTextField(
                    value = title, onValueChange = { title = it }, singleLine = true,
                    label = { Text("Название группы") }, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
            }
            OutlinedTextField(
                value = usernames,
                onValueChange = { usernames = it },
                singleLine = !isGroup,
                label = { Text(if (isGroup) "Никнеймы через запятую" else "Никнейм собеседника") },
                modifier = Modifier.fillMaxWidth()
            )

            error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = Color(0xFFE5484D), style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .pressScale {
                        if (busy) return@pressScale
                        busy = true
                        error = null
                        scope.launch {
                            runCatching {
                                val names = usernames.split(",").map { it.trim().removePrefix("@") }.filter { it.isNotEmpty() }
                                require(names.isNotEmpty()) { "Укажи хотя бы один никнейм" }
                                val ids = names.map { name ->
                                    ProfileRepository.findByUsername(name)?.id
                                        ?: error("Не найден пользователь @$name")
                                }
                                val type = if (isGroup) "group" else "direct"
                                val chatTitle = if (isGroup) title.ifBlank { "Группа" } else null
                                val chatId = ChatRepository.createChat(type, chatTitle, ids)
                                onCreated(chatId, chatTitle ?: names.first())
                            }.onFailure { error = it.message ?: "Не удалось создать чат" }
                            busy = false
                        }
                    }
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (busy) BloomColors.SurfaceHigh else MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                CrossfadeText(if (busy) "Создаём…" else "Создать", style = MaterialTheme.typography.titleMedium, color = if (busy) MaterialTheme.colorScheme.onSurface else Color.Black)
            }
        }
    }
}
