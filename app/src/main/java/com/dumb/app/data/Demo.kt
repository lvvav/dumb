package com.dumb.app.data

// Демо-данные для гостевого режима: список чатов, переписка и профиль.
object Demo {
    val profile = ProfileRow(id = "guest", username = "guest", display_name = "Гость Dumb")

    val chats = listOf(
        ChatItem("demo-1", "direct", "Аня"),
        ChatItem("demo-2", "direct", "Макс"),
        ChatItem("demo-3", "group", "Друзья"),
        ChatItem("demo-4", "direct", "Лена"),
        ChatItem("demo-5", "group", "Работа")
    )

    private val lines = listOf(
        "Привет! Как дела?",
        "Всё отлично, а у тебя?",
        "Тоже норм, вечером созвонимся?",
        "Давай в 8, покажу новую версию",
        "Ок, жду 👍",
        "Скинь ссылку на сборку"
    )

    fun messages(chatId: String): List<MessageRow> = lines.mapIndexed { i, text ->
        MessageRow(
            id = "$chatId-$i",
            chat_id = chatId,
            sender_id = if (i % 2 == 0) "demo-other" else "guest",
            type = "text",
            body = text,
            created_at = "2026-12-12T1${i}:00:00Z"
        )
    }
}
