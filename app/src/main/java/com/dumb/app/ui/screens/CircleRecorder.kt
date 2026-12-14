package com.dumb.app.ui.screens

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.io.File

private class RecordingHolder {
    var recording: Recording? = null
}

// Кружок пишется, пока палец прижат: показывается круглое превью с фронтальной камеры.
// Запись останавливается сама через 60 секунд (onLimit) или когда компонент убирают (отпустили палец).
@Composable
fun CircleCapture(paused: Boolean, onFinished: (File?) -> Unit, onLimit: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val holder = remember { RecordingHolder() }
    val file = remember { File(context.cacheDir, "circle_${System.currentTimeMillis()}.mp4") }
    val finishedCallback by rememberUpdatedState(onFinished)
    val limitCallback by rememberUpdatedState(onLimit)
    val pausedNow by rememberUpdatedState(paused)
    var seconds by remember { mutableStateOf(0) }

    // Пауза видеозаписи CameraX: на паузе кадры не пишутся, таймер тоже стоит
    LaunchedEffect(paused) {
        runCatching { if (paused) holder.recording?.pause() else holder.recording?.resume() }
    }

    DisposableEffect(Unit) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.SD)).build()
            val capture = VideoCapture.withOutput(recorder)
            provider.unbindAll()
            provider.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, capture)
            holder.recording = capture.output
                .prepareRecording(context, FileOutputOptions.Builder(file).build())
                .withAudioEnabled()
                .start(ContextCompat.getMainExecutor(context)) { event ->
                    if (event is VideoRecordEvent.Finalize) {
                        finishedCallback(if (!event.hasError() && file.length() > 0) file else null)
                    }
                }
            // Если паузу включили раньше, чем запись реально стартовала
            if (pausedNow) runCatching { holder.recording?.pause() }
        }, ContextCompat.getMainExecutor(context))
        onDispose { holder.recording?.stop() }
    }

    LaunchedEffect(Unit) {
        while (seconds < 60) {
            delay(1000)
            if (!pausedNow) seconds++
        }
        limitCallback()
    }

    val transition = rememberInfiniteTransition(label = "ring")
    val pulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(220.dp).clip(CircleShape).background(Color(0xFF1A1A1E))) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.size(10.dp).alpha(pulse).clip(CircleShape).background(Color(0xFFE5484D)))
        Text(
            "%d:%02d".format(seconds / 60, seconds % 60),
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
