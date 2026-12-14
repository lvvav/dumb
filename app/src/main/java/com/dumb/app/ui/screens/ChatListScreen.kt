package com.dumb.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dumb.app.data.ChatItem
import com.dumb.app.data.ChatPrefs
import com.dumb.app.data.ChatRepository
import com.dumb.app.data.Prefs
import androidx.compose.runtime.getValue
import androidx.compose.foundation.clickable
import com.dumb.app.ui.AppBottomBar
import com.dumb.app.ui.AppTab
import com.dumb.app.ui.CircleButton
import com.dumb.app.ui.CrossfadeText
import com.dumb.app.ui.EnterAnimation
import com.dumb.app.ui.GlassSurface
import com.dumb.app.ui.pressScale
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import com.dumb.app.ui.theme.BloomColors
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatListScreen(
    onOpenChat: (String, String) -> Unit,
    onNewChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFeed: () -> Unit = {},
    onTab: (AppTab) -> Unit = {}
) {
    var chats by remember { mutableStateOf<List<ChatItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var menuFor by remember { mutableStateOf<ChatItem?>(null) }
    var plusMenu by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var menuTouch by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    var revision by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        runCatching { ChatRepository.chatItems() }
            .onSuccess { chats = it }
            .onFailure { error = it.message }
        loading = false
    }

    // Закреплённые — сверху, остальные — по алфавиту
    val sorted = remember(chats, revision) {
        chats.sortedWith(compareByDescending<ChatItem> { ChatPrefs.isPinned(it.id) }.thenBy { it.title })
    }
    // Папки: 0 — все, 1 — личные, 2 — группы
    var folder by remember { mutableStateOf(0) }
    val byFolder = when (folder) {
        1 -> sorted.filter { it.type == "direct" }
        2 -> sorted.filter { it.type != "direct" }
        else -> sorted
    }
    val filtered = byFolder.filter { query.isBlank() || it.title.contains(query, ignoreCase = true) }

    // Прокрутили список вниз — нижняя панель сжимается
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val barCompact by androidx.compose.runtime.remember {
        androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 }
    }

    EnterAnimation {
        Scaffold(
            containerColor = BloomColors.Black,
            topBar = {
                // Верхняя зона: логотип и «+» слева/справа, под ней закреплённый поиск. Фон появляется при прокрутке
                Column(Modifier.fillMaxWidth().background(if (barCompact) BloomColors.Black.copy(alpha = 0.92f) else Color.Transparent).statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CrossfadeText("Bloom", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                        Box {
                            CircleButton(Icons.Rounded.Add, "Меню", { plusMenu = true })
                            DropdownMenu(expanded = plusMenu, onDismissRequest = { plusMenu = false }) {
                                DropdownMenuItem(text = { Text("Новый чат") }, onClick = { plusMenu = false; onNewChat() })
                                DropdownMenuItem(text = { Text("Создать группу") }, onClick = { plusMenu = false; onNewChat() })
                                DropdownMenuItem(text = { Text("Лента") }, onClick = { plusMenu = false; onOpenFeed() })
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            decorationBox = { inner ->
                                if (query.isEmpty()) Text("Поиск", color = BloomColors.TextDim)
                                inner()
                            }
                        )
                    }
                }
            },
            // Плавающая панель и круглая кнопка создания чата рядом с ней
            bottomBar = {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { AppBottomBar(AppTab.CHATS, onTab, compact = barCompact) }
                    GlassSurface(Modifier.padding(end = 16.dp).size(60.dp).pressScale(onNewChat), shape = CircleShape) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Новый чат", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }
        ) { padding ->
            when {
                loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
                }
                error != null -> Text("Не удалось загрузить чаты: $error", color = Color(0xFFE5484D), modifier = Modifier.padding(padding).padding(20.dp))
                chats.isEmpty() -> Text("Чатов пока нет. Нажми + и добавь друга по никнейму.", color = BloomColors.TextDim, modifier = Modifier.padding(padding).padding(20.dp))
                // Список прокручивается под плавающей панелью (edge-to-edge)
                else -> Column(Modifier.padding(top = padding.calculateTopPadding())) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(3) { i ->
                            FolderPill(listOf("Все", "Личные", "Группы")[i], active = folder == i) { folder = i }
                        }
                    }
                LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(filtered, key = { it.id }) { chat ->
                        val pinned = ChatPrefs.isPinned(chat.id)
                        val muted = ChatPrefs.isMuted(chat.id)
                        Box(Modifier.animateItem().pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                menuTouch = down.position
                            }
                        }) {
                            ChatRow(
                                chat,
                                compact = Prefs.compactList,
                                modifier = Modifier,
                                onClick = { onOpenChat(chat.id, chat.title) },
                                onLong = { menuFor = chat }
                            )
                            // Меню открывается прямо у чата, а не снизу экрана
                            DropdownMenu(
                                expanded = menuFor?.id == chat.id,
                                onDismissRequest = { menuFor = null },
                                offset = with(density) { androidx.compose.ui.unit.DpOffset(menuTouch.x.toDp(), menuTouch.y.toDp()) }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (pinned) "Открепить" else "Закрепить") },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                    onClick = { ChatPrefs.setPinned(chat.id, !pinned); revision++; menuFor = null }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (muted) "Включить уведомления" else "Выключить уведомления") },
                                    leadingIcon = { Icon(if (muted) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff, contentDescription = null) },
                                    onClick = { ChatPrefs.setMuted(chat.id, !muted); revision++; menuFor = null }
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }

}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRow(chat: ChatItem, compact: Boolean, modifier: Modifier, onClick: () -> Unit, onLong: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0x33FFFFFF))
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(if (compact) 44.dp else 54.dp).clip(CircleShape).background(BloomColors.SurfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(chat.title.take(1), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(chat.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            if (!compact) {
                Text(if (chat.type == "group") "Группа" else "Личный чат", style = MaterialTheme.typography.bodyMedium, color = BloomColors.TextDim)
            }
        }
        if (ChatPrefs.isPinned(chat.id)) Icon(Icons.Rounded.PushPin, contentDescription = "Закреплён", tint = BloomColors.TextDim)
        if (ChatPrefs.isMuted(chat.id)) Icon(Icons.Rounded.NotificationsOff, contentDescription = "Без уведомлений", tint = BloomColors.TextDim)
    }
}

@Composable
private fun MenuAction(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressScale(onClick).padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
    }
}

// Пилюля-папка: активная белая с чёрным текстом, неактивная — тёмное стекло
@Composable
private fun FolderPill(name: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Color.White else Color(0x6B161618))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(name, style = MaterialTheme.typography.labelSmall, color = if (active) Color.Black else BloomColors.TextDim)
    }
}
