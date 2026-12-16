package com.dumb.app.data

import android.content.Context
import com.dumb.app.BloomApp

object ChatPrefs {
    private val sp by lazy { BloomApp.app.getSharedPreferences("chat_prefs", Context.MODE_PRIVATE) }

    private fun set(key: String, id: String, on: Boolean) {
        val s = HashSet(sp.getStringSet(key, emptySet()) ?: emptySet())
        if (on) s.add(id) else s.remove(id)
        sp.edit().putStringSet(key, s).apply()
    }

    fun isPinned(id: String): Boolean = sp.getStringSet("pinned", emptySet())?.contains(id) == true
    fun setPinned(id: String, on: Boolean) = set("pinned", id, on)

    fun isMuted(id: String): Boolean = sp.getStringSet("muted", emptySet())?.contains(id) == true
    fun setMuted(id: String, on: Boolean) = set("muted", id, on)

    fun isArchived(id: String): Boolean = sp.getStringSet("archived", emptySet())?.contains(id) == true
    fun setArchived(id: String, on: Boolean) = set("archived", id, on)

    fun isMarkedUnread(id: String): Boolean = sp.getStringSet("unread_mark", emptySet())?.contains(id) == true
    fun setMarkedUnread(id: String, on: Boolean) = set("unread_mark", id, on)

    fun isStarredMsg(id: String): Boolean = sp.getStringSet("starred_msg", emptySet())?.contains(id) == true
    fun setStarredMsg(id: String, on: Boolean) = set("starred_msg", id, on)

    fun draft(id: String): String = sp.getString("draft_$id", "") ?: ""
    fun setDraft(id: String, text: String) {
        if (text.isBlank()) sp.edit().remove("draft_$id").apply()
        else sp.edit().putString("draft_$id", text).apply()
    }

    fun lastOpened(id: String): Long = sp.getLong("opened_$id", 0L)
    fun markOpened(id: String) {
        sp.edit().putLong("opened_$id", System.currentTimeMillis()).apply()
        setMarkedUnread(id, false)
    }
}
