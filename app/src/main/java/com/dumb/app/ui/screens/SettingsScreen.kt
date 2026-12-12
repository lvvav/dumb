package com.dumb.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dumb.app.data.Prefs
import com.dumb.app.data.ProfileRepository
import com.dumb.app.data.Demo
import com.dumb.app.data.GuestMode
import com.dumb.app.data.ProfileRow
import com.dumb.app.ui.CircleButton
import com.dumb.app.ui.CrossfadeText
import com.dumb.app.ui.EnterAnimation
import com.dumb.app.ui.animatedColor
import com.dumb.app.ui.animatedScale
import com.dumb.app.ui.pressScale
import com.dumb.app.ui.theme.DumbColors
import kotlinx.coroutines.launch
import java.io.File

private val accentChoices = listOf(0xFFFFFFFF, 0xFF7C4DFF, 0xFF00E5FF, 0xFFFF4081, 0xFF69F0AE, 0xFFFFD740)

private fun cacheBytes(context: android.content.Context): Long =
    context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

private fun formatMb(bytes: Long): String = "%.1f МБ".format(bytes / 1024.0 / 1024.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var profile by remember { mutableStateOf<ProfileRow?>(null) }
    var editing by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    // Оформление
    var accent by remember { mutableStateOf(Prefs.accent) }
    var background by remember { mutableStateOf(Prefs.background) }
    var textScale by remember { mutableStateOf(Prefs.textScale) }
    var sharp by remember { mutableStateOf(Prefs.sharpBubbles) }
    var compact by remember { mutableStateOf(Prefs.compactList) }
    var reduceMotion by remember { mutableStateOf(Prefs.reduceMotion) }
    // Уведомления
    var notifications by remember { mutableStateOf(Prefs.notifications) }
    var vibration by remember { mutableStateOf(Prefs.vibration) }
    var notifPreview by remember { mutableStateOf(Prefs.notifPreview) }
    var quietNight by remember { mutableStateOf(Prefs.quietNight) }
    // Приватность
    var findBy by remember { mutableStateOf(Prefs.findBy) }
    var showOnline by remember { mutableStateOf(Prefs.showOnline) }
    var readReceipts by remember { mutableStateOf(Prefs.readReceipts) }
    var showLastSeen by remember { mutableStateOf(Prefs.showLastSeen) }
    // Данные
    var autoPhoto by remember { mutableStateOf(Prefs.autoPhoto) }
    var autoVideo by remember { mutableStateOf(Prefs.autoVideo) }
    var autoVoice by remember { mutableStateOf(Prefs.autoVoice) }
    var dataSaver by remember { mutableStateOf(Prefs.dataSaver) }
    var cache by remember { mutableStateOf(cacheBytes(context)) }
    // Чаты
    var sendByEnter by remember { mutableStateOf(Prefs.sendByEnter) }
    var hdCircles by remember { mutableStateOf(Prefs.hdCircles) }

    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }

    LaunchedEffect(Unit) {
        if (GuestMode.enabled) profile = Demo.profile
        else runCatching { ProfileRepository.me() }.onSuccess { profile = it }
    }

    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Prefs.background = uri.toString()
            background = uri.toString()
        }
    }

    EnterAnimation {
        Scaffold(
            containerColor = DumbColors.Black,
            topBar = {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Назад", onBack)
                }
            }
        ) { padding ->
            LazyColumn(
                Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                item {
                    Text("Настройки", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(horizontal = 4.dp))
                }

                // ---------- Профиль ----------
                item {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(DumbColors.Surface)
                            .pressScale { editing = true }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(64.dp).clip(CircleShape).background(DumbColors.SurfaceHigh), contentAlignment = Alignment.Center) {
                            Text((profile?.display_name ?: "?").take(1), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            CrossfadeText(profile?.display_name ?: "Загрузка…", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text("@${profile?.username ?: "без никнейма"}", style = MaterialTheme.typography.bodyMedium, color = DumbColors.TextDim)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = DumbColors.TextDim)
                    }
                }

                // ---------- Статистика (гостевой демо-профиль) ----------
                if (GuestMode.enabled) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("5" to "чатов", "128" to "сообщений", "12" to "звонков").forEach { (n, label) ->
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(DumbColors.Surface).padding(vertical = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(n, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = DumbColors.TextDim)
                                }
                            }
                        }
                    }
                }

                // ---------- Оформление ----------
                item {
                    SettingsGroup("Оформление") {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text("Цвет своих сообщений", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                accentChoices.forEach { c ->
                                    val s = animatedScale(accent == c)
                                    Box(
                                        Modifier
                                            .size(36.dp)
                                            .graphicsLayer { scaleX = s; scaleY = s }
                                            .pressScale {
                                                Prefs.accent = c
                                                accent = c
                                            }
                                            .clip(CircleShape)
                                            .background(Color(c))
                                            .border(if (accent == c) 2.dp else 0.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                    )
                                }
                            }
                        }
                        Divider()
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row {
                                Text("Размер текста", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                                Text("${(textScale * 100).toInt()}%", color = DumbColors.TextDim)
                            }
                            Slider(
                                value = textScale,
                                onValueChange = { textScale = it },
                                onValueChangeFinished = { Prefs.textScale = textScale },
                                valueRange = 0.8f..1.4f
                            )
                        }
                        Divider()
                        ArrowRow(Icons.Filled.Image, if (background == null) "Фон чата" else "Фон чата выбран") {
                            bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        if (background != null) {
                            Divider()
                            ArrowRow(Icons.Filled.Close, "Убрать фон") {
                                Prefs.background = null
                                background = null
                            }
                        }
                        Divider()
                        SwitchRow(Icons.Filled.Palette, "Острые углы пузырей", sharp) { sharp = it; Prefs.sharpBubbles = it }
                        Divider()
                        SwitchRow(Icons.Filled.Storage, "Компактный список чатов", compact) { compact = it; Prefs.compactList = it }
                        Divider()
                        SwitchRow(Icons.Filled.Settings, "Меньше анимаций", reduceMotion) { reduceMotion = it; Prefs.reduceMotion = it }
                    }
                }

                // ---------- Уведомления ----------
                item {
                    SettingsGroup("Уведомления") {
                        SwitchRow(Icons.Filled.Notifications, "Уведомления", notifications) { notifications = it; Prefs.notifications = it }
                        Divider()
                        SwitchRow(Icons.Filled.Settings, "Вибрация", vibration) { vibration = it; Prefs.vibration = it }
                        Divider()
                        SwitchRow(Icons.Filled.Chat, "Текст сообщения в уведомлении", notifPreview) { notifPreview = it; Prefs.notifPreview = it }
                        Divider()
                        SwitchRow(Icons.Filled.Notifications, "Тихо ночью (23:00–8:00)", quietNight) { quietNight = it; Prefs.quietNight = it }
                        Divider()
                        ValueRow(Icons.Filled.Notifications, "Мелодия звонка", "Системная") { /* выбор мелодии позже */ }
                    }
                }

                // ---------- Приватность ----------
                item {
                    SettingsGroup("Приватность") {
                        Text(
                            "Кто может найти меня по никнейму",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp)
                        )
                        val options = listOf("Все", "Никто")
                        val keys = listOf("all", "none")
                        SegmentRow(options, keys.indexOf(findBy).coerceAtLeast(0)) { i ->
                            findBy = keys[i]
                            Prefs.findBy = keys[i]
                        }
                        Divider()
                        SwitchRow(Icons.Filled.Visibility, "Показывать «в сети»", showOnline) { showOnline = it; Prefs.showOnline = it }
                        Divider()
                        SwitchRow(Icons.Filled.Check, "Отметки о прочтении", readReceipts) { readReceipts = it; Prefs.readReceipts = it }
                        Divider()
                        SwitchRow(Icons.Filled.Lock, "Время последнего входа", showLastSeen) { showLastSeen = it; Prefs.showLastSeen = it }
                        Divider()
                        ArrowRow(Icons.Filled.Block, "Заблокированные") { dialog = "blocked" }
                    }
                }

                // ---------- Данные и память ----------
                item {
                    SettingsGroup("Данные и память") {
                        SwitchRow(Icons.Filled.Image, "Автозагрузка фото", autoPhoto) { autoPhoto = it; Prefs.autoPhoto = it }
                        Divider()
                        SwitchRow(Icons.Filled.Image, "Автозагрузка видео", autoVideo) { autoVideo = it; Prefs.autoVideo = it }
                        Divider()
                        SwitchRow(Icons.Filled.Mic, "Автозагрузка голосовых", autoVoice) { autoVoice = it; Prefs.autoVoice = it }
                        Divider()
                        SwitchRow(Icons.Filled.Storage, "Экономия трафика", dataSaver) { dataSaver = it; Prefs.dataSaver = it }
                        Divider()
                        ValueRow(Icons.Filled.Storage, "Занято в кэше", formatMb(cache)) { }
                        Divider()
                        ActionRow(Icons.Filled.Delete, "Очистить кэш") {
                            runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
                            cache = cacheBytes(context)
                        }
                    }
                }

                // ---------- Чаты ----------
                item {
                    SettingsGroup("Чаты") {
                        SwitchRow(Icons.Filled.Send, "Отправка по Enter", sendByEnter) { sendByEnter = it; Prefs.sendByEnter = it }
                        Divider()
                        SwitchRow(Icons.Filled.Videocam, "Высокое качество кружков", hdCircles) { hdCircles = it; Prefs.hdCircles = it }
                    }
                }

                // ---------- Аккаунт ----------
                item {
                    SettingsGroup("Аккаунт") {
                        ArrowRow(Icons.AutoMirrored.Filled.ExitToApp, "Выйти из аккаунта") {
                            scope.launch { runCatching { onLogout() } }
                        }
                        Divider()
                        ActionRow(Icons.Filled.Delete, "Удалить аккаунт", Color(0xFFE5484D)) { dialog = "delete" }
                    }
                }

                item { UpdateSection(version) }

                // ---------- О приложении ----------
                item {
                    SettingsGroup("О приложении") {
                        ValueRow(Icons.Filled.Info, "Версия", version) { }
                        Divider()
                        ArrowRow(Icons.Filled.BugReport, "Сообщить об ошибке") {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).putExtra(Intent.EXTRA_SUBJECT, "Ошибка в Dumb")
                                )
                            }.onFailure { error = "Нет почтового приложения" }
                        }
                    }
                }

                item { error?.let { Text(it, color = Color(0xFFE5484D)) } }
            }
        }
    }

    // ---------- Диалоги ----------
    if (dialog == "blocked") {
        AlertDialog(
            onDismissRequest = { dialog = null },
            containerColor = DumbColors.Surface,
            title = { Text("Заблокированные") },
            text = { Text("Пока никого не заблокировал.") },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("Закрыть") } }
        )
    }
    if (dialog == "delete") {
        AlertDialog(
            onDismissRequest = { dialog = null },
            containerColor = DumbColors.Surface,
            title = { Text("Удалить аккаунт?") },
            text = { Text("Удаление из приложения пока недоступно. Напиши в поддержку, и мы удалим аккаунт вручную.") },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("Понятно") } }
        )
    }

    if (editing) {
        var name by remember { mutableStateOf(profile?.display_name.orEmpty()) }
        var username by remember { mutableStateOf(profile?.username.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editing = false },
            containerColor = DumbColors.Surface,
            title = { Text("Профиль") },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Имя") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.lowercase().filter { c -> c.isLetterOrDigit() && c.code < 128 || c == '_' }.take(24) },
                        singleLine = true,
                        label = { Text("Никнейм") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { ProfileRepository.update(name.trim(), username.ifBlank { null }) }
                            .onSuccess {
                                profile = ProfileRow(profile?.id ?: "", username.ifBlank { null }, name.trim())
                                editing = false
                            }
                            .onFailure { error = it.message ?: "Не сохранилось (возможно, ник занят)" }
                    }
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Отмена") } }
        )
    }
}

@Composable
internal fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = DumbColors.TextDim, modifier = Modifier.padding(start = 16.dp, bottom = 6.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(DumbColors.Surface), content = content)
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(color = DumbColors.Outline, modifier = Modifier.padding(start = 56.dp))
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = Color.Black,
                uncheckedTrackColor = DumbColors.SurfaceHigh,
                uncheckedBorderColor = DumbColors.Outline
            )
        )
    }
}

@Composable
private fun ArrowRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().pressScale(onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.width(16.dp))
        CrossfadeText(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = DumbColors.TextDim)
    }
}

@Composable
private fun ValueRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().pressScale(onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = DumbColors.TextDim)
    }
}

@Composable
internal fun ActionRow(icon: ImageVector, title: String, color: Color = Color.Unspecified, onClick: () -> Unit) {
    val tint = if (color == Color.Unspecified) MaterialTheme.colorScheme.onBackground else color
    Row(
        Modifier.fillMaxWidth().pressScale(onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
private fun SegmentRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(DumbColors.SurfaceHigh)
            .padding(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val bg = animatedColor(if (i == selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            Box(
                Modifier
                    .weight(1f)
                    .pressScale { onSelect(i) }
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (i == selected) Color.Black else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
