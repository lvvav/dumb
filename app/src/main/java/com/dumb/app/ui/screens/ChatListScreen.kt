package com.dumb.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin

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
    val filtered = when (folder) {
        1 -> sorted.filter { it.type == "direct" }
        2 -> sorted.filter { it.type != "direct" }
        else -> sorted
    }

    // Прокрутили список вниз — нижняя панель сжимается
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val barCompact by androidx.compose.runtime.remember {
        androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 }
    }

    EnterAnimation {
        Scaffold(
            containerColor = BloomColors.Black,
            topBar = {
                // При прокрутке шапка получает плотный фон (scroll edge)
                Row(Modifier.fillMaxWidth().background(if (barCompact) BloomColors.Black.copy(alpha = 0.92f) else Color.Transparent).statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CrossfadeText("Чаты", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                    CircleButton(Icons.Filled.Star, "Лента", onOpenFeed)
                    Spacer(Modifier.width(8.dp))
                    CircleButton(Icons.Filled.Settings, "Настройки", onOpenSettings)
                }
            },
            // Плавающая панель и круглая кнопка создания чата рядом с ней
            bottomBar = {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { AppBottomBar(AppTab.CHATS, onTab, compact = barCompact) }
                    GlassSurface(Modifier.padding(end = 16.dp).size(60.dp).pressScale(onNewChat), shape = CircleShape) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, contentDescription = "Новый чат", tint = MaterialTheme.colorScheme.onBackground)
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
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Все", "Личные", "Группы").forEachIndexed { i, name ->
                            FolderPill(name, active = folder == i) { folder = i }
                        }
                    }
                LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(filtered, key = { it.id }) { chat ->
                        ChatRow(
                            chat,
                            compact = Prefs.compactList,
                            modifier = Modifier.animateItem(),
                            onClick = { onOpenChat(chat.id, chat.title) },
                            onLong = { menuFor = chat }
                        )
                    }
                }
                }
            }
        }
    }

    menuFor?.let { chat ->
        ModalBottomSheet(
            onDismissRequest = { menuFor = null },
            containerColor = Color(0xE6161618),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(Modifier.padding(bottom = 28.dp)) {
                val pinned = ChatPrefs.isPinned(chat.id)
                val muted = ChatPrefs.isMuted(chat.id)
                MenuAction(Icons.Filled.PushPin, if (pinned) "Открепить" else "Закрепить") {
                    ChatPrefs.setPinned(chat.id, !pinned)
                    revision++
                    menuFor = null
                }
                MenuAction(if (muted) Icons.Filled.Notifications else Icons.Filled.NotificationsOff, if (muted) "Включить уведомления" else "Выключить уведомления") {
                    ChatPrefs.setMuted(chat.id, !muted)
                    revision++
                    menuFor = null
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
        if (ChatPrefs.isPinned(chat.id)) Icon(Icons.Filled.PushPin, contentDescription = "Закреплён", tint = BloomColors.TextDim)
        if (ChatPrefs.isMuted(chat.id)) Icon(Icons.Filled.NotificationsOff, contentDescription = "Без уведомлений", tint = BloomColors.TextDim)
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
            .background(if (active) Color.White else Color(0xB8161618))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(name, style = MaterialTheme.typography.labelSmall, color = if (active) Color.Black else BloomColors.TextDim)
    }
}
