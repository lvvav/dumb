package com.dumb.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.dumb.app.data.AuthRepository
import com.dumb.app.data.ChatPrefs
import com.dumb.app.data.MediaTools
import com.dumb.app.data.MessageActions
import com.dumb.app.data.MessageKind
import com.dumb.app.data.MessageRepository
import com.dumb.app.data.ChatItem
import com.dumb.app.data.ChatRepository
import com.dumb.app.data.MessageExtras
import com.dumb.app.data.MessageStatus
import com.dumb.app.data.ReceiptRow
import com.dumb.app.data.Receipts
import com.dumb.app.data.TypingChannel
import com.dumb.app.data.MessageRow
import com.dumb.app.data.Prefs
import com.dumb.app.data.ReactionRow
import com.dumb.app.data.VoiceRecorder
import com.dumb.app.ui.CircleButton
import com.dumb.app.ui.CrossfadeText
import com.dumb.app.ui.EnterAnimation
import com.dumb.app.ui.IconSwap
import com.dumb.app.ui.RotatingIconButton
import com.dumb.app.ui.animatedColor
import com.dumb.app.ui.pressScale
import com.dumb.app.ui.AmbientBackground
import com.dumb.app.ui.GlassSurface
import com.dumb.app.ui.theme.BloomColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

enum class ComposerMode { VOICE, CIRCLE }

private val quickEmojis = listOf("👍", "❤️", "😂", "😮", "😢", "🔥")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(chatId: String, title: String, onBack: () -> Unit, onStartCall: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val myId = AuthRepository.userId()

    var messages by remember { mutableStateOf<List<MessageRow>>(emptyList()) }
    var reactions by remember { mutableStateOf<List<ReactionRow>>(emptyList()) }
    var input by remember { mutableStateOf(ChatPrefs.draft(chatId)) }
    var replyTo by remember { mutableStateOf<MessageRow?>(null) }
    var editing by remember { mutableStateOf<MessageRow?>(null) }
    var menuFor by remember { mutableStateOf<MessageRow?>(null) }
    var showAttach by remember { mutableStateOf(false) }
    var pendingMedia by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    var sendingMedia by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf(ComposerMode.VOICE) }
    var receipts by remember { mutableStateOf<List<ReceiptRow>>(emptyList()) }
    var typingUser by remember { mutableStateOf<String?>(null) }
    var searchOn by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var searchHit by remember { mutableStateOf(0) }
    var forwardFor by remember { mutableStateOf<MessageRow?>(null) }
    var deleteFor by remember { mutableStateOf<MessageRow?>(null) }
    deleteFor?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteFor = null },
            title = { Text("Удалить сообщение?") },
            text = { Text("Удалить только у себя или у всех в чате?") },
            confirmButton = {
                Column {
                    if (target.sender_id == myId) {
                        TextButton(onClick = {
                            val id = target.id
                            if (id != null) scope.launch {
                                runCatching { MessageActions.delete(id) }
                                    .onSuccess { messages = messages.map { if (it.id == id) it.copy(deleted = true) else it } }
                                    .onFailure { error = it.message ?: "Не удалось удалить" }
                            }
                            deleteFor = null
                        }) { Text("Удалить у всех", color = Color(0xFFCFCFCF)) }
                    }
                    TextButton(onClick = {
                        val id = target.id
                        if (id != null) scope.launch {
                            runCatching { MessageActions.hideForMe(id) }
                                .onSuccess { messages = messages.filter { it.id != id } }
                                .onFailure { error = it.message ?: "Не удалось удалить" }
                        }
                        deleteFor = null
                    }) { Text("Удалить у себя") }
                }
            },
            dismissButton = { TextButton(onClick = { deleteFor = null }) { Text("Отмена") } }
        )
    }
    var forwardTargets by remember { mutableStateOf<List<ChatItem>>(emptyList()) }
    val typing = remember(chatId) { TypingChannel(chatId) }
    LaunchedEffect(typingUser) {
        if (typingUser != null) { delay(3000); typingUser = null }
    }
    LaunchedEffect(forwardFor?.id) {
        if (forwardFor != null) forwardTargets = runCatching { ChatRepository.chatItems() }
            .getOrDefault(emptyList()).filter { it.id != chatId }
    }
    var holding by remember { mutableStateOf(false) }
    var holdMs by remember { mutableStateOf(0L) }
    // Запись закреплена свайпом вверх: отпускать палец уже не нужно
    var locked by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var recStartedAt by remember { mutableStateOf(0L) }
    // Кружок отправляем только если запись не отменили
    var keepCircle by remember { mutableStateOf(false) }
    var chatMenu by remember { mutableStateOf(false) }
    var showPeer by remember { mutableStateOf(false) }
    // Точка касания: меню сообщения открывается рядом с ней
    var menuTouch by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    var emojiMenu by remember { mutableStateOf(false) }
    val recorder = remember { VoiceRecorder(context) }
    val accent = Color(Prefs.accent)
    val background = Prefs.background

    val currentMode by rememberUpdatedState(mode)
    val currentInput by rememberUpdatedState(input)
    val holdScale by animateFloatAsState(if (holding) 1.25f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "hold")
    val morphRadius by animateDpAsState(if (holding) 16.dp else 24.dp, tween(260), label = "morph")

    val permissions = arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    fun hasPermissions(): Boolean =
        permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    // Черновик сохраняется при выходе из чата
    DisposableEffect(chatId) { onDispose { ChatPrefs.setDraft(chatId, input) } }

    // Перечитывает сообщения: сразу после отправки и периодически как страховка на случай, если realtime не доставил
    suspend fun reloadMessages() {
        runCatching { MessageRepository.fetch(chatId) }.onSuccess { list ->
            val hidden = runCatching { MessageActions.hiddenIds() }.getOrDefault(emptySet())
            val fresh = list.filter { it.id !in hidden }
            if (fresh != messages) messages = fresh
        }
    }

    suspend fun reloadReactions() {
        runCatching { MessageActions.reactions(messages.mapNotNull { it.id }) }.onSuccess { reactions = it }
    }

    suspend fun reloadReceipts() {
        runCatching { Receipts.forMessages(messages.mapNotNull { it.id }) }.onSuccess { receipts = it }
    }

    // Входящие сообщения считаются прочитанными, пока чат открыт
    suspend fun markIncomingRead() {
        val ids = messages
            .filter { it.sender_id != myId && !it.deleted }
            .mapNotNull { it.id }
            .filter { id -> receipts.none { r -> r.message_id == id && r.user_id == myId && r.read_at != null } }
        if (ids.isNotEmpty()) {
            runCatching { Receipts.markRead(ids) }
            reloadReceipts()
        }
    }

    // Запоминаем, с какого момента считать «непрочитанные», до сброса
    val unreadSince = remember(chatId) { ChatPrefs.lastOpened(chatId) }

    LaunchedEffect(chatId) {
        ChatPrefs.markOpened(chatId) // сбрасываем локальные непрочитанные
        runCatching { MessageRepository.fetch(chatId) }
            .onSuccess {
                val hidden = runCatching { MessageActions.hiddenIds() }.getOrDefault(emptySet())
                messages = it.filter { m -> m.id !in hidden }
            }
            .onFailure { error = it.message }
        reloadReactions()
        reloadReceipts()
        markIncomingRead()
        launch { runCatching { MessageExtras.listenReactions { scope.launch { reloadReactions() } } } }
        launch { runCatching { MessageExtras.listenReceipts { scope.launch { reloadReceipts() } } } }
        launch { runCatching { typing.listen { typingUser = it } } }
        launch {
            while (true) {
                delay(2500)
                reloadMessages()
            }
        }
        launch {
            runCatching {
                MessageRepository.listen(chatId) { row ->
                    if (messages.none { it.id == row.id }) messages = messages + row
                    val rid = row.id
                    if (row.sender_id != myId && rid != null) {
                        scope.launch {
                            runCatching { Receipts.markDelivered(listOf(rid)) }
                            runCatching { Receipts.markRead(listOf(rid)) }
                            reloadReceipts()
                        }
                    }
                }
            }
        }
        launch {
            runCatching {
                MessageActions.listenUpdates(chatId) { row ->
                    messages = messages.map { if (it.id == row.id) row else it }
                }
            }
        }
    }

    // Любое действие с сообщениями сразу обновляет список, поэтому новое сообщение видно без перезахода
    fun send(block: suspend () -> Unit) {
        scope.launch {
            runCatching { block() }.onFailure { error = it.message ?: "Не отправлено" }
            reloadMessages()
        }
    }

    // Несколько фото/видео — сначала в превью, отправка по кнопке
    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 100)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        pendingMedia = pendingMedia + uris
    }

    fun sendPendingMedia() {
        if (pendingMedia.isEmpty() || sendingMedia) return
        val batch = pendingMedia
        val caption = input.trim()
        pendingMedia = emptyList()
        if (caption.isNotEmpty()) input = ""
        sendingMedia = true
        send {
            try {
                batch.forEachIndexed { index, uri ->
                    val mime = MediaTools.mimeOf(context, uri)
                    val body = if (index == 0 && caption.isNotEmpty()) caption else MediaTools.nameOf(context, uri)
                    MessageRepository.sendMedia(
                        chatId,
                        MediaTools.kindOf(mime),
                        MediaTools.bytesOf(context, uri),
                        MediaTools.extOf(mime),
                        body
                    )
                }
            } finally {
                sendingMedia = false
            }
        }
    }
    // Несколько любых файлов
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        send {
            uris.forEach { uri ->
                val mime = MediaTools.mimeOf(context, uri)
                MessageRepository.sendMedia(
                    chatId,
                    MediaTools.kindOf(mime),
                    MediaTools.bytesOf(context, uri),
                    MediaTools.extOf(mime),
                    MediaTools.nameOf(context, uri)
                )
            }
        }
    }

    val onCircleFinished: (File?) -> Unit = { file ->
        if (file != null && keepCircle) {
            send {
                MessageRepository.sendMedia(chatId, "video_circle", file.readBytes(), "mp4")
                file.delete()
            }
        } else {
            file?.delete()
        }
    }

    // Заканчивает запись: keep = true — отправить (если она длиннее полсекунды), false — отменить
    fun finishRecording(keep: Boolean) {
        val elapsed = System.currentTimeMillis() - recStartedAt
        val sendIt = keep && elapsed >= 500
        if (mode == ComposerMode.VOICE) {
            val file = recorder.stop()
            if (sendIt && file != null) {
                send {
                    MessageRepository.sendMedia(chatId, "voice", file.readBytes(), "m4a")
                    file.delete()
                }
            } else {
                file?.delete()
            }
        } else {
            // Кружок отдаёт файл в onCircleFinished, когда CircleCapture закроется
            keepCircle = sendIt
        }
        holdMs = elapsed
        holding = false
        locked = false
        paused = false
    }

    fun togglePause() {
        paused = !paused
        if (mode == ComposerMode.VOICE) {
            if (paused) recorder.pause() else recorder.resume()
        }
    }

    fun submitText() {
        val text = input.trim()
        if (text.isEmpty()) return
        if (text.length > 4000) {
            error = "Слишком длинное сообщение (макс. 4000)"
            return
        }
        val edit = editing
        if (edit != null) {
            send { MessageActions.edit(edit.id ?: return@send, text) }
            editing = null
        } else {
            send { MessageActions.sendText(chatId, text, replyTo?.id) }
            replyTo = null
        }
        input = ""
        ChatPrefs.setDraft(chatId, "")
        scope.launch {
            delay(120)
            if (messages.isNotEmpty()) {
                // listState может быть ещё не в scope — скролл через reloadMessages + LaunchedEffect
            }
        }
    }

    EnterAnimation {
        Box(Modifier.fillMaxSize()) {
            if (background != null) {
                AsyncImage(model = background, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                // Паттерн-обои как в Telegram (лёгкий, серый фон)
                AmbientBackground(Modifier.fillMaxSize())
            }
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    // Плавающая шапка: стекло + отступы, как floating island
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Назад", onBack)
                        Spacer(Modifier.width(8.dp))
                        if (searchOn) {
                            GlassSurface(Modifier.weight(1f), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                    BasicTextField(
                                        value = query,
                                        onValueChange = { query = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                                        modifier = Modifier.fillMaxWidth(),
                                        decorationBox = { inner ->
                                            if (query.isEmpty()) Text("Поиск в чате", color = BloomColors.TextDim)
                                            inner()
                                        }
                                    )
                                    if (query.isNotBlank()) {
                                        val hits = messages.count { previewOf(it).contains(query, ignoreCase = true) }
                                        Text("$hits совпад.", style = MaterialTheme.typography.labelSmall, color = BloomColors.TextDim)
                                    }
                                }
                            }
                        } else {
                            GlassSurface(
                                Modifier
                                    .weight(1f)
                                    .pressScale { showPeer = true },
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    CrossfadeText(
                                        title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    if (typingUser != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("печатает", style = MaterialTheme.typography.labelSmall, color = BloomColors.TextDim)
                                            Spacer(Modifier.width(4.dp))
                                            TypingDots()
                                        }
                                    } else {
                                        Text("был(а) недавно", style = MaterialTheme.typography.labelSmall, color = BloomColors.TextDim)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        CircleButton(
                            if (ChatPrefs.isMuted(chatId)) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                            "Звук"
                        ) {
                            ChatPrefs.setMuted(chatId, !ChatPrefs.isMuted(chatId))
                        }
                        Spacer(Modifier.width(4.dp))
                        CircleButton(Icons.Rounded.Search, "Поиск") {
                            searchOn = !searchOn
                            if (!searchOn) query = ""
                        }
                        Spacer(Modifier.width(4.dp))
                        Box {
                            CircleButton(Icons.Rounded.MoreVert, "Меню чата") { chatMenu = true }
                            DropdownMenu(
                                expanded = chatMenu,
                                onDismissRequest = { chatMenu = false },
                                modifier = Modifier.background(BloomColors.Surface)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Уведомления") },
                                    leadingIcon = { Icon(Icons.Rounded.Notifications, null) },
                                    onClick = {
                                        chatMenu = false
                                        val muted = ChatPrefs.isMuted(chatId)
                                        ChatPrefs.setMuted(chatId, !muted)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Прочитать всё") },
                                    leadingIcon = { Icon(Icons.Rounded.DoneAll, null) },
                                    onClick = {
                                        chatMenu = false
                                        ChatPrefs.markOpened(chatId)
                                        scope.launch { markIncomingRead() }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (ChatPrefs.isPinned(chatId)) "Открепить чат" else "Закрепить чат") },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                                    onClick = {
                                        chatMenu = false
                                        ChatPrefs.setPinned(chatId, !ChatPrefs.isPinned(chatId))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("В архив") },
                                    leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                                    onClick = {
                                        chatMenu = false
                                        ChatPrefs.setArchived(chatId, true)
                                        onBack()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Позвонить") },
                                    leadingIcon = { Icon(Icons.Rounded.Call, null) },
                                    onClick = {
                                        chatMenu = false
                                        scope.launch {
                                            runCatching { com.dumb.app.data.CallRepository.start(chatId) }
                                                .onSuccess { onStartCall(it) }
                                                .onFailure { error = it.message ?: "Не удалось начать звонок" }
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Видеозвонок") },
                                    leadingIcon = { Icon(Icons.Rounded.Videocam, null) },
                                    onClick = {
                                        chatMenu = false
                                        scope.launch {
                                            runCatching { com.dumb.app.data.CallRepository.start(chatId) }
                                                .onSuccess { onStartCall(it) }
                                                .onFailure { error = it.message ?: "Не удалось начать звонок" }
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (searchOn) "Закрыть поиск" else "Поиск") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                                    onClick = {
                                        chatMenu = false
                                        searchOn = !searchOn
                                        if (!searchOn) query = ""
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("В начало") },
                                    leadingIcon = { Icon(Icons.Rounded.KeyboardArrowUp, null) },
                                    onClick = {
                                        chatMenu = false
                                        scope.launch {
                                            if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Изменить обои") },
                                    leadingIcon = { Icon(Icons.Rounded.Image, null) },
                                    onClick = {
                                        chatMenu = false
                                        showAttach = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Очистить историю") },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null) },
                                    onClick = {
                                        chatMenu = false
                                        error = "Очистка истории: скоро"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Удалить чат") },
                                    leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                    onClick = {
                                        chatMenu = false
                                        error = "Удаление чата: скоро"
                                    }
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    Column {
                        // Панель мультивыбора сообщений
                        if (selectMode) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .background(BloomColors.Surface)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Выбрано: ${selectedIds.size}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    selectedIds = messages.mapNotNull { it.id }.toSet()
                                }) { Text("Все") }
                                TextButton(onClick = {
                                    val texts = messages.filter { it.id in selectedIds }.map { previewOf(it) }
                                    clipboard.setText(AnnotatedString(texts.joinToString("\n")))
                                }) { Text("Копировать") }
                                TextButton(onClick = {
                                    selectedIds.forEach { id ->
                                        send { MessageActions.delete(id) }
                                    }
                                    selectMode = false
                                    selectedIds = emptySet()
                                }) { Text("Удалить", color = Color(0xFFCFCFCF)) }
                                TextButton(onClick = {
                                    selectMode = false
                                    selectedIds = emptySet()
                                }) { Text("Готово") }
                            }
                        }
                        // Превью выбранных фото/видео перед отправкой
                        if (pendingMedia.isNotEmpty()) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xE6111114))
                                    .padding(10.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${pendingMedia.size} медиа",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BloomColors.TextDim,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { pendingMedia = emptyList() }) {
                                        Text("Очистить", color = BloomColors.TextDim)
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(BloomColors.Accent)
                                            .pressScale { sendPendingMedia() }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            if (sendingMedia) "…" else "Отправить",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(pendingMedia.size) { i ->
                                        val uri = pendingMedia[i]
                                        Box(
                                            Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(BloomColors.SurfaceHigh)
                                        ) {
                                            AsyncImage(
                                                model = uri,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.65f))
                                                    .pressScale {
                                                        pendingMedia = pendingMedia.filterIndexed { idx, _ -> idx != i }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Убрать",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    "Подпись можно написать в поле ниже",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BloomColors.TextDim,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                        // Полоска ответа или редактирования
                        val banner = editing ?: replyTo
                        if (banner != null) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(14.dp)).background(BloomColors.Surface).padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(if (editing != null) Icons.Rounded.Edit else Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(if (editing != null) "Изменение" else "Ответ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground)
                                    Text(previewOf(banner), maxLines = 1, color = BloomColors.TextDim, style = MaterialTheme.typography.bodyMedium)
                                }
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Отмена",
                                    tint = BloomColors.TextDim,
                                    modifier = Modifier.pressScale {
                                        replyTo = null
                                        editing = null
                                        if (editing == null && banner == null) input = ""
                                    }
                                )
                            }
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RotatingIconButton(Icons.Rounded.Add, "Вложения", rotated = showAttach) { showAttach = !showAttach }
                            Spacer(Modifier.width(6.dp))
                            Box {
                                CircleButton(Icons.Rounded.EmojiEmotions, "Эмодзи") { emojiMenu = true }
                                DropdownMenu(expanded = emojiMenu, onDismissRequest = { emojiMenu = false }) {
                                    Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                        quickEmojis.forEach { e ->
                                            Box(Modifier.size(44.dp).pressScale {
                                                input += e
                                                emojiMenu = false
                                            }, contentAlignment = Alignment.Center) {
                                                Text(e, style = MaterialTheme.typography.titleLarge)
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            // Плавающее поле ввода — тёмное, скруглённое, без белого засвета
                            Box(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .shadow(8.dp, RoundedCornerShape(26.dp), clip = false)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(Color(0xE6111114))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0x22FFFFFF), Color(0x08FFFFFF), Color(0x00FFFFFF))
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(listOf(Color(0x44FFFFFF), Color(0x14FFFFFF))),
                                        RoundedCornerShape(26.dp)
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                when {
                                    holding -> RecordingPanel(
                                        circle = currentMode == ComposerMode.CIRCLE,
                                        recorder = recorder,
                                        locked = locked,
                                        paused = paused,
                                        onCancel = { finishRecording(keep = false) },
                                        onTogglePause = { togglePause() }
                                    )
                                    else -> {
                                        Column {
                                            if (input.isEmpty()) Text("Сообщение", color = BloomColors.TextDim, style = MaterialTheme.typography.bodyLarge)
                                            BasicTextField(
                                                value = input,
                                                onValueChange = {
                                                    input = it
                                                    scope.launch { runCatching { typing.ping() } }
                                                },
                                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                                                cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            if (input.length > 200) {
                                                Text(
                                                    "${input.length}/4000",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (input.length > 3800) Color(0xFFCFCFCF) else BloomColors.TextDim
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .graphicsLayer { scaleX = holdScale; scaleY = holdScale }
                                    .clip(RoundedCornerShape(morphRadius))
                                    .background(animatedColor(if (holding && !locked) Color(0xFFCFCFCF) else MaterialTheme.colorScheme.primary))
                                    .pointerInput(Unit) {
                                        val lockDistance = 72.dp.toPx()
                                        awaitEachGesture {
                                            val down = awaitFirstDown()
                                            // Запись закреплена: касание отправляет её
                                            if (locked) {
                                                waitForUpOrCancellation()
                                                finishRecording(keep = true)
                                                return@awaitEachGesture
                                            }
                                            // Есть текст: касание отправляет сообщение
                                            if (currentInput.isNotBlank()) {
                                                if (waitForUpOrCancellation() != null) submitText()
                                                return@awaitEachGesture
                                            }
                                            if (!hasPermissions()) {
                                                permLauncher.launch(permissions)
                                                waitForUpOrCancellation()
                                                return@awaitEachGesture
                                            }
                                            val startedAt = System.currentTimeMillis()
                                            if (currentMode == ComposerMode.VOICE && !runCatching { recorder.start() }.isSuccess) {
                                                error = "Не удалось начать запись"
                                                waitForUpOrCancellation()
                                                return@awaitEachGesture
                                            }
                                            recStartedAt = startedAt
                                            paused = false
                                            locked = false
                                            holding = true
                                            // Свайп вверх закрепляет запись: палец можно убрать
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) break
                                                if (change.position.y - down.position.y < -lockDistance) {
                                                    change.consume()
                                                    locked = true
                                                    break
                                                }
                                            }
                                            if (locked) return@awaitEachGesture
                                            // Палец отпущен без закрепления: отправляем, если запись достаточно длинная
                                            val duration = System.currentTimeMillis() - startedAt
                                            finishRecording(keep = true)
                                            // Короткое касание без записи переключает голосовое и кружок
                                            if (duration < 300) {
                                                mode = if (currentMode == ComposerMode.VOICE) ComposerMode.CIRCLE else ComposerMode.VOICE
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                IconSwap(Pair(input.isNotBlank() || locked, mode)) { (hasText, m) ->
                                    when {
                                        hasText -> Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить", tint = Color.Black)
                                        m == ComposerMode.VOICE -> Icon(Icons.Rounded.Mic, contentDescription = "Голосовое", tint = Color.Black)
                                        else -> Icon(Icons.Rounded.Videocam, contentDescription = "Кружок", tint = Color.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            ) { padding ->
                Column(Modifier.padding(padding).fillMaxSize()) {
                    error?.let { Text(it, color = Color(0xFFCFCFCF), modifier = Modifier.padding(horizontal = 16.dp)) }
                    val pinned = messages.filter { it.pinned_at != null && !it.deleted }.maxByOrNull { it.pinned_at ?: "" }
                    val shown = if (query.isBlank()) messages
                        else messages.filter { previewOf(it).contains(query, ignoreCase = true) }
                    pinned?.let { p ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(14.dp)).background(BloomColors.Surface).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = "Закреплено", tint = accent)
                            Spacer(Modifier.width(10.dp))
                            Text(previewOf(p), maxLines = 1, color = BloomColors.TextDim, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    // Меню сообщения: выпадает у самого сообщения
    val messageMenu: @Composable (MessageRow) -> Unit = { msg ->
        Column(Modifier.width(280.dp).padding(vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    quickEmojis.forEach { e ->
                        Box(Modifier.size(44.dp).pressScale {
                            val id = msg.id
                            if (id != null) {
                                val already = reactions.any { it.message_id == id && it.emoji == e && it.user_id == myId }
                                send {
                                    MessageActions.toggleReaction(id, e, already)
                                    reloadReactions()
                                }
                            }
                            menuFor = null
                        }, contentAlignment = Alignment.Center) { Text(e, style = MaterialTheme.typography.titleLarge) }
                    }
                }
                MenuItem(Icons.AutoMirrored.Filled.Reply, "Ответить") { replyTo = msg; menuFor = null }
                MenuItem(Icons.Rounded.Info, "Инфо") {
                    error = "Время: ${msg.created_at ?: "—"}\nТип: ${msg.type}\nID: ${msg.id ?: "—"}"
                    menuFor = null
                }
                MenuItem(Icons.Rounded.CheckCircle, "Выбрать") {
                    selectMode = true
                    msg.id?.let { selectedIds = selectedIds + it }
                    menuFor = null
                }
                if (!msg.deleted) msg.id?.let { id ->
                    MenuItem(Icons.Rounded.Star, if (msg.pinned_at != null) "Открепить" else "Закрепить") {
                        send { MessageExtras.setPinned(id, msg.pinned_at == null) }
                        menuFor = null
                    }
                    MenuItem(
                        Icons.Rounded.Star,
                        if (ChatPrefs.isStarredMsg(id)) "Убрать из избранного" else "В избранное"
                    ) {
                        ChatPrefs.setStarredMsg(id, !ChatPrefs.isStarredMsg(id))
                        menuFor = null
                    }
                    MenuItem(Icons.Rounded.Share, "Переслать") { forwardFor = msg; menuFor = null }
                    MenuItem(Icons.Rounded.Share, "Поделиться текстом") {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, previewOf(msg))
                        }
                        context.startActivity(Intent.createChooser(share, "Поделиться"))
                        menuFor = null
                    }
                }
                if (msg.type == "text" && !msg.deleted) {
                    MenuItem(Icons.Rounded.ContentCopy, "Копировать") {
                        clipboard.setText(AnnotatedString(msg.body.orEmpty()))
                        menuFor = null
                    }
                }
                if (msg.sender_id == myId && msg.type == "text" && !msg.deleted) {
                    MenuItem(Icons.Rounded.Edit, "Изменить") {
                        editing = msg
                        input = msg.body.orEmpty()
                        menuFor = null
                    }
                }
                if (!msg.deleted) {
                    MenuItem(Icons.Rounded.Delete, "Удалить", Color(0xFFCFCFCF)) {
                        deleteFor = msg
                        menuFor = null
                    }
                }
        }
    }

                    val showJumpDown by remember {
                        derivedStateOf {
                            val info = listState.layoutInfo
                            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                            val total = info.totalItemsCount
                            total > 8 && lastVisible < total - 2
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (shown.isEmpty()) {
                            item {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 80.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("👋", style = MaterialTheme.typography.displaySmall)
                                    Spacer(Modifier.height(12.dp))
                                    Text("Напиши первое сообщение", color = BloomColors.TextDim, style = MaterialTheme.typography.bodyLarge)
                                    Spacer(Modifier.height(6.dp))
                                    Text("или отправь фото, кружок, голос", color = BloomColors.TextDim, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        itemsIndexed(shown, key = { _, m -> m.id ?: m.hashCode().toString() }) { index, msg ->
                            val quoted = msg.reply_to?.let { id -> messages.firstOrNull { it.id == id } }
                            val mine = msg.sender_id == myId
                            // Подряд идущие сообщения одного отправителя объединяем: хвостик только у последнего
                            val nextMsg = shown.getOrNull(index + 1)
                            val lastInGroup = nextMsg == null || nextMsg.sender_id != msg.sender_id
                            val menuOpen = menuFor != null && menuFor?.id == msg.id
                            val prevDay = shown.getOrNull(index - 1)?.let { dayKey(it.created_at) }
                            val curDay = dayKey(msg.created_at)
                            if (curDay != null && curDay != prevDay) {
                                DaySeparator(label = dayLabel(msg.created_at))
                            }
                            // Полоска «Непрочитанные»
                            val tMs = msgTimeMs(msg.created_at)
                            val prevMs = shown.getOrNull(index - 1)?.let { msgTimeMs(it.created_at) } ?: 0L
                            if (
                                unreadSince > 0 &&
                                tMs > unreadSince &&
                                prevMs <= unreadSince &&
                                msg.sender_id != myId
                            ) {
                                DaySeparator(label = "Непрочитанные")
                            }
                            Box(Modifier.animateItem().pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                    menuTouch = down.position
                                }
                            }) {
                            MessageBubble(
                                lastInGroup = lastInGroup,
                                message = msg,
                                mine = mine,
                                accent = accent,
                                quoted = quoted,
                                onReply = { replyTo = msg },
                                status = if (mine) statusOf(msg, receipts, myId) else null,
                                reactions = reactions.filter { it.message_id == msg.id },
                                myId = myId,
                                onLong = { menuFor = msg },
                                onReact = { emoji ->
                                    val id = msg.id ?: return@MessageBubble
                                    val already = reactions.any { it.message_id == id && it.emoji == emoji && it.user_id == myId }
                                    send {
                                        MessageActions.toggleReaction(id, emoji, already)
                                        reloadReactions()
                                    }
                                },
                                modifier = Modifier,
                                highlight = if (searchOn) query else "",
                                selected = msg.id != null && msg.id in selectedIds,
                                selectMode = selectMode,
                                onToggleSelect = {
                                    val id = msg.id ?: return@MessageBubble
                                    selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                                }
                            )
                            // Меню у сообщения, а не снизу экрана
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuFor = null },
                                modifier = Modifier.background(Color(0xE6161618)),
                                offset = with(density) { androidx.compose.ui.unit.DpOffset(menuTouch.x.toDp(), menuTouch.y.toDp()) }
                            ) {
                                messageMenu(msg)
                            }
                            }
                        }
                    }
                    // Кнопка «вниз» как в Telegram
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showJumpDown,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 12.dp),
                        enter = fadeIn() + scaleIn(initialScale = 0.8f),
                        exit = fadeOut() + scaleOut(targetScale = 0.8f)
                    ) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .shadow(8.dp, CircleShape)
                                .clip(CircleShape)
                                .background(BloomColors.Surface)
                                .pressScale {
                                    scope.launch {
                                        if (shown.isNotEmpty()) listState.animateScrollToItem(shown.lastIndex)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Вниз", tint = Color.White)
                        }
                    }
                    } // Box list + jump
                }
            }

            // Кружок на время удержания: круглое превью над панелью ввода
            if (holding && mode == ComposerMode.CIRCLE) {
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 100.dp)) {
                    CircleCapture(paused = paused, onFinished = onCircleFinished, onLimit = { finishRecording(keep = true) })
                }
            }
        }
    }

    // Меню сообщения по долгому нажатию
    forwardFor?.let { src ->
        ModalBottomSheet(
            onDismissRequest = { forwardFor = null },
            containerColor = Color(0xE6161618),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(Modifier.padding(bottom = 28.dp)) {
                Text("Переслать в чат", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(20.dp))
                forwardTargets.forEach { t ->
                    MenuItem(Icons.AutoMirrored.Filled.Send, t.title) {
                        send { MessageExtras.forward(src, t.id) }
                        forwardFor = null
                    }
                }
                if (forwardTargets.isEmpty()) {
                    Text("Нет других чатов", color = BloomColors.TextDim, modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }

    if (showAttach) {
        ModalBottomSheet(
            onDismissRequest = { showAttach = false },
            containerColor = BloomColors.Surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
                Text("Вложения", style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SheetAction(Icons.Rounded.Image, "Галерея") {
                        showAttach = false
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    }
                    SheetAction(Icons.Rounded.Image, "Только фото") {
                        showAttach = false
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    SheetAction(Icons.Rounded.Videocam, "Только видео") {
                        showAttach = false
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                    SheetAction(Icons.Rounded.Folder, "Файлы") {
                        showAttach = false
                        filePicker.launch(arrayOf("*/*"))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SheetAction(Icons.Rounded.Mic, "Голос") {
                        showAttach = false
                        mode = ComposerMode.VOICE
                    }
                    SheetAction(Icons.Rounded.FiberManualRecord, "Кружок") {
                        showAttach = false
                        mode = ComposerMode.CIRCLE
                    }
                    SheetAction(Icons.Rounded.Image, "Обои") {
                        showAttach = false
                        // reuse file/media for wallpaper via settings path - open image and set Prefs
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
            }
        }
    }

    // Карточка контакта / профиля чата (как в Telegram)
    if (showPeer) {
        ModalBottomSheet(
            onDismissRequest = { showPeer = false },
            containerColor = BloomColors.Surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(BloomColors.SurfaceHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        title.take(1).uppercase(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("был(а) недавно", style = MaterialTheme.typography.bodyMedium, color = BloomColors.TextDim)
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    PeerAction(Icons.Rounded.Email, "Чат") { showPeer = false }
                    PeerAction(Icons.Rounded.Search, "Поиск") {
                        showPeer = false
                        searchOn = true
                    }
                    PeerAction(Icons.Rounded.Call, "Звонок") {
                        showPeer = false
                        scope.launch {
                            runCatching { com.dumb.app.data.CallRepository.start(chatId) }
                                .onSuccess { onStartCall(it) }
                        }
                    }
                    PeerAction(Icons.Rounded.Videocam, "Видео") {
                        showPeer = false
                        scope.launch {
                            runCatching { com.dumb.app.data.CallRepository.start(chatId) }
                                .onSuccess { onStartCall(it) }
                        }
                    }
                    PeerAction(
                        if (ChatPrefs.isMuted(chatId)) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                        "Звук"
                    ) {
                        ChatPrefs.setMuted(chatId, !ChatPrefs.isMuted(chatId))
                        showPeer = false
                    }
                }
                Spacer(Modifier.height(20.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF050505))
                        .padding(16.dp)
                ) {
                    val uname = "@${title.lowercase().replace(" ", "")}"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(uname, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                            Text("Имя пользователя", color = BloomColors.TextDim, style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(uname))
                        }) { Text("Копировать") }
                    }
                }
                Spacer(Modifier.height(12.dp))
                val mediaCount = messages.count { it.type == "image" || it.type == "video" || it.type == "video_circle" }
                val fileCount = messages.count { it.type == "file" }
                val voiceCount = messages.count { it.type == "voice" }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF050505))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(
                        "Медиа" to mediaCount,
                        "Файлы" to fileCount,
                        "Голос" to voiceCount
                    ).forEachIndexed { i, (label, count) ->
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (i == 0) BloomColors.SurfaceHigh else Color.Transparent)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (count > 0) "$label $count" else label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (i == 0) Color.White else BloomColors.TextDim
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    when {
                        mediaCount + fileCount + voiceCount == 0 -> "Пока пусто — медиа из чата появятся здесь"
                        else -> "В чате: $mediaCount фото/видео, $fileCount файлов, $voiceCount голосовых"
                    },
                    color = BloomColors.TextDim,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                val mediaItems = messages.filter { it.type == "image" && !it.media_path.isNullOrBlank() }
                if (mediaItems.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        gridItems(mediaItems.take(12), key = { it.id ?: it.hashCode() }) { m ->
                            AsyncImage(
                                model = m.media_path,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BloomColors.SurfaceHigh)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PeerAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF050505))
                .pressScale(onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = BloomColors.TextDim)
    }
}

/** Ключ дня для разделителей в ленте */
private fun dayKey(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        java.time.Instant.parse(iso).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
    } catch (_: Exception) {
        iso.take(10)
    }
}

private fun dayLabel(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    return try {
        val z = java.time.Instant.parse(iso).atZone(java.time.ZoneId.systemDefault())
        val d = z.toLocalDate()
        val today = java.time.LocalDate.now()
        when (d) {
            today -> "Сегодня"
            today.minusDays(1) -> "Вчера"
            else -> z.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM", java.util.Locale("ru")))
        }
    } catch (_: Exception) {
        iso.take(10)
    }
}

@Composable
private fun DaySeparator(label: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = BloomColors.TextDim,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0x99000000))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

/** Текст с кликабельными ссылками и подсветкой поиска */
@Composable
private fun LinkAwareText(text: String, color: Color, fontSizeSp: Float, highlight: String = "") {
    val context = LocalContext.current
    val linkColor = Color(0xFFD0D0D0)
    val hiBg = Color(0x44FFFFFF)
    val annotated = remember(text, highlight) {
        buildAnnotatedString {
            // Сначала весь текст, потом стили ссылок и подсветки через проход
            val linkRegex = Regex("""(https?://[^\s<>"']+)""", RegexOption.IGNORE_CASE)
            val spans = mutableListOf<Triple<IntRange, String, String>>() // range, type, value
            linkRegex.findAll(text).forEach { spans += Triple(it.range, "URL", it.value) }
            if (highlight.isNotBlank()) {
                Regex(Regex.escape(highlight), RegexOption.IGNORE_CASE).findAll(text).forEach {
                    spans += Triple(it.range, "HI", it.value)
                }
            }
            spans.sortBy { it.first.first }
            var last = 0
            for ((range, type, value) in spans) {
                if (range.first < last) continue
                if (range.first > last) append(text.substring(last, range.first))
                when (type) {
                    "URL" -> {
                        pushStringAnnotation(tag = "URL", annotation = value)
                        withStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)) { append(value) }
                        pop()
                    }
                    "HI" -> withStyle(SpanStyle(background = hiBg, color = color)) { append(text.substring(range)) }
                }
                last = range.last + 1
            }
            if (last < text.length) append(text.substring(last))
        }
    }
    ClickableText(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge.copy(color = color, fontSize = fontSizeSp.sp),
        onClick = { offset ->
            annotated.getStringAnnotations("URL", offset, offset).firstOrNull()?.let { ann ->
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ann.item)))
                }
            }
        }
    )
}

/** Лёгкий паттерн на сером фоне — ближе к Telegram, не чистый чёрный */
@Composable
private fun ChatPatternBackground(modifier: Modifier = Modifier) {
    Canvas(modifier.background(Color(0xFF050505))) {
        val step = 28.dp.toPx()
        val dot = 1.6.dp.toPx()
        val color = Color.White.copy(alpha = 0.045f)
        var y = 0f
        var row = 0
        while (y < size.height + step) {
            var x = if (row % 2 == 0) 0f else step / 2f
            while (x < size.width + step) {
                drawCircle(color, radius = dot, center = androidx.compose.ui.geometry.Offset(x, y))
                x += step
            }
            y += step
            row++
        }
        // Редкие «звёзды» крупнее
        val star = Color.White.copy(alpha = 0.03f)
        for (i in 0 until 40) {
            val sx = (i * 97f) % size.width
            val sy = (i * 53f) % size.height
            drawCircle(star, radius = 2.2.dp.toPx(), center = androidx.compose.ui.geometry.Offset(sx, sy))
        }
    }
}

private fun previewOf(m: MessageRow): String = when {
    m.deleted -> "Сообщение удалено"
    m.type == "text" -> m.body.orEmpty()
    else -> when (MessageKind.fromDb(m.type)) {
        MessageKind.VOICE -> "Голосовое"
        MessageKind.VIDEO_CIRCLE -> "Кружок"
        MessageKind.IMAGE -> "Фото"
        MessageKind.VIDEO -> "Видео"
        MessageKind.FILE -> m.body ?: "Файл"
        MessageKind.TEXT -> ""
    }
}

@Composable
private fun MenuItem(icon: ImageVector, title: String, color: Color = Color.Unspecified, onClick: () -> Unit) {
    val tint = if (color == Color.Unspecified) MaterialTheme.colorScheme.onBackground else color
    Row(Modifier.fillMaxWidth().pressScale(onClick).padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: MessageRow,
    mine: Boolean,
    accent: Color,
    quoted: MessageRow?,
    reactions: List<ReactionRow>,
    myId: String?,
    onLong: () -> Unit,
    onReact: (String) -> Unit,
    status: MessageStatus?,
    modifier: Modifier,
    lastInGroup: Boolean = true,
    onReply: () -> Unit = {},
    highlight: String = "",
    selected: Boolean = false,
    selectMode: Boolean = false,
    onToggleSelect: () -> Unit = {}
) {
    val kind = MessageKind.fromDb(message.type)
    val tail = if (lastInGroup) 6.dp else 20.dp
    val shape = if (Prefs.sharpBubbles) RoundedCornerShape(6.dp) else if (mine)
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = tail)
    else
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = tail, bottomEnd = 18.dp)
    val textColor = if (mine) Color(0xFF0A0A0A) else Color(0xFFF0F0F0)
    val density = LocalDensity.current
    var swipeX by remember { mutableFloatStateOf(0f) }
    val replyThreshold = with(density) { 72.dp.toPx() }

    Row(
        modifier
            .fillMaxWidth()
            .offset { IntOffset(swipeX.roundToInt(), 0) }
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (swipeX > replyThreshold) onReply()
                        swipeX = 0f
                    },
                    onDragCancel = { swipeX = 0f },
                    onHorizontalDrag = { _, dx ->
                        // Свайп вправо = ответить
                        swipeX = (swipeX + dx).coerceIn(0f, replyThreshold * 1.4f)
                    }
                )
            },
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        if (kind == MessageKind.VIDEO_CIRCLE && !message.deleted) {
            Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                CircleVideo(message.media_path)
                Reactions(reactions, myId, onReact)
            }
        } else {
            Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                Box(
                    Modifier
                        .clip(shape)
                        .background(
                            when {
                                selected -> Color(0xFF2A2A2A)
                                mine -> BloomColors.Mine
                                else -> BloomColors.Bubble
                            }
                        )
                        .border(if (selected) 1.5.dp else 0.dp, Color(0xFFE8E8E8), shape)
                        .combinedClickable(
                            onClick = {
                                if (selectMode) onToggleSelect()
                            },
                            onDoubleClick = { if (!selectMode) onReact("❤️") },
                            onLongClick = {
                                if (selectMode) onToggleSelect() else onLong()
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column {
                        quoted?.let {
                            Row(
                                Modifier
                                    .padding(bottom = 6.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = if (mine) 0.12f else 0.22f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .width(3.dp)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (mine) Color.Black.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.5f))
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    previewOf(it),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = textColor.copy(alpha = 0.85f),
                                    maxLines = 2
                                )
                            }
                        }
                        when {
                            message.deleted -> Text("Сообщение удалено", style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic), color = BloomColors.TextDim)
                            kind == MessageKind.TEXT -> LinkAwareText(
                                text = message.body.orEmpty(),
                                color = textColor,
                                fontSizeSp = 16 * Prefs.textScale,
                                highlight = highlight
                            )
                            kind == MessageKind.IMAGE -> MediaImage(message.media_path)
                            kind == MessageKind.VIDEO -> MediaLink("Видео", message.media_path, textColor)
                            kind == MessageKind.FILE -> MediaLink(message.body?.let { "Файл: $it" } ?: "Файл", message.media_path, textColor)
                            kind == MessageKind.VOICE -> VoiceBubble(message.media_path, textColor)
                            else -> Unit
                        }
                        if (message.forwarded && !message.deleted) {
                            Text("Переслано", style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic), color = textColor.copy(alpha = 0.6f))
                        }
                        if (message.edited_at != null && !message.deleted) {
                            Text("изменено", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.6f))
                        }
                        val t = shortTime(message.created_at)
                        if (t != null) {
                            Text(t, style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.45f))
                        }
                        if (message.id != null && ChatPrefs.isStarredMsg(message.id!!)) {
                            Text("★ в избранном", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE0E0E0))
                        }
                    }
                }
                status?.let { StatusTicks(it, accent) }
                Reactions(reactions, myId, onReact)
            }
        }
    }
}

// Реакции под сообщением: эмодзи и количество, своя реакция подсвечена.
@Composable
private fun Reactions(reactions: List<ReactionRow>, myId: String?, onReact: (String) -> Unit) {
    if (reactions.isEmpty()) return
    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        reactions.groupBy { it.emoji }.forEach { (emoji, list) ->
            val mineHere = list.any { it.user_id == myId }
            val bg = animatedColor(if (mineHere) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else BloomColors.SurfaceHigh)
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).background(bg).pressScale { onReact(emoji) }.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(emoji, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(4.dp))
                Text("${list.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground)
            }
        }
    }
}

// Галочки статуса под своим сообщением: одна — отправлено, две — доставлено, две цветные — прочитано.
@Composable
private fun StatusTicks(status: MessageStatus, accent: Color) {
    val text = if (status == MessageStatus.SENT) "✓" else "✓✓"
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = if (status == MessageStatus.READ) accent else BloomColors.TextDim,
        modifier = Modifier.padding(top = 2.dp)
    )
}

private fun statusOf(message: MessageRow, receipts: List<ReceiptRow>, myId: String?): MessageStatus {
    val others = receipts.filter { it.message_id == message.id && it.user_id != myId }
    return when {
        others.any { it.read_at != null } -> MessageStatus.READ
        others.any { it.delivered_at != null } -> MessageStatus.DELIVERED
        else -> MessageStatus.SENT
    }
}

// Полоса записи голосового: красная точка, таймер и волна, которая реагирует на громкость.
// Полоса записи голосового. На паузе таймер стоит и волна выравнивается.
// Пока запись не закреплена, вместо волны показываем подсказку про свайп вверх.
@Composable
private fun RecordingBar(recorder: VoiceRecorder, paused: Boolean, locked: Boolean) {
    val levels = remember { mutableStateListOf<Float>() }
    var seconds by remember { mutableStateOf(0) }
    val pausedNow by rememberUpdatedState(paused)
    LaunchedEffect(Unit) {
        var active = 0L
        while (true) {
            val level = if (pausedNow) 0.05f else (recorder.amplitude() / 12000f).coerceIn(0.05f, 1f)
            levels.add(level)
            if (levels.size > 30) levels.removeAt(0)
            if (!pausedNow) active += 90
            seconds = (active / 1000).toInt()
            delay(90)
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PulsingDot()
        Spacer(Modifier.width(8.dp))
        Text("%d:%02d".format(seconds / 60, seconds % 60), color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.width(12.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (locked) {
                levels.forEach { WaveBar(it) }
            } else {
                LockHint()
            }
        }
    }
}

// Панель записи в строке ввода: пока палец прижат — только статус.
// После закрепления появляются кнопки отмены и паузы (значками).
@Composable
private fun RecordingPanel(
    circle: Boolean,
    recorder: VoiceRecorder,
    locked: Boolean,
    paused: Boolean,
    onCancel: () -> Unit,
    onTogglePause: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (locked) {
            RoundIcon(Icons.Rounded.Delete, "Отменить запись", onCancel)
            Spacer(Modifier.width(8.dp))
        }
        Box(Modifier.weight(1f)) {
            if (circle) CircleStatus(paused = paused, locked = locked)
            else RecordingBar(recorder, paused, locked)
        }
        if (locked) {
            Spacer(Modifier.width(8.dp))
            RoundIcon(
                if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                if (paused) "Продолжить запись" else "Пауза",
                onTogglePause
            )
        }
    }
}

@Composable
private fun CircleStatus(paused: Boolean, locked: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (paused) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(BloomColors.TextDim))
        } else {
            PulsingDot()
        }
        Spacer(Modifier.width(8.dp))
        Text(if (paused) "Кружок на паузе" else "Запись кружка", color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.weight(1f))
        if (!locked) LockHint()
    }
}

@Composable
private fun LockHint() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = BloomColors.TextDim, modifier = Modifier.size(18.dp))
        Text("закрепить", color = BloomColors.TextDim, style = MaterialTheme.typography.bodySmall)
    }
}

// Круглая кнопка-значок для записи (отмена, пауза)
@Composable
private fun RoundIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(BloomColors.SurfaceHigh).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun WaveBar(level: Float) {
    val height by animateDpAsState(targetValue = (4 + level * 22).dp, animationSpec = tween(90), label = "bar")
    Box(
        Modifier.padding(horizontal = 1.dp).width(3.dp).height(height)
            .clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.onBackground)
    )
}

@Composable
private fun PulsingDot() {
    val transition = rememberInfiniteTransition(label = "dot")
    val alpha by transition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "dotAlpha")
    Box(Modifier.size(10.dp).alpha(alpha).clip(CircleShape).background(Color(0xFFCFCFCF)))
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CircleButton(icon, label, onClick)
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = BloomColors.TextDim)
    }
}

@Composable
private fun MediaImage(path: String?) {
    val url by produceState<String?>(null, path) {
        value = path?.let { runCatching { MessageRepository.signedUrl(it) }.getOrNull() }
    }
    var full by remember { mutableStateOf(false) }
    AsyncImage(
        model = url,
        contentDescription = "Фото",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(220.dp)
            .clip(RoundedCornerShape(14.dp))
            .pressScale { if (url != null) full = true }
    )
    if (full && url != null) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { full = false }) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pressScale { full = false },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun msgTimeMs(iso: String?): Long {
    if (iso.isNullOrBlank()) return 0L
    return try {
        java.time.Instant.parse(iso).toEpochMilli()
    } catch (_: Exception) {
        0L
    }
}

private fun shortTime(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        java.time.Instant.parse(iso)
            .atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun MediaLink(label: String, path: String?, color: Color) {
    val context = LocalContext.current
    val url by produceState<String?>(null, path) {
        value = path?.let { runCatching { MessageRepository.signedUrl(it) }.getOrNull() }
    }
    Text(
        "$label · открыть",
        color = color,
        modifier = Modifier.pressScale {
            if (url != null) context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    )
}

@Composable
private fun VoiceBubble(path: String?, color: Color) {
    val url by produceState<String?>(null, path) {
        value = path?.let { runCatching { MessageRepository.signedUrl(it) }.getOrNull() }
    }
    var playing by remember { mutableStateOf(false) }
    val player = remember { MediaPlayer() }
    DisposableEffect(Unit) { onDispose { runCatching { player.release() } } }
    val wave = rememberInfiniteTransition(label = "voiceWave")
    val levels = List(12) { i ->
        wave.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                tween(350 + i * 40, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "w$i"
        )
    }

    Row(
        Modifier.pressScale {
            if (url == null) return@pressScale
            if (playing) {
                runCatching { player.stop() }
                playing = false
            } else {
                runCatching {
                    player.reset()
                    player.setDataSource(url)
                    player.setOnCompletionListener { playing = false }
                    player.prepare()
                    player.start()
                    playing = true
                }
            }
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconSwap(playing) { p ->
            Icon(if (p) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Воспроизвести", tint = color)
        }
        Spacer(Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(28.dp)) {
            levels.forEachIndexed { i, st ->
                val h = if (playing) st.value else 0.2f + (i % 3) * 0.15f
                Box(
                    Modifier
                        .padding(horizontal = 1.dp)
                        .width(3.dp)
                        .height((6 + h * 18).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(color.copy(alpha = if (playing) 1f else 0.55f))
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(if (playing) "…" else "Голос", color = color, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun TypingDots() {
    val t = rememberInfiniteTransition(label = "typing")
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            val a by t.animateFloat(
                0.25f, 1f,
                infiniteRepeatable(tween(420, delayMillis = i * 120), RepeatMode.Reverse),
                label = "td$i"
            )
            Box(Modifier.size(4.dp).alpha(a).clip(CircleShape).background(BloomColors.TextDim))
        }
    }
}

@Composable
private fun CircleVideo(path: String?) {
    val context = LocalContext.current
    val url by produceState<String?>(null, path) {
        value = path?.let { runCatching { MessageRepository.signedUrl(it) }.getOrNull() }
    }
    val player = remember { androidx.media3.exoplayer.ExoPlayer.Builder(context).build() }
    LaunchedEffect(url) {
        url?.let {
            player.setMediaItem(androidx.media3.common.MediaItem.fromUri(it))
            player.prepare()
        }
    }
    DisposableEffect(Unit) { onDispose { player.release() } }
    AndroidView(
        factory = { ctx ->
            val exo = player
            androidx.media3.ui.PlayerView(ctx).apply {
                useController = true
                this.player = exo
            }
        },
        modifier = Modifier.size(180.dp).clip(CircleShape)
    )
}
