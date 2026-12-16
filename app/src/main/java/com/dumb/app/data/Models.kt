package com.dumb.app.data

import kotlinx.serialization.Serializable

@Serializable
data class ProfileRow(
    val id: String,
    val username: String? = null,
    val display_name: String? = null,
    val avatar_url: String? = null
)

@Serializable
data class ChatRow(val id: String, val type: String, val title: String? = null)

@Serializable
data class MemberRow(val chat_id: String, val user_id: String, val role: String = "member")

@Serializable
data class MessageRow(
    val id: String? = null,
    val chat_id: String,
    val sender_id: String? = null,
    val type: String = "text",
    val body: String? = null,
    val media_path: String? = null,
    val created_at: String? = null,
    val reply_to: String? = null,
    val edited_at: String? = null,
    val deleted: Boolean = false,
    val pinned_at: String? = null,
    val forwarded: Boolean = false
)

// Строка для списка чатов: название + превью последнего сообщения.
data class ChatItem(
    val id: String,
    val type: String,
    val title: String,
    val lastMessage: String? = null,
    val lastAt: String? = null,
    val unread: Int = 0,
    val avatarUrl: String? = null
)

enum class MessageKind {
    TEXT, VOICE, VIDEO_CIRCLE, IMAGE, VIDEO, FILE;

    companion object {
        fun fromDb(value: String): MessageKind = when (value) {
            "voice" -> VOICE
            "video_circle" -> VIDEO_CIRCLE
            "image" -> IMAGE
            "video" -> VIDEO
            "file" -> FILE
            else -> TEXT
        }
    }
}
