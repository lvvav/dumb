package com.dumb.app.data

import com.dumb.app.BuildConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

object Supa {
    val client = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_KEY
    ) {
        install(Auth) {
            scheme = "bloom"
            host = "login-callback"
            sessionManager = PrefsSessionManager()
        }
        install(Postgrest)
        install(Realtime)
        install(Storage)
    }
}
