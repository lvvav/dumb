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
    val created_at: String? = null,
    val archived: Boolean = false
)

@Serializable
data class CommentRow(
    val id: String,
    val post_id: String,
    val author_id: String,
    val body: String,
    val created_at: String? = null
)

@Serializable
data class PostLikeRow(val post_id: String, val user_id: String)

data class PostStats(val likes: Int = 0, val liked: Boolean = false, val comments: Int = 0)

@Serializable private data class NewPost(val author_id: String, val body: String)
@Serializable private data class NewComment(val post_id: String, val author_id: String, val body: String)
@Serializable private data class NewLike(val post_id: String, val user_id: String)

object PostRepository {
    private fun myId(): String = AuthRepository.userId() ?: error("Нет входа")

    suspend fun feed(): List<PostRow> =
        Supa.client.from("posts").select {
            filter { eq("archived", false) }
            order("created_at", Order.DESCENDING)
            limit(100)
        }.decodeList<PostRow>()

    suspend fun mine(archived: Boolean): List<PostRow> =
        Supa.client.from("posts").select {
            filter {
                eq("author_id", myId())
                eq("archived", archived)
            }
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

    suspend fun setArchived(id: String, archived: Boolean) {
        Supa.client.from("posts").update({ set("archived", archived) }) { filter { eq("id", id) } }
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

    suspend fun toggleLike(postId: String, liked: Boolean) {
        val me = myId()
        if (liked) {
            Supa.client.from("post_likes").delete {
                filter {
                    eq("post_id", postId)
                    eq("user_id", me)
                }
            }
        } else {
            Supa.client.from("post_likes").insert(NewLike(postId, me))
        }
    }

    suspend fun stats(postIds: List<String>): Map<String, PostStats> {
        if (postIds.isEmpty()) return emptyMap()
        val me = myId()
        val comments = Supa.client.from("post_comments").select { filter { isIn("post_id", postIds) } }
            .decodeList<CommentRow>().groupingBy { it.post_id }.eachCount()
        val likes = Supa.client.from("post_likes").select { filter { isIn("post_id", postIds) } }
            .decodeList<PostLikeRow>()
        val likeCount = likes.groupingBy { it.post_id }.eachCount()
        val mine = likes.filter { it.user_id == me }.map { it.post_id }.toSet()
        return postIds.associateWith { id ->
            PostStats(likes = likeCount[id] ?: 0, liked = id in mine, comments = comments[id] ?: 0)
        }
    }
}
