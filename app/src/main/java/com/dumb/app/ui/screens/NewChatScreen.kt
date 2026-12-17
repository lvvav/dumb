package com.dumb.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dumb.app.data.ChatRepository
import com.dumb.app.data.ProfileRepository
import com.dumb.app.ui.AppBottomBar
import com.dumb.app.ui.AppTab
import com.dumb.app.ui.CrossfadeText
import com.dumb.app.ui.EnterAnimation
import com.dumb.app.ui.GlassSurface
import com.dumb.app.ui.pressScale
import com.dumb.app.ui.AmbientBackground
import com.dumb.app.ui.theme.BloomColors
import kotlinx.coroutines.launch

// Вкладка «Контакты»: создание личного чата или группы. Нижняя панель та же, что и на остальных вкладках.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewChatScreen(onBack: () -> Unit, onCreated: (String, String) -> Unit, onTab: (AppTab) -> Unit = {}) {
    var isGroup by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var usernames by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    EnterAnimation {
        Box {
        AmbientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { AppBottomBar(AppTab.CONTACTS, onTab) }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()).statusBarsPadding().padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(12.dp))
                Text("Контакты", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(12.dp))

                // Поиск / никнейм сверху
                GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                    OutlinedTextField(
                        value = usernames,
                        onValueChange = { usernames = it },
                        singleLine = true,
                        placeholder = { Text("Поиск по никнейму") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                }
                Spacer(Modifier.height(16.dp))

                // Переключатель «Личный / Группа» в стеклянной капсуле
                GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Row(Modifier.padding(4.dp)) {
                        listOf("Личный" to false, "Группа" to true).forEach { (label, group) ->
                            val segColor by animateColorAsState(
                                if (isGroup == group) Color.White else Color.Transparent,
                                tween(260),
                                label = "seg"
                            )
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
                                    color = if (isGroup == group) Color.Black else BloomColors.TextDim,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Карточка с полями ввода
                GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        if (isGroup) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                singleLine = true,
                                label = { Text("Название группы") },
                                leadingIcon = { Icon(Icons.Rounded.Group, contentDescription = null) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                        OutlinedTextField(
                            value = usernames,
                            onValueChange = { usernames = it },
                            singleLine = !isGroup,
                            label = { Text(if (isGroup) "Никнеймы через запятую" else "Никнейм собеседника") },
                            leadingIcon = { Icon(if (isGroup) Icons.Rounded.Group else Icons.Rounded.Person, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                error?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, color = Color(0xFFCFCFCF), style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.weight(1f))

                // Кнопка создания: белая капсула с чёрным текстом
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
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
                        .background(if (busy) BloomColors.SurfaceHigh else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    CrossfadeText(
                        if (busy) "Создаём…" else "Создать",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (busy) MaterialTheme.colorScheme.onSurface else Color.Black
                    )
                }
            }
        }
    }
        }
    }
