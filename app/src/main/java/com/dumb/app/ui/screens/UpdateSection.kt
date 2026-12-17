package com.dumb.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dumb.app.data.UpdateState
import com.dumb.app.data.UpdateWorker
import com.dumb.app.data.Updater
import com.dumb.app.ui.theme.BloomColors
import androidx.work.WorkInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun UpdateSection(currentVersion: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    // id фоновой загрузки: по нему опрашиваем именно эту задачу, а не старую
    var workId by remember { mutableStateOf<UUID?>(null) }

    // Открыли настройки, пока файл качается в фоне: показываем текущий прогресс
    LaunchedEffect(Unit) {
        Updater.activeWork(context)?.let { info ->
            workId = info.id
            state = UpdateState.Downloading(
                info.progress.getLong(UpdateWorker.KEY_DONE, 0L),
                info.progress.getLong(UpdateWorker.KEY_TOTAL, 0L)
            )
        }
    }

    // Опрос одной загрузки: прогресс берём из WorkManager, поэтому он не зависит от экрана
    LaunchedEffect(workId) {
        val id = workId ?: return@LaunchedEffect
        while (true) {
            val info = Updater.workById(context, id)
            if (info != null) {
                when (info.state) {
                    WorkInfo.State.SUCCEEDED -> {
                        state = UpdateState.Ready(Updater.downloadedFile(context))
                        return@LaunchedEffect
                    }
                    WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                        state = UpdateState.Failed("Загрузка прервалась. Попробуйте снова")
                        return@LaunchedEffect
                    }
                    else -> state = UpdateState.Downloading(
                        info.progress.getLong(UpdateWorker.KEY_DONE, 0L),
                        info.progress.getLong(UpdateWorker.KEY_TOTAL, 0L)
                    )
                }
            }
            delay(400)
        }
    }

    SettingsGroup("Обновление") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (val s = state) {
                UpdateState.Idle -> ActionRow(Icons.Rounded.Refresh, "Проверить обновления") {
                    state = UpdateState.Checking
                    scope.launch { state = Updater.check(currentVersion) }
                }

                UpdateState.Checking -> {
                    WaveProgress(0.5f, null)
                    Text("Проверяем…", style = MaterialTheme.typography.bodyMedium, color = BloomColors.TextDim)
                }

                is UpdateState.UpToDate -> {
                    Text("Установлена последняя версия (${s.version})", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                    ActionRow(Icons.Rounded.Refresh, "Проверить снова") { state = UpdateState.Idle }
                }

                is UpdateState.Available -> {
                    Text("Доступна версия ${s.version}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                    ActionRow(Icons.Rounded.Download, "Скачать · ${mbText(s.asset.size)}") {
                        // Загрузка идёт в WorkManager: продолжится, даже если приложение закрыть
                        workId = Updater.enqueueDownload(context, s.asset)
                        state = UpdateState.Downloading(0L, s.asset.size)
                    }
                }

                is UpdateState.Downloading -> {
                    val fraction = if (s.total > 0) s.done.toFloat() / s.total else 0f
                    WaveProgress(fraction, "${(fraction * 100).toInt()}%")
                    Text(
                        "${mbText(s.done)} из ${mbText(s.total)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BloomColors.TextDim
                    )
                }

                is UpdateState.Ready -> {
                    WaveProgress(1f, "100%")
                    ActionRow(Icons.Rounded.Check, "Установить") {
                        runCatching { Updater.install(context, s.file) }
                            .onFailure { state = UpdateState.Failed(it.message ?: "Не удалось открыть установщик") }
                    }
                }

                is UpdateState.Failed -> {
                    Text(s.message, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCFCFCF))
                    ActionRow(Icons.Rounded.Refresh, "Попробовать снова") { state = UpdateState.Idle }
                }
            }
        }
    }
}

// Волна заполняет прямоугольник снизу вверх по доле прогресса и плавно колышется.
@Composable
private fun WaveProgress(fraction: Float, label: String?) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    val level by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(500), label = "level")
    val waveColor = MaterialTheme.colorScheme.primary

    Box(
        Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(18.dp)).background(BloomColors.SurfaceHigh),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val top = h * (1f - level)
            val amp = h * 0.07f
            val path = Path()
            path.moveTo(0f, h)
            path.lineTo(0f, top)
            var x = 0f
            while (x <= w) {
                path.lineTo(x, top + amp * sin((x / w) * 4f * PI.toFloat() + phase))
                x += 3f
            }
            path.lineTo(w, h)
            path.close()
            drawPath(path, waveColor.copy(alpha = 0.85f))
        }
        if (label != null) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White)
        }
    }
}

private fun mbText(bytes: Long): String = "%.1f МБ".format(bytes / 1024.0 / 1024.0)
