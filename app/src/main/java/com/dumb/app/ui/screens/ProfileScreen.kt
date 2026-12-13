package com.dumb.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import com.dumb.app.data.ProfileRepository
import com.dumb.app.data.ProfileRow
import com.dumb.app.ui.AppBottomBar
import com.dumb.app.ui.AppTab
import com.dumb.app.ui.EnterAnimation
import com.dumb.app.ui.pressScale
import com.dumb.app.ui.theme.BloomColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onOpenPost: (String) -> Unit, onTab: (AppTab) -> Unit, onNewPost: () -> Unit) {
    val scope = rememberCoroutineScope()
    var me by remember { mutableStateOf<ProfileRow?>(null) }
    var posts by remember { mutableStateOf<List<PostRow>>(emptyList()) }
    var authorsCache by remember { mutableStateOf<Map<String, ProfileRow>>(emptyMap()) }
    var counts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var archive by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val reload: suspend () -> Unit = {
        runCatching {
            me = ProfileRepository.me()
            val list = PostRepository.mine()
            posts = list
            counts = PostRepository.commentCounts(list.map { it.id })
            error = null
        }.onFailure { error = it.message }
    }
    LaunchedEffect(Unit) { reload() }

    val name = me?.display_name ?: me?.username ?: "Пользователь"

    EnterAnimation {
        Scaffold(
            containerColor = BloomColors.Black,
            bottomBar = { AppBottomBar(AppTab.PROFILE, onTab) },
            floatingActionButton = {
                Box(
                    Modifier.size(60.dp).pressScale(onNewPost)
                        .clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Add, contentDescription = "Новый пост", tint = Color.Black) }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(104.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(name.firstOrNull()?.uppercaseChar()?.toString() ?: "?", color = Color.Black,
                                style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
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
                error?.let { item { Text("Ошибка: $it", color = Color(0xFFE5484D)) } }
                if (archive) {
                    item { Text("Архив пока пуст", color = BloomColors.TextDim, modifier = Modifier.padding(16.dp)) }
                } else if (posts.isEmpty()) {
                    item { Text("Публикаций пока нет", color = BloomColors.TextDim, modifier = Modifier.padding(16.dp)) }
                } else {
                    items(posts, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            author = me,
                            comments = counts[post.id] ?: 0,
                            mine = true,
                            onOpen = { onOpenPost(post.id) },
                            onDelete = { scope.launch { runCatching { PostRepository.delete(post.id) }; reload() } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabPill(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(24.dp))
            .background(if (active) BloomColors.Outline else BloomColors.SurfaceHigh)
            .pressScale(onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(label, color = if (active) MaterialTheme.colorScheme.onBackground else BloomColors.TextDim, fontWeight = FontWeight.SemiBold)
    }
}
