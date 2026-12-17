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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onOpenPost: (String) -> Unit,
    onTab: (AppTab) -> Unit,
    onNewPost: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var me by remember { mutableStateOf<ProfileRow?>(null) }
    var posts by remember { mutableStateOf<List<PostRow>>(emptyList()) }
    var stats by remember { mutableStateOf<Map<String, PostStats>>(emptyMap()) }
    var archive by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val myId = me?.id

    val reload: suspend () -> Unit = {
        runCatching {
            me = ProfileRepository.me()
            val list = PostRepository.mine(archive)
            posts = list
            stats = PostRepository.stats(list.map { it.id })
            error = null
        }.onFailure { error = it.message }
    }
    LaunchedEffect(archive) { reload() }

    val name = me?.display_name ?: me?.username ?: "Пользователь"

    EnterAnimation {
        Box {
        AmbientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { AppBottomBar(AppTab.PROFILE, onTab) },
            floatingActionButton = {
                Box(
                    Modifier.size(60.dp).pressScale(onNewPost)
                        .clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Add, contentDescription = "Новый пост", tint = Color.Black) }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(Modifier.fillMaxWidth().statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.weight(1f))
                        CircleButton(Icons.Rounded.Settings, "Настройки", onOpenSettings)
                    }
                }
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.size(104.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                color = Color.Black,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(name, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                        me?.username?.let { Text("@$it", color = BloomColors.TextDim) }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        TabPill("Публикации", !archive) { archive = false }
                        Spacer(Modifier.width(8.dp))
                        TabPill("Архив публикаций", archive) { archive = true }
                    }
                }
                error?.let { item { Text("Ошибка: $it", color = Color(0xFFCFCFCF)) } }
                if (posts.isEmpty()) {
                    item {
                        Text(
                            if (archive) "Архив пока пуст" else "Публикаций пока нет",
                            color = BloomColors.TextDim,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(posts, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            author = me,
                            stats = stats[post.id] ?: PostStats(),
                            mine = true,
                            onOpen = { onOpenPost(post.id) },
                            onDelete = { scope.launch { runCatching { PostRepository.delete(post.id) }; reload() } },
                            onLike = {
                                scope.launch {
                                    runCatching { PostRepository.toggleLike(post.id, stats[post.id]?.liked == true) }
                                    stats = runCatching { PostRepository.stats(posts.map { it.id }) }.getOrDefault(stats)
                                }
                            },
                            onArchive = {
                                scope.launch {
                                    runCatching { PostRepository.setArchived(post.id, !post.archived) }
                                    reload()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
        }
    }

@Composable
private fun TabPill(label: String, active: Boolean, onClick: () -> Unit) {
    GlassSurface(
        Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        tint = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else null
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            color = if (active) MaterialTheme.colorScheme.onBackground else BloomColors.TextDim,
            fontWeight = FontWeight.SemiBold
        )
    }
}
