package com.dumb.app.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.result.*
import io.github.jan.supabase.realtime.*
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import kotlinx.serialization.Serializable

@Serializable
data class HiddenRow(val message_id: String, val user_id: String)

@Serializable
data class ReactionRow(val message_id: String, val user_id: String, val emoji: String)

// Действия над сообщениями: ответ, редактирование, удаление, реакции, изменения в реальном времени.
object MessageActions {
    private fun myId(): String = AuthRepository.userId() ?: error("Нет входа")

    suspend fun sendText(chatId: String, text: String, replyTo: String?) {
        Supa.client.from("messages").insert(
            MessageRow(chat_id = chatId, sender_id = myId(), type = "text", body = text, reply_to = replyTo)
        )
    }

    suspend fun edit(messageId: String, text: String) {
        Supa.client.from("messages").update({
            set("body", text)
            set("edited_at", java.time.Instant.now().toString())
        }) { filter { eq("id", messageId) } }
    }

    // Удалённое сообщение остаётся в истории как «Сообщение удалено», чтобы не ломать ответы.
    suspend fun delete(messageId: String) {
        Supa.client.from("messages").update({ set("deleted", true) }) { filter { eq("id", messageId) } }
    }

    // Удаление только у себя: сообщение скрывается для текущего пользователя.
    suspend fun hideForMe(messageId: String) {
        val me = AuthRepository.userId() ?: return
        Supa.client.from("message_hidden").insert(HiddenRow(messageId, me))
    }

    suspend fun hiddenIds(): Set<String> {
        val me = AuthRepository.userId() ?: return emptySet()
        return Supa.client.from("message_hidden").select { filter { eq("user_id", me) } }
            .decodeList<HiddenRow>().map { it.message_id }.toSet()
    }

    suspend fun reactions(messageIds: List<String>): List<ReactionRow> {
        if (messageIds.isEmpty()) return emptyList()
        return Supa.client.from("reactions").select { filter { isIn("message_id", messageIds) } }
            .decodeList<ReactionRow>()
    }

    suspend fun toggleReaction(messageId: String, emoji: String, alreadyMine: Boolean) {
        if (alreadyMine) {
            Supa.client.from("reactions").delete {
                filter {
                    eq("message_id", messageId)
                    eq("user_id", myId())
                    eq("emoji", emoji)
                }
            }
        } else {
            Supa.client.from("reactions").insert(ReactionRow(messageId, myId(), emoji))
        }
    }

    // Подписка на изменения сообщений (правка и удаление) в реальном времени.
    suspend fun listenUpdates(chatId: String, onUpdate: (MessageRow) -> Unit) {
        val channel = Supa.client.channel("messages-upd-$chatId")
        val changes = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
            table = "messages"
            filter("chat_id", FilterOperator.EQ, chatId)
        }
        channel.subscribe()
        try {
            changes.collect { onUpdate(it.decodeRecord<MessageRow>()) }
        } finally {
            Supa.client.realtime.removeChannel(channel)
        }
    }
}
