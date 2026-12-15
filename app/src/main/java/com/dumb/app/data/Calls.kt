package com.dumb.app.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.result.*
import io.github.jan.supabase.realtime.*
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import kotlinx.serialization.Serializable

@Serializable
data class CallRow(
    val id: String? = null,
    val chat_id: String,
    val caller_id: String? = null,
    val status: String = "ringing",
    val created_at: String? = null
)

object CallRepository {
    suspend fun start(chatId: String): String {
        val row = Supa.client.from("calls")
            .insert(CallRow(chat_id = chatId, caller_id = AuthRepository.userId())) { select() }
            .decodeSingle<CallRow>()
        return row.id ?: error("Не удалось начать звонок")
    }

    suspend fun setStatus(callId: String, status: String) {
        Supa.client.from("calls").update({ set("status", status) }) {
            filter { eq("id", callId) }
        }
    }

    suspend fun listen(callId: String, onStatus: (String) -> Unit) {
        val channel = Supa.client.channel("call-$callId")
        val changes = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
            table = "calls"
            filter("id", FilterOperator.EQ, callId)
        }
        channel.subscribe()
        try {
            changes.collect { onStatus(it.decodeRecord<CallRow>().status) }
        } finally {
            Supa.client.realtime.removeChannel(channel)
        }
    }

    // Входящие звонки в реальном времени, пока приложение открыто
    suspend fun listenIncoming(onCall: (CallRow) -> Unit) {
        val me = AuthRepository.userId()
        val channel = Supa.client.channel("incoming-calls-${me ?: "anon"}")
        val inserts = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "calls"
        }
        channel.subscribe()
        try {
            inserts.collect { action ->
                val call = action.decodeRecord<CallRow>()
                if (call.caller_id != me && call.status == "ringing") onCall(call)
            }
        } finally {
            Supa.client.realtime.removeChannel(channel)
        }
    }
}
