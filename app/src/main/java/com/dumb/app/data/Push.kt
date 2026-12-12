package com.dumb.app.data

import com.google.firebase.messaging.FirebaseMessaging
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.Serializable
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

@Serializable
data class DeviceToken(val user_id: String, val token: String)

// Сохраняем токен устройства в базе, чтобы сервер мог отправить пуш.
object PushRegistrar {
    suspend fun save(token: String) {
        val userId = AuthRepository.userId() ?: return
        Supa.client.from("device_tokens").upsert(DeviceToken(userId, token))
    }

    fun registerCurrent() {
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                GlobalScope.launch { runCatching { save(token) } }
            }
        }
    }
}
