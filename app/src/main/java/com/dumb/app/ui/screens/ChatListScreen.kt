package com.dumb.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Markunread
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import com.dumb.app.ui.AmbientBackground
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
import kotlinx.coroutines.launch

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
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var menuFor by remember { mutableStateOf<ChatItem?>(null) }
    var plusMenu by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var menuTouch by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    var revision by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    suspend fun reloadChats(showSpinner: Boolean = false) {
        if (showSpinner) refreshing = true
        runCatching { ChatRepository.chatItems() }
            .onSuccess {
                chats = it
                error = null
            }
            .onFailure { error = it.message }
        loading = false
        refreshing = false
    }

    LaunchedEffect(Unit) { reloadChats() }

    // Закреплённые сверху, остальные — по времени последнего сообщения
    val sorted = remember(chats, revision) {
        chats.sortedWith(
            compareByDescending<ChatItem> { ChatPrefs.isPinned(it.id) }
                .thenByDescending { it.lastAt ?: "" }
        )
    }
    // Папки: 0 — все, 1 — личные, 2 — группы
    var folder by remember { mutableStateOf(0) }
    val byFolder = when (folder) {
        1 -> sorted.filter { it.type == "direct" && !ChatPrefs.isArchived(it.id) }
        2 -> sorted.filter { it.type != "direct" && !ChatPrefs.isArchived(it.id) }
        3 -> sorted.filter { !ChatPrefs.isArchived(it.id) && (it.unread > 0 || ChatPrefs.isMarkedUnread(it.id)) }
        4 -> sorted.filter { ChatPrefs.isArchived(it.id) }
        else -> sorted.filter { !ChatPrefs.isArchived(it.id) }
    }
    val filtered = byFolder.filter { chat ->
        if (query.isBlank()) true
        else {
            val q = query.trim()
            chat.title.contains(q, ignoreCase = true) ||
                (chat.lastMessage?.contains(q, ignoreCase = true) == true)
        }
    }

    // Прокрутили список вниз — нижняя панель сжимается
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val barCompact by androidx.compose.runtime.remember {
        androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 }
    }

    EnterAnimation {
        Box {
        AmbientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                // Верхняя зона: логотип и «+» слева/справа, под ней закреплённый поиск. Фон появляется при прокрутке
                Column(Modifier.fillMaxWidth().background(if (barCompact) BloomColors.Black.copy(alpha = 0.92f) else Color.Transparent).statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CrossfadeText("Чаты", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                        CircleButton(Icons.Rounded.Settings, "Настройки", onOpenSettings)
                        Spacer(Modifier.width(8.dp))
                        CircleButton(Icons.Rounded.Search, "Фокус поиска") { /* search already visible */ }
                        Spacer(Modifier.width(8.dp))
                        Box {
                            CircleButton(Icons.Rounded.Add, "Меню", { plusMenu = true })
                            DropdownMenu(expanded = plusMenu, onDismissRequest = { plusMenu = false }) {
                                DropdownMenuItem(text = { Text("Новый чат") }, leadingIcon = { Icon(Icons.Rounded.Person, null) }, onClick = { plusMenu = false; onNewChat() })
                                DropdownMenuItem(text = { Text("Создать группу") }, leadingIcon = { Icon(Icons.Rounded.Group, null) }, onClick = { plusMenu = false; onNewChat() })
                                DropdownMenuItem(text = { Text("Лента") }, leadingIcon = { Icon(Icons.Rounded.Forum, null) }, onClick = { plusMenu = false; onOpenFeed() })
                                DropdownMenuItem(text = { Text("Настройки") }, leadingIcon = { Icon(Icons.Rounded.Settings, null) }, onClick = { plusMenu = false; onOpenSettings() })
                                DropdownMenuItem(text = { Text("Только непрочитанные") }, leadingIcon = { Icon(Icons.Rounded.Markunread, null) }, onClick = { plusMenu = false; folder = 3 })
                                DropdownMenuItem(text = { Text("Архив") }, leadingIcon = { Icon(Icons.Rounded.Archive, null) }, onClick = { plusMenu = false; folder = 4 })
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = BloomColors.TextDim,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                                cursorBrush = SolidColor(Color.White),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (query.isEmpty()) {
                                        Text("Поиск", color = BloomColors.TextDim)
                                    }
                                    inner()
                                }
                            )
                            if (query.isNotEmpty()) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Очистить",
                                    tint = BloomColors.TextDim,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .pressScale { query = "" }
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                AppBottomBar(
                    selected = AppTab.CHATS,
                    onTab = onTab,
                    compact = barCompact,
                    chatsBadge = chats.sumOf { it.unread }
                )
            }
        ) { padding ->
            when {
                loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
                }
                error != null -> Text("Не удалось загрузить чаты: $error", color = Color(0xFFCFCFCF), modifier = Modifier.padding(padding).padding(20.dp))
                chats.isEmpty() -> Column(Modifier.padding(padding).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(40.dp))
                    Text("Пока пусто", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text("Начни общение — добавь друга по никнейму", color = BloomColors.TextDim, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassSurface(Modifier.pressScale(onNewChat), shape = RoundedCornerShape(16.dp)) {
                            Text("Новый чат", modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp), color = Color.White)
                        }
                        GlassSurface(Modifier.pressScale(onOpenFeed), shape = RoundedCornerShape(16.dp)) {
                            Text("Лента", modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp), color = Color.White)
                        }
                    }
                }
                // Список прокручивается под плавающей панелью (edge-to-edge)
                else -> Column(Modifier.padding(top = padding.calculateTopPadding())) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(5) { i ->
                            FolderPill(listOf("Все", "Личные", "Группы", "Непрочит.", "Архив")[i], active = folder == i) { folder = i }
                        }
                    }
                    // Быстрые кнопки
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "＋ Чат" to onNewChat,
                            "Лента" to onOpenFeed,
                            "Непрочит." to { folder = 3 },
                            "Архив" to { folder = 4 }
                        ).forEach { (label, action) ->
                            GlassSurface(
                                Modifier.weight(1f).pressScale(action),
                                shape = RoundedCornerShape(14.dp),
                                elevation = 2.dp
                            ) {
                                Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }
                val pullState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = refreshing,
                    onRefresh = { scope.launch { reloadChats(showSpinner = true) } },
                    state = pullState,
                    modifier = Modifier.weight(1f)
                ) {
                LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 120.dp)) {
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
                                DropdownMenuItem(
                                    text = { Text(if (ChatPrefs.isArchived(chat.id)) "Из архива" else "В архив") },
                                    leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                    onClick = {
                                        ChatPrefs.setArchived(chat.id, !ChatPrefs.isArchived(chat.id))
                                        revision++
                                        menuFor = null
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (ChatPrefs.isMarkedUnread(chat.id)) "Пометить прочитанным" else "Пометить непрочитанным") },
                                    leadingIcon = { Icon(Icons.Rounded.Markunread, contentDescription = null) },
                                    onClick = {
                                        ChatPrefs.setMarkedUnread(chat.id, !ChatPrefs.isMarkedUnread(chat.id))
                                        revision++
                                        menuFor = null
                                    }
                                )
                            }
                        }
                    }
                }
                } // PullToRefreshBox
                } // Column
            }
        }
    }

}

    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRow(chat: ChatItem, compact: Boolean, modifier: Modifier, onClick: () -> Unit, onLong: () -> Unit) {
    val avatarSize = if (compact) 50.dp else 58.dp
    Row(
        modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(horizontal = 16.dp, vertical = if (compact) 9.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(BloomColors.SurfaceHigh)
                .border(1.dp, Color(0x22FFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                chat.title.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    chat.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (ChatPrefs.isPinned(chat.id)) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = BloomColors.TextDim, modifier = Modifier.size(13.dp))
                }
                if (ChatPrefs.isMuted(chat.id)) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = BloomColors.TextDim, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(Modifier.height(3.dp))
            val draft = ChatPrefs.draft(chat.id)
            Text(
                when {
                    draft.isNotBlank() -> "Черновик: $draft"
                    chat.lastMessage != null -> chat.lastMessage!!
                    chat.type == "group" -> "Группа"
                    else -> "Нет сообщений"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    draft.isNotBlank() -> Color(0xFFE8E8E8)
                    chat.unread > 0 || ChatPrefs.isMarkedUnread(chat.id) -> Color(0xFFE8E8E8)
                    else -> BloomColors.TextDim
                },
                maxLines = 1
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            val time = formatChatTime(chat.lastAt)
            if (time != null) {
                Text(
                    time,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (chat.unread > 0) Color.White else BloomColors.TextDim
                )
            }
            val showUnread = chat.unread > 0 || ChatPrefs.isMarkedUnread(chat.id)
            if (showUnread) {
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.White)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        when {
                            chat.unread > 99 -> "99+"
                            chat.unread > 0 -> chat.unread.toString()
                            else -> "•"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black
                    )
                }
            }
        }
    }
}

/** Короткое время для списка чатов: сегодня — часы, иначе день.месяц */
private fun formatChatTime(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val instant = java.time.Instant.parse(iso)
        val zoned = instant.atZone(java.time.ZoneId.systemDefault())
        val today = java.time.LocalDate.now()
        when {
            zoned.toLocalDate() == today ->
                zoned.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            zoned.toLocalDate() == today.minusDays(1) -> "Вчера"
            else -> zoned.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM"))
        }
    } catch (_: Exception) {
        null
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
    val bg = if (active) BloomColors.SurfaceHigh else Color.Transparent
    val fg = if (active) Color.White else BloomColors.TextDim
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .pressScale(onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(name, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}
