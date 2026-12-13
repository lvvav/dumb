package com.dumb.app.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.result.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class PostRow(
    val id: String,
    val author_id: String,
    val body: String,
    val views: Int = 0,
    val created_at: String? = null
)

@Serializable
data class CommentRow(
    val id: String,
    val post_id: String,
    val author_id: String,
    val body: String,
    val created_at: String? = null
)

@Serializable private data class NewPost(val author_id: String, val body: String)
@Serializable private data class NewComment(val post_id: String, val author_id: String, val body: String)

object PostRepository {
    private fun myId(): String = AuthRepository.userId() ?: error("Нет входа")

    suspend fun feed(): List<PostRow> =
        Supa.client.from("posts").select {
            order("created_at", Order.DESCENDING)
            limit(100)
        }.decodeList<PostRow>()

    suspend fun mine(): List<PostRow> =
        Supa.client.from("posts").select {
            filter { eq("author_id", myId()) }
            order("created_at", Order.DESCENDING)
        }.decodeList<PostRow>()

    suspend fun get(id: String): PostRow =
        Supa.client.from("posts").select { filter { eq("id", id) } }.decodeSingle<PostRow>()

    suspend fun create(body: String) {
        Supa.client.from("posts").insert(NewPost(myId(), body))
    }

    suspend fun delete(id: String) {
        Supa.client.from("posts").delete { filter { eq("id", id) } }
    }

    suspend fun markViewed(id: String) {
        Supa.client.postgrest.rpc("increment_post_views", buildJsonObject { put("p_id", id) })
    }

    suspend fun comments(postId: String): List<CommentRow> =
        Supa.client.from("post_comments").select {
            filter { eq("post_id", postId) }
            order("created_at", Order.ASCENDING)
        }.decodeList<CommentRow>()

    suspend fun addComment(postId: String, body: String) {
        Supa.client.from("post_comments").insert(NewComment(postId, myId(), body))
    }

    suspend fun commentCounts(postIds: List<String>): Map<String, Int> {
        if (postIds.isEmpty()) return emptyMap()
        return Supa.client.from("post_comments").select { filter { isIn("post_id", postIds) } }
            .decodeList<CommentRow>().groupingBy { it.post_id }.eachCount()
    }
}
