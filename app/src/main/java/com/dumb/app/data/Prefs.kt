package com.dumb.app.data

import android.content.Context
import com.dumb.app.BloomApp

// Все локальные настройки приложения (хранятся на телефоне).
object Prefs {
    private val sp by lazy { BloomApp.app.getSharedPreferences("dumb_prefs", Context.MODE_PRIVATE) }
    private fun b(k: String, d: Boolean) = sp.getBoolean(k, d)
    private fun wb(k: String, v: Boolean) { sp.edit().putBoolean(k, v).apply() }
    private fun f(k: String, d: Float) = sp.getFloat(k, d)
    private fun wf(k: String, v: Float) { sp.edit().putFloat(k, v).apply() }
    private fun s(k: String, d: String) = sp.getString(k, d) ?: d
    private fun ws(k: String, v: String) { sp.edit().putString(k, v).apply() }

    // Оформление
    var accent: Long
        get() = sp.getLong("accent", 0xFFFFFFFF)
        set(v) { sp.edit().putLong("accent", v).apply() }
    var background: String?
        get() = sp.getString("background", null)
        set(v) { sp.edit().putString("background", v).apply() }
    var textScale: Float
        get() = f("textScale", 1f)
        set(v) { wf("textScale", v) }
    var sharpBubbles: Boolean
        get() = b("sharpBubbles", false)
        set(v) { wb("sharpBubbles", v) }
    var compactList: Boolean
        get() = b("compactList", false)
        set(v) { wb("compactList", v) }
    var reduceMotion: Boolean
        get() = b("reduceMotion", false)
        set(v) { wb("reduceMotion", v) }

    // Уведомления
    var notifications: Boolean
        get() = b("notifications", true)
        set(v) { wb("notifications", v) }
    var vibration: Boolean
        get() = b("vibration", true)
        set(v) { wb("vibration", v) }
    var notifPreview: Boolean
        get() = b("notifPreview", true)
        set(v) { wb("notifPreview", v) }
    var quietNight: Boolean
        get() = b("quietNight", false)
        set(v) { wb("quietNight", v) }

    // Приватность
    var findBy: String
        get() = s("findBy", "all")
        set(v) { ws("findBy", v) }
    var showOnline: Boolean
        get() = b("showOnline", true)
        set(v) { wb("showOnline", v) }
    var readReceipts: Boolean
        get() = b("readReceipts", true)
        set(v) { wb("readReceipts", v) }
    var showLastSeen: Boolean
        get() = b("showLastSeen", true)
        set(v) { wb("showLastSeen", v) }

    // Данные и память
    var autoPhoto: Boolean
        get() = b("autoPhoto", true)
        set(v) { wb("autoPhoto", v) }
    var autoVideo: Boolean
        get() = b("autoVideo", false)
        set(v) { wb("autoVideo", v) }
    var autoVoice: Boolean
        get() = b("autoVoice", true)
        set(v) { wb("autoVoice", v) }
    var dataSaver: Boolean
        get() = b("dataSaver", false)
        set(v) { wb("dataSaver", v) }

    // Чаты
    var sendByEnter: Boolean
        get() = b("sendByEnter", false)
        set(v) { wb("sendByEnter", v) }
    var hdCircles: Boolean
        get() = b("hdCircles", false)
        set(v) { wb("hdCircles", v) }
}
