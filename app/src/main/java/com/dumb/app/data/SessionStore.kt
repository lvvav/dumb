package com.dumb.app.data

import android.content.Context
import com.dumb.app.BloomApp
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.serialization.json.Json

/** Хранит сессию входа на диске, чтобы не входить через Google после каждого закрытия приложения. */
class PrefsSessionManager : SessionManager {
    private val prefs by lazy {
        BloomApp.app.getSharedPreferences("bloom_session", Context.MODE_PRIVATE)
    }

    override suspend fun saveSession(session: UserSession) {
        prefs.edit().putString(KEY, Json.encodeToString(UserSession.serializer(), session)).apply()
    }

    override suspend fun loadSession(): UserSession? {
        val raw = prefs.getString(KEY, null) ?: return null
        return runCatching { Json.decodeFromString(UserSession.serializer(), raw) }.getOrNull()
    }

    override suspend fun deleteSession() {
        prefs.edit().remove(KEY).apply()
    }

    private companion object {
        const val KEY = "session"
    }
}
