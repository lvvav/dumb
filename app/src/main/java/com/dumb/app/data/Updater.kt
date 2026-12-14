package com.dumb.app.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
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

    const val FILE_NAME = "dumb-update.apk"
    private const val WORK_NAME = "bloom-update-download"

    // Ставит загрузку в очередь WorkManager и возвращает её id. Если загрузка уже идёт, новую не запускаем.
    fun enqueueDownload(context: Context, asset: ReleaseAsset): UUID {
        val request = OneTimeWorkRequestBuilder<UpdateWorker>()
            .setInputData(workDataOf(UpdateWorker.KEY_URL to asset.browser_download_url, UpdateWorker.KEY_SIZE to asset.size))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        return request.id
    }

    // Состояние конкретной загрузки по id (так не спутаешь с прошлой, уже скачанной).
    suspend fun workById(context: Context, id: UUID): WorkInfo? = withContext(Dispatchers.IO) {
        runCatching { WorkManager.getInstance(context).getWorkInfoById(id).get() }.getOrNull()
    }

    // Последняя загрузка, если она ещё идёт: нужна, чтобы подхватить прогресс после возврата в настройки.
    suspend fun activeWork(context: Context): WorkInfo? = withContext(Dispatchers.IO) {
        runCatching { WorkManager.getInstance(context).getWorkInfosForUniqueWork(WORK_NAME).get() }
            .getOrNull()?.firstOrNull { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING }
    }

    fun downloadedFile(context: Context): File = File(File(context.cacheDir, "update"), FILE_NAME)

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
