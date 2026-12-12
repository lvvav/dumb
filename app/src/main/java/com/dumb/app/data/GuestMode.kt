package com.dumb.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// Гостевой режим: приложение открывается с демо-данными, без входа и без сервера.
object GuestMode {
    var enabled by mutableStateOf(false)
}
