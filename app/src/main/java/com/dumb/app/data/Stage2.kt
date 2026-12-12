package com.dumb.app.data

import com.dumb.app.data.AuthRepository
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.result.*
import io.github.jan.supabase.realtime.*
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import java.time.Instant
import java.util.UUID

private fun meId(): String = AuthRepository.userId() ?: error("Нет входа")

@Serializable
data class ReceiptRow(
    val message_id: String,
    val user_id: String,
    val delivered_at: String? = null,
    val read_at: String? = null
)

enum class MessageStatus { SENT, DELIVERED, READ }

// Статусы сообщений: «доставлено» ставит приложение получателя, «прочитано» — открытый чат.
object Receipts {
    private fun now(): String = Instant.now().toString()

    suspend fun forMessages(ids: List<String>): List<ReceiptRow> {
        if (ids.isEmpty()) return emptyList()
        return Supa.client.from("message_receipts").select { filter { isIn("message_id", ids) } }
            .decodeList<ReceiptRow>()
    }

    suspend fun markDelivered(messageIds: List<String>) {
        if (messageIds.isEmpty()) return
        val t = now()
        Supa.client.from("message_receipts").upsert(messageIds.map { ReceiptRow(it, meId(), delivered_at = t) })
    }

    suspend fun markRead(messageIds: List<String>) {
        if (messageIds.isEmpty()) return
        val t = now()
        Supa.client.from("message_receipts").upsert(
            messageIds.map { ReceiptRow(it, meId(), delivered_at = t, read_at = t) }
        )
    }
}

// Закрепление, пересылка и подписки на изменения, которых нет в MessageActions.
object MessageExtras {
    suspend fun setPinned(messageId: String, pinned: Boolean) {
        Supa.client.postgrest.rpc("set_pinned", buildJsonObject {
            put("p_message", messageId)
            put("p_pinned", pinned)
        })
    }

    // Пересылка создаёт копию сообщения в другом чате. Медиа скачивается и загружается заново,
    // потому что доступ к файлу ограничен папкой исходного чата.
    suspend fun forward(source: MessageRow, targetChatId: String) {
        val me = meId()
        val path = source.media_path
        if (path == null) {
            Supa.client.from("messages").insert(
                MessageRow(chat_id = targetChatId, sender_id = me, type = source.type, body = source.body, forwarded = true)
            )
        } else {
            val bytes = Supa.client.storage.from("media").downloadAuthenticated(path)
            val ext = path.substringAfterLast('.', "bin")
            val newPath = "$targetChatId/${UUID.randomUUID()}.$ext"
            Supa.client.storage.from("media").upload(newPath, bytes) { upsert = false }
            Supa.client.from("messages").insert(
                MessageRow(
                    chat_id = targetChatId, sender_id = me, type = source.type, body = source.body,
                    media_path = newPath, forwarded = true
                )
            )
        }
    }

    suspend fun listenReactions(onChange: () -> Unit) = listenTable("reactions-live", "reactions", onChange)
    suspend fun listenReceipts(onChange: () -> Unit) = listenTable("receipts-live", "message_receipts", onChange)

    private suspend fun listenTable(channelName: String, tableName: String, onChange: () -> Unit) {
        val channel = Supa.client.channel(channelName)
        val changes = channel.postgresChangeFlow<PostgresAction>(schema = "public") { this.table = tableName }
        channel.subscribe()
        try {
            changes.collect { onChange() }
        } finally {
            Supa.client.realtime.removeChannel(channel)
        }
    }
}

// Индикатор «печатает…»: короткие broadcast-события в канале чата, без записи в базу.
class TypingChannel(private val chatId: String) {
    private val channel by lazy { Supa.client.channel("typing-$chatId") }
    private var lastPing = 0L

    suspend fun listen(onTyping: (String) -> Unit) {
        val events = channel.broadcastFlow<JsonObject>(event = "typing")
        channel.subscribe()
        events.collect { payload ->
            val who = payload["user"]?.jsonPrimitive?.contentOrNull
            if (who != null && who != meId()) onTyping(who)
        }
    }

    // Не чаще раза в 2 секунды, чтобы не забивать канал.
    suspend fun ping() {
        val now = System.currentTimeMillis()
        if (now - lastPing < 2000) return
        lastPing = now
        channel.broadcast(event = "typing", message = buildJsonObject { put("user", meId()) })
    }

    suspend fun close() {
        Supa.client.realtime.removeChannel(channel)
    }
}
