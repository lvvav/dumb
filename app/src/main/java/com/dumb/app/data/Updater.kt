package com.dumb.app.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class ReleaseAsset(val name: String, val browser_download_url: String, val size: Long = 0L)

@Serializable
data class ReleaseInfo(val tag_name: String, val assets: List<ReleaseAsset> = emptyList())

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val version: String) : UpdateState
    data class Available(val version: String, val asset: ReleaseAsset) : UpdateState
    data class Downloading(val done: Long, val total: Long) : UpdateState
    data class Ready(val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

// Автообновление: последний релиз из GitHub, скачивание APK с прогрессом и установка.
object Updater {
    private const val REPO = "lvvav/dumb"
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun check(currentVersion: String): UpdateState = withContext(Dispatchers.IO) {
        try {
            val conn = (URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection).apply {
                setRequestProperty("Accept", "application/vnd.github+json")
                connectTimeout = 15000
                readTimeout = 15000
            }
            when (conn.responseCode) {
                200 -> {
                    val release = json.decodeFromString<ReleaseInfo>(conn.inputStream.bufferedReader().readText())
                    val latest = release.tag_name.removePrefix("v")
                    val asset = release.assets.firstOrNull { it.name.endsWith(".apk") }
                    when {
                        asset == null -> UpdateState.Failed("В релизе нет APK")
                        isNewer(latest, currentVersion) -> UpdateState.Available(latest, asset)
                        else -> UpdateState.UpToDate(currentVersion)
                    }
                }
                404 -> UpdateState.Failed("Релизов нет или репозиторий закрыт")
                else -> UpdateState.Failed("GitHub ответил ${conn.responseCode}")
            }
        } catch (e: Exception) {
            UpdateState.Failed(e.message ?: "Нет связи с GitHub")
        }
    }

    fun download(context: Context, asset: ReleaseAsset): Flow<UpdateState> = flow {
        val dir = File(context.cacheDir, "update").apply { mkdirs() }
        val file = File(dir, "dumb-update.apk")
        val conn = (URL(asset.browser_download_url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 30000
        }
        if (conn.responseCode !in 200..299) error("Сервер ответил ${conn.responseCode}")
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: asset.size
        var done = 0L
        var lastEmit = 0L
        conn.inputStream.use { input ->
            file.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    // Не чаще раза в 128 КБ, чтобы не перерисовывать интерфейс постоянно
                    if (done - lastEmit >= 128 * 1024 || done == total) {
                        lastEmit = done
                        emit(UpdateState.Downloading(done, total))
                    }
                }
            }
        }
        emit(UpdateState.Ready(file))
    }.flowOn(Dispatchers.IO)

    // Установка через системный установщик: нужно разрешение «установка из этого приложения».
    fun install(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun isNewer(a: String, b: String): Boolean {
        val x = a.split('.').map { it.toIntOrNull() ?: 0 }
        val y = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val p = x.getOrElse(i) { 0 }
            val q = y.getOrElse(i) { 0 }
            if (p != q) return p > q
        }
        return false
    }
}
