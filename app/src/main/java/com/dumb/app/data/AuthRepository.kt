package com.dumb.app.data

import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.OTP

// Вход: через Google (браузер и возврат в приложение) или по коду из письма.
object AuthRepository {
    const val REDIRECT_URL = "dumb://login-callback"

    suspend fun signInWithGoogle() {
        Supa.client.auth.signInWith(Google, redirectUrl = REDIRECT_URL)
    }

    suspend fun sendEmailCode(email: String) {
        Supa.client.auth.signInWith(OTP) {
            this.email = email
            createUser = true
        }
    }

    suspend fun verifyEmailCode(email: String, code: String) {
        Supa.client.auth.verifyEmailOtp(type = OtpType.Email.EMAIL, email = email, token = code)
    }

    suspend fun signOut() {
        Supa.client.auth.signOut()
    }

    fun userId(): String? = if (GuestMode.enabled) "guest" else Supa.client.auth.currentUserOrNull()?.id
}
