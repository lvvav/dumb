package com.dumb.app.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.Serializable

// Строка таблицы messages. Имена полей совпадают с колонками в базе.
@Serializable
data class MessageRow(
    val id: String? = null,
    val chat_id: String,
    val sender_id: String? = null,
    val type: String = "text",
    val body: String? = null,
    val created_at: String? = null
)

object ChatRepository {
    suspend fun fetchMessages(chatId: String): List<MessageRow> =
        Supa.client.from("messages")
            .select {
                filter { eq("chat_id", chatId) }
                order("created_at", Order.ASCENDING)
            }
            .decodeList<MessageRow>()

    suspend fun sendText(chatId: String, text: String) {
        Supa.client.from("messages").insert(
            MessageRow(chat_id = chatId, sender_id = AuthRepository.userId(), body = text)
        )
    }
}
