package com.dumb.app.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// Фоновая загрузка APK. Работает через WorkManager, поэтому продолжается,
// даже когда приложение свёрнуто или закрыто. Пишет во временный файл,
// а по окончании переименовывает его, так что недокачанный файл не устанавливается.
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val url = inputData.getString(KEY_URL) ?: return@withContext Result.failure()
        val expected = inputData.getLong(KEY_SIZE, 0L)
        val dir = File(applicationContext.cacheDir, "update").apply { mkdirs() }
        val part = File(dir, "dumb-update.part")
        val target = File(dir, Updater.FILE_NAME)
        try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 30000
            }
            if (conn.responseCode !in 200..299) return@withContext Result.retry()
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: expected
            var done = 0L
            var lastReport = 0L
            setProgress(workDataOf(KEY_DONE to 0L, KEY_TOTAL to total))
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        // Прогресс не чаще раза в 128 КБ
                        if (done - lastReport >= 128 * 1024 || (total > 0 && done >= total)) {
                            lastReport = done
                            setProgress(workDataOf(KEY_DONE to done, KEY_TOTAL to total))
                        }
                    }
                }
            }
            if (total > 0 && done != total) {
                part.delete()
                return@withContext Result.retry()
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.delete()
                return@withContext Result.retry()
            }
            Result.success(workDataOf(KEY_DONE to done, KEY_TOTAL to done))
        } catch (e: Exception) {
            part.delete()
            Result.retry()
        }
    }

    companion object {
        const val KEY_URL = "url"
        const val KEY_SIZE = "size"
        const val KEY_DONE = "done"
        const val KEY_TOTAL = "total"
    }
}
