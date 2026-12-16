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
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val clipboard = LocalClipboardManager.current
    val myId = AuthRepository.userId()

    var messages by remember { mutableStateOf<List<MessageRow>>(emptyList()) }
    var reactions by remember { mutableStateOf<List<ReactionRow>>(emptyList()) }
    var input by remember { mutableStateOf(ChatPrefs.draft(chatId)) }
    var replyTo by remember { mutableStateOf<MessageRow?>(null) }
    var editing by remember { mutableStateOf<MessageRow?>(null) }
    var menuFor by remember { mutableStateOf<MessageRow?>(null) }
    var showAttach by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf(ComposerMode.VOICE) }
    var receipts by remember { mutableStateOf<List<ReceiptRow>>(emptyList()) }
    var typingUser by remember { mutableStateOf<String?>(null) }
    var searchOn by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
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
                        }) { Text("Удалить у всех", color = Color(0xFFE5484D)) }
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

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) send {
            val mime = MediaTools.mimeOf(context, uri)
            MessageRepository.sendMedia(chatId, MediaTools.kindOf(mime), MediaTools.bytesOf(context, uri), MediaTools.extOf(mime), MediaTools.nameOf(context, uri))
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) send {
            val mime = MediaTools.mimeOf(context, uri)
            MessageRepository.sendMedia(chatId, MediaTools.kindOf(mime), MediaTools.bytesOf(context, uri), MediaTools.extOf(mime), MediaTools.nameOf(context, uri))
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
    }

    EnterAnimation {
        Box(Modifier.fillMaxSize()) {
            if (background != null) {
                AsyncImage(model = background, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Scaffold(
                containerColor = if (background != null) Color.Transparent else BloomColors.Black,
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
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    decorationBox = { inner ->
                                        if (query.isEmpty()) Text("Поиск в чате", color = BloomColors.TextDim)
                                        inner()
                                    }
                                )
                            }
                        } else {
                            GlassSurface(Modifier.weight(1f), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    CrossfadeText(
                                        title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        if (typingUser != null) "печатает…" else "в сети",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BloomColors.TextDim
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Box {
                            CircleButton(Icons.Rounded.MoreVert, "Меню чата") { chatMenu = true }
                            DropdownMenu(expanded = chatMenu, onDismissRequest = { chatMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (searchOn) "Закрыть поиск" else "Поиск в чате") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    onClick = {
                                        chatMenu = false
                                        searchOn = !searchOn
                                        if (!searchOn) query = ""
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        CircleButton(Icons.Rounded.Call, "Звонок") {
                            scope.launch {
                                runCatching { com.dumb.app.data.CallRepository.start(chatId) }
                                    .onSuccess { onStartCall(it) }
                                    .onFailure { error = it.message ?: "Не удалось начать звонок" }
                            }
                        }
                    }
                },
                bottomBar = {
                    Column {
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
                            // Плавающее «жидкое» поле ввода
                            Box(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .shadow(10.dp, RoundedCornerShape(26.dp), clip = false)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(Color(0x66141418))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0x40FFFFFF), Color(0x10FFFFFF), Color(0x08FFFFFF))
                                        )
                                    )
                                    .border(
                                        0.8.dp,
                                        Brush.verticalGradient(listOf(Color(0x80FFFFFF), Color(0x20FFFFFF))),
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
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .graphicsLayer { scaleX = holdScale; scaleY = holdScale }
                                    .clip(RoundedCornerShape(morphRadius))
                                    .background(animatedColor(if (holding && !locked) Color(0xFFE5484D) else MaterialTheme.colorScheme.primary))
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
                    error?.let { Text(it, color = Color(0xFFE5484D), modifier = Modifier.padding(horizontal = 16.dp)) }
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
                if (!msg.deleted) msg.id?.let { id ->
                    MenuItem(Icons.Rounded.Star, if (msg.pinned_at != null) "Открепить" else "Закрепить") {
                        send { MessageExtras.setPinned(id, msg.pinned_at == null) }
                        menuFor = null
                    }
                    MenuItem(Icons.Rounded.Share, "Переслать") { forwardFor = msg; menuFor = null }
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
                    MenuItem(Icons.Rounded.Delete, "Удалить", Color(0xFFE5484D)) {
                        deleteFor = msg
                        menuFor = null
                    }
                }
        }
    }

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(shown, key = { _, m -> m.id ?: m.hashCode().toString() }) { index, msg ->
                            val quoted = msg.reply_to?.let { id -> messages.firstOrNull { it.id == id } }
                            val mine = msg.sender_id == myId
                            // Подряд идущие сообщения одного отправителя объединяем: хвостик только у последнего
                            val nextMsg = shown.getOrNull(index + 1)
                            val lastInGroup = nextMsg == null || nextMsg.sender_id != msg.sender_id
                            val menuOpen = menuFor != null && menuFor?.id == msg.id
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
                                modifier = Modifier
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
            containerColor = Color(0xE6161618),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                SheetAction(Icons.Rounded.Image, "Фото и видео") {
                    showAttach = false
                    mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                }
                SheetAction(Icons.Rounded.Folder, "Любой файл") {
                    showAttach = false
                    filePicker.launch(arrayOf("*/*"))
                }
            }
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
    lastInGroup: Boolean = true
) {
    val kind = MessageKind.fromDb(message.type)
    val tail = if (lastInGroup) 6.dp else 20.dp
    val shape = if (Prefs.sharpBubbles) RoundedCornerShape(6.dp) else if (mine)
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = tail)
    else
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = tail, bottomEnd = 20.dp)
    val textColor = if (mine) Color.Black else MaterialTheme.colorScheme.onSurface

    Row(modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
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
                        .background(if (mine) BloomColors.Mine else BloomColors.Bubble)
                        .combinedClickable(onClick = {}, onLongClick = onLong)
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
                            kind == MessageKind.TEXT -> Text(
                                message.body.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = (16 * Prefs.textScale).sp),
                                color = textColor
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
    Box(Modifier.size(10.dp).alpha(alpha).clip(CircleShape).background(Color(0xFFE5484D)))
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
    AsyncImage(model = url, contentDescription = "Фото", contentScale = ContentScale.Crop, modifier = Modifier.size(220.dp).clip(RoundedCornerShape(14.dp)))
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
        Text("Голосовое", color = color)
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
