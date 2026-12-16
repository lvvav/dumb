package com.dumb.app.data

import com.dumb.app.BloomApp
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.*
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.result.*
import io.github.jan.supabase.realtime.*
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.storage.storage
import java.util.UUID
import kotlin.time.Duration.Companion.hours
import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.File

private fun myId(): String = AuthRepository.userId() ?: error("Нет входа")

object ProfileRepository {
    suspend fun me(): ProfileRow =
        Supa.client.from("profiles").select { filter { eq("id", myId()) } }.decodeSingle<ProfileRow>()

    suspend fun byIds(ids: List<String>): Map<String, ProfileRow> {
        if (ids.isEmpty()) return emptyMap()
        return Supa.client.from("profiles").select { filter { isIn("id", ids) } }
            .decodeList<ProfileRow>().associateBy { it.id }
    }

    suspend fun findByUsername(name: String): ProfileRow? =
        Supa.client.from("profiles").select { filter { eq("username", name) } }.decodeSingleOrNull<ProfileRow>()

    suspend fun update(displayName: String, username: String?) {
        Supa.client.from("profiles").update({
            set("display_name", displayName)
            set("username", username)
        }) { filter { eq("id", myId()) } }
    }
}

object ChatRepository {
    private suspend fun myChatIds(): List<String> =
        Supa.client.from("chat_members").select { filter { eq("user_id", myId()) } }
            .decodeList<MemberRow>().map { it.chat_id }

    suspend fun chatItems(): List<ChatItem> {
        val ids = myChatIds()
        if (ids.isEmpty()) return emptyList()
        val chats = Supa.client.from("chats").select { filter { isIn("id", ids) } }.decodeList<ChatRow>()
        val members = Supa.client.from("chat_members").select { filter { isIn("chat_id", ids) } }
            .decodeList<MemberRow>()
        val profiles = ProfileRepository.byIds(members.map { it.user_id }.distinct())

        // Недавние сообщения: превью + локальный счётчик непрочитанных
        val recent = runCatching {
            Supa.client.from("messages").select {
                filter { isIn("chat_id", ids) }
                order("created_at", Order.DESCENDING)
                limit(maxOf(ids.size * 8, 40).toLong())
            }.decodeList<MessageRow>()
        }.getOrDefault(emptyList())

        val byChat = recent.filter { !it.deleted }.groupBy { it.chat_id }
        val me = myId()

        return chats.map { chat ->
            val other = members.firstOrNull { it.chat_id == chat.id && it.user_id != me }
            val profile = other?.user_id?.let { profiles[it] }
            val title = if (chat.type == "direct") {
                profile?.display_name ?: "Чат"
            } else {
                chat.title ?: "Группа"
            }
            val list = byChat[chat.id].orEmpty()
            val last = list.firstOrNull()
            val preview = when {
                last == null -> null
                last.type == "voice" -> "Голосовое"
                last.type == "image" -> "Фото"
                last.type == "video" || last.type == "video_circle" -> "Видео"
                last.type == "file" -> "Файл"
                else -> last.body?.take(80)
            }
            val openedAt = ChatPrefs.lastOpened(chat.id)
            val unread = list.count { msg ->
                msg.sender_id != me && messageTimeMs(msg.created_at) > openedAt
            }
            ChatItem(
                id = chat.id,
                type = chat.type,
                title = title,
                lastMessage = preview,
                lastAt = last?.created_at,
                unread = unread,
                avatarUrl = profile?.avatar_url
            )
        }.sortedByDescending { it.lastAt ?: "" }
    }

    private fun messageTimeMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return try {
            java.time.Instant.parse(iso).toEpochMilli()
        } catch (_: Exception) {
            0L
        }
    }

    // Создание чата делает серверная функция create_chat (см. SQL), чтобы обойти ограничения доступа.
    suspend fun createChat(type: String, title: String?, memberIds: List<String>): String =
        Supa.client.postgrest.rpc("create_chat", buildJsonObject {
            put("p_type", type)
            put("p_title", title)
            putJsonArray("p_members") { memberIds.forEach { add(it) } }
        }).decodeAs<String>()
}

object MessageRepository {
    suspend fun fetch(chatId: String): List<MessageRow> =
        Supa.client.from("messages").select {
            filter { eq("chat_id", chatId) }
            order("created_at", Order.ASCENDING)
        }.decodeList<MessageRow>()

    suspend fun sendText(chatId: String, text: String) {
        Supa.client.from("messages").insert(
            MessageRow(chat_id = chatId, sender_id = myId(), type = "text", body = text)
        )
    }

    // Файл загружается в Storage в папку чата, затем создаётся сообщение с путём к файлу.
    suspend fun sendMedia(chatId: String, type: String, bytes: ByteArray, ext: String, body: String? = null) {
        val path = "$chatId/${UUID.randomUUID()}.$ext"
        Supa.client.storage.from("media").upload(path, bytes) { upsert = false }
        Supa.client.from("messages").insert(
            MessageRow(chat_id = chatId, sender_id = myId(), type = type, body = body, media_path = path)
        )
    }

    suspend fun signedUrl(path: String): String =
        Supa.client.storage.from("media").createSignedUrl(path, 1.hours)

    // Подписка на новые сообщения чата в реальном времени.
    suspend fun listen(chatId: String, onNew: (MessageRow) -> Unit) {
        val channel = Supa.client.channel("messages-$chatId")
        val changes = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "messages"
            filter("chat_id", FilterOperator.EQ, chatId)
        }
        channel.subscribe()
        try {
            changes.collect { onNew(it.decodeRecord<MessageRow>()) }
        } finally {
            Supa.client.realtime.removeChannel(channel)
        }
    }
}

// Работа с файлами из галереи и голосовыми.
object MediaTools {
    fun mimeOf(context: Context, uri: Uri): String =
        context.contentResolver.getType(uri) ?: "application/octet-stream"

    private const val MAX_BYTES = 50 * 1024 * 1024

    fun nameOf(context: Context, uri: Uri): String? =
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && i >= 0) c.getString(i) else null
        }

    fun bytesOf(context: Context, uri: Uri): ByteArray {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Не удалось прочитать файл")
        if (bytes.size > MAX_BYTES) error("Файл больше 50 МБ")
        return bytes
    }

    fun extOf(mime: String): String =
        MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"

    fun kindOf(mime: String): String = when {
        mime.startsWith("image") -> "image"
        mime.startsWith("video") -> "video"
        else -> "file"
    }
}

class VoiceRecorder(private val context: Context) {
    private var recorder: android.media.MediaRecorder? = null
    private var file: File? = null

    fun start() {
        val f = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
        file = f
        @Suppress("DEPRECATION")
        val r = android.media.MediaRecorder()
        r.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
        r.setOutputFile(f.absolutePath)
        r.prepare()
        r.start()
        recorder = r
    }

    fun amplitude(): Int = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)

    // Пауза и возобновление записи (Android 7+, у нас minSdk 26 — поддерживается)
    fun pause() { runCatching { recorder?.pause() } }
    fun resume() { runCatching { recorder?.resume() } }

    fun stop(): File? {
        recorder?.apply {
            runCatching { stop() }
            release()
        }
        recorder = null
        return file
    }
}
