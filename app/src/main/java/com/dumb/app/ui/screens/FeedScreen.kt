package com.dumb.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dumb.app.data.AuthRepository
import com.dumb.app.data.CommentRow
import com.dumb.app.data.PostRepository
import com.dumb.app.data.PostRow
import com.dumb.app.data.PostStats
import com.dumb.app.data.ProfileRepository
import com.dumb.app.data.ProfileRow
import com.dumb.app.ui.AppBottomBar
import com.dumb.app.ui.AppTab
import com.dumb.app.ui.CircleButton
import com.dumb.app.ui.EnterAnimation
import com.dumb.app.ui.GlassSurface
import com.dumb.app.ui.pressScale
import com.dumb.app.ui.AmbientBackground
import com.dumb.app.ui.theme.BloomColors
import kotlinx.coroutines.launch

internal fun authorName(p: ProfileRow?) = p?.display_name ?: p?.username ?: "Пользователь"

internal fun timeLabel(iso: String?): String = iso?.take(16)?.replace('T', ' ') ?: ""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(onBack: () -> Unit, onOpenPost: (String) -> Unit, onTab: (AppTab) -> Unit = {}) {
    val scope = rememberCoroutineScope()
    var posts by remember { mutableStateOf<List<PostRow>>(emptyList()) }
    var authors by remember { mutableStateOf<Map<String, ProfileRow>>(emptyMap()) }
    var stats by remember { mutableStateOf<Map<String, PostStats>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var composing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val myId = AuthRepository.userId()

    val reload: suspend () -> Unit = {
        runCatching {
            val list = PostRepository.feed()
            authors = ProfileRepository.byIds(list.map { it.author_id }.distinct())
            stats = PostRepository.stats(list.map { it.id })
            posts = list
            error = null
        }.onFailure { error = it.message }
        loading = false
    }
    LaunchedEffect(Unit) { reload() }

    EnterAnimation {
        Box {
        AmbientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Лента",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    CircleButton(Icons.Rounded.ArrowBack, "Назад", onBack)
                }
            },
            bottomBar = { AppBottomBar(AppTab.FEED, onTab) },
            floatingActionButton = {
                Box(
                    Modifier.size(60.dp).pressScale { composing = true }
                        .clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Add, contentDescription = "Новый пост", tint = Color.Black) }
            }
        ) { padding ->
            when {
                loading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
                error != null && posts.isEmpty() -> Text(
                    "Не удалось загрузить ленту: $error",
                    modifier = Modifier.padding(padding).padding(20.dp),
                    color = Color(0xFFCFCFCF)
                )
                posts.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                    Text("Пока нет постов", color = BloomColors.TextDim)
                }
                else -> LazyColumn(
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(posts, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            author = authors[post.author_id],
                            stats = stats[post.id] ?: PostStats(),
                            mine = post.author_id == myId,
                            onOpen = { onOpenPost(post.id) },
                            onDelete = { scope.launch { runCatching { PostRepository.delete(post.id) }; reload() } },
                            onLike = {
                                scope.launch {
                                    runCatching { PostRepository.toggleLike(post.id, stats[post.id]?.liked == true) }
                                    stats = runCatching { PostRepository.stats(posts.map { it.id }) }.getOrDefault(stats)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (composing) AlertDialog(
        onDismissRequest = { if (!busy) composing = false },
        title = { Text("Новый пост") },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Что нового?") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            )
        },
        confirmButton = {
            TextButton(
                enabled = draft.isNotBlank() && !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching { PostRepository.create(draft.trim()) }.onFailure { error = it.message }
                        draft = ""
                        busy = false
                        composing = false
                        reload()
                    }
                }
            ) { Text("Опубликовать") }
        },
        dismissButton = { TextButton(onClick = { composing = false }) { Text("Отмена") } }
    )
        }
    }

@Composable
internal fun PostCard(
    post: PostRow,
    author: ProfileRow?,
    stats: PostStats,
    mine: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onLike: () -> Unit,
    onArchive: (() -> Unit)? = null
) {
    var confirmDelete by remember { mutableStateOf(false) }
    GlassSurface(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        authorName(author).firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(authorName(author), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                    Text(timeLabel(post.created_at), style = MaterialTheme.typography.bodySmall, color = BloomColors.TextDim)
                }
                if (mine) IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Удалить пост", tint = Color(0xFFCFCFCF))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(post.body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LikePill(liked = stats.liked, count = stats.likes, onClick = onLike)
                StatPill("💬 ${stats.comments}")
                StatPill("👁 ${post.views}")
                Spacer(Modifier.weight(1f))
                if (onArchive != null) TextButton(onClick = onArchive) {
                    Text(if (post.archived) "Вернуть" else "В архив", color = BloomColors.TextDim)
                }
            }
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Удалить пост?") },
        text = { Text("Пост и комментарии к нему будут удалены.") },
        confirmButton = {
            TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Удалить", color = Color(0xFFCFCFCF)) }
        },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } }
    )
}

@Composable
private fun LikePill(liked: Boolean, count: Int, onClick: () -> Unit) {
    val tint = if (liked) Color(0xFFFF4D6D) else BloomColors.TextDim
    GlassSurface(Modifier.clickable(onClick = onClick), shape = RoundedCornerShape(50.dp)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Favorite, contentDescription = "Нравится", tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("$count", style = MaterialTheme.typography.labelLarge, color = tint)
        }
    }
}

@Composable
private fun StatPill(text: String) {
    GlassSurface(shape = RoundedCornerShape(50.dp)) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = BloomColors.TextDim
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostScreen(postId: String, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var post by remember { mutableStateOf<PostRow?>(null) }
    var author by remember { mutableStateOf<ProfileRow?>(null) }
    var comments by remember { mutableStateOf<List<CommentRow>>(emptyList()) }
    var authors by remember { mutableStateOf<Map<String, ProfileRow>>(emptyMap()) }
    var stats by remember { mutableStateOf(PostStats()) }
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val myId = AuthRepository.userId()

    val reload: suspend () -> Unit = {
        runCatching {
            val p = PostRepository.get(postId)
            post = p
            author = ProfileRepository.byIds(listOf(p.author_id))[p.author_id]
            comments = PostRepository.comments(postId)
            authors = ProfileRepository.byIds(comments.map { it.author_id }.distinct())
            stats = PostRepository.stats(listOf(postId))[postId] ?: PostStats()
            error = null
        }.onFailure { error = it.message }
    }

    LaunchedEffect(postId) {
        runCatching { PostRepository.markViewed(postId) }
        reload()
    }

    EnterAnimation {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleButton(Icons.Rounded.ArrowBack, "Назад", onBack)
                    Spacer(Modifier.width(14.dp))
                    Text("Пост", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                }
            },
            bottomBar = {
                GlassSurface(
                    Modifier.fillMaxWidth().padding(12.dp),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = { Text("Комментарий") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 4
                        )
                        Spacer(Modifier.width(6.dp))
                        IconButton(
                            enabled = input.isNotBlank(),
                            onClick = {
                                val text = input.trim()
                                input = ""
                                scope.launch {
                                    runCatching { PostRepository.addComment(postId, text) }.onFailure { error = it.message }
                                    reload()
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = "Отправить", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                post?.let { p ->
                    item {
                        PostCard(
                            post = p,
                            author = author,
                            stats = stats.copy(comments = comments.size),
                            mine = p.author_id == myId,
                            onOpen = {},
                            onDelete = { scope.launch { runCatching { PostRepository.delete(p.id) }; onBack() } },
                            onLike = {
                                scope.launch {
                                    runCatching { PostRepository.toggleLike(p.id, stats.liked) }
                                    stats = runCatching { PostRepository.stats(listOf(p.id))[p.id] }.getOrNull() ?: stats
                                }
                            }
                        )
                    }
                }
                error?.let { item { Text("Ошибка: $it", color = Color(0xFFCFCFCF)) } }
                items(comments, key = { it.id }) { c ->
                    GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                authorName(authors[c.author_id]),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(c.body, color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }
        }
    }
}
