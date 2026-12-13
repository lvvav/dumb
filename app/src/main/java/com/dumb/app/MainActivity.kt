package com.dumb.app

import android.Manifest
import android.content.Intent
import android.widget.Toast
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.status.SessionStatus
import com.dumb.app.data.AuthRepository
import com.dumb.app.data.PushRegistrar
import com.dumb.app.data.Supa
import com.dumb.app.ui.screens.AuthScreen
import com.dumb.app.ui.screens.CallScreen
import com.dumb.app.ui.screens.ChatListScreen
import com.dumb.app.ui.screens.ChatScreen
import com.dumb.app.ui.screens.NewChatScreen
import com.dumb.app.ui.screens.FeedScreen
import com.dumb.app.ui.screens.PostScreen
import com.dumb.app.ui.screens.ProfileScreen
import com.dumb.app.ui.AppTab
import com.dumb.app.ui.screens.ProfileSetupScreen
import com.dumb.app.data.ProfileRepository
import com.dumb.app.ui.screens.SettingsScreen
import com.dumb.app.ui.theme.BloomTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    // Звонок, открытый из уведомления: (id звонка, id чата)
    private var pendingCall by mutableStateOf<Pair<String, String>?>(null)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleAuthLink(intent)
        readCallIntent(intent)
        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            BloomTheme {
                Surface(Modifier, color = MaterialTheme.colorScheme.background) {
                    BloomRoot(pendingCall) { pendingCall = null }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAuthLink(intent)
        readCallIntent(intent)
    }

    // Возврат из браузера после входа через Google: передаём ссылку в Supabase и сообщаем результат.
    private fun handleAuthLink(i: Intent) {
        val data = i.data ?: return
        if (data.scheme != "bloom") return
        try {
            val q = (data.query ?: "").take(60)
            val f = (data.encodedFragment ?: "").take(60)
            Toast.makeText(this, "Ссылка: ?$q #$f", Toast.LENGTH_LONG).show()
            Supa.client.handleDeeplinks(i)
        } catch (e: Exception) {
            Toast.makeText(this, "Вход: ошибка ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun readCallIntent(i: Intent) {
        val callId = i.getStringExtra("call_id") ?: return
        val chatId = i.getStringExtra("chat_id") ?: return
        pendingCall = callId to chatId
    }
}

@Composable
private fun BloomRoot(pendingCall: Pair<String, String>?, onCallHandled: () -> Unit) {
    var screen by remember { mutableStateOf<Screen>(Screen.Login) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Системная кнопка «назад» ведёт на предыдущий экран, а не выкидывает из приложения
    BackHandler(enabled = screen != Screen.Chats && screen != Screen.Login && screen != Screen.SetupProfile) {
        screen = backTarget(screen)
    }

    // Открытие звонка из уведомления
    LaunchedEffect(pendingCall) {
        pendingCall?.let { (callId, chatId) ->
            screen = Screen.Call(callId, chatId, incoming = true)
            onCallHandled()
        }
    }

    // Экран зависит от входа: вошёл — список чатов, вышел — экран входа.
    LaunchedEffect(Unit) {
        Supa.client.auth.sessionStatus.collect { status ->
            Toast.makeText(context, "Статус входа: ${status::class.simpleName}", Toast.LENGTH_SHORT).show()
            when (status) {
                is SessionStatus.Authenticated -> {
                    PushRegistrar.registerCurrent()
                    if (screen is Screen.Login) {
                        val profile = runCatching { ProfileRepository.me() }.getOrNull()
                        screen = if (profile == null || profile.username.isNullOrBlank()) Screen.SetupProfile else Screen.Chats
                    }
                }
                is SessionStatus.NotAuthenticated -> screen = Screen.Login
                else -> Unit
            }
        }
    }

    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            val forward = targetState.depth >= initialState.depth
            (slideInHorizontally(tween(380)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(380))) togetherWith
                (slideOutHorizontally(tween(380)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(380)))
        },
        label = "nav"
    ) { s ->
        when (s) {
            Screen.Login -> AuthScreen(onLoggedIn = { })
            Screen.Chats -> ChatListScreen(
                onOpenChat = { id, title -> screen = Screen.Chat(id, title) },
                onNewChat = { screen = Screen.NewChat },
                onOpenFeed = { screen = Screen.Feed },
                onTab = { screen = tabScreen(it) },
                onOpenSettings = { screen = Screen.Settings }
            )
            Screen.Feed -> FeedScreen(onBack = { screen = Screen.Chats }, onOpenPost = { screen = Screen.Post(it) }, onTab = { screen = tabScreen(it) })
            Screen.Profile -> ProfileScreen(
                onOpenPost = { screen = Screen.Post(it) },
                onTab = { screen = tabScreen(it) },
                onNewPost = { screen = Screen.Feed },
                onOpenSettings = { screen = Screen.Settings }
            )
            is Screen.Post -> PostScreen(postId = s.id, onBack = { screen = Screen.Feed })
            Screen.NewChat -> NewChatScreen(
                onBack = { screen = Screen.Chats },
                onCreated = { id, title -> screen = Screen.Chat(id, title) }
            )
            is Screen.Chat -> ChatScreen(
                chatId = s.id,
                title = s.title,
                onBack = { screen = Screen.Chats },
                onStartCall = { callId -> screen = Screen.Call(callId, s.id, incoming = false) }
            )
            Screen.SetupProfile -> ProfileSetupScreen(onDone = { screen = Screen.Chats })
            Screen.Settings -> SettingsScreen(
                onTab = { screen = tabScreen(it) },
                onBack = { screen = Screen.Chats },
                onLogout = { scope.launch { runCatching { AuthRepository.signOut() } } }
            )
            is Screen.Call -> CallScreen(
                callId = s.callId,
                chatId = s.chatId,
                incoming = s.incoming,
                onEnd = { screen = Screen.Chats }
            )
        }
    }
}

private fun backTarget(s: Screen): Screen = when (s) {
    is Screen.Post -> Screen.Feed
    else -> Screen.Chats
}

private fun tabScreen(tab: AppTab): Screen = when (tab) {
    AppTab.CHATS -> Screen.Chats
    AppTab.FEED -> Screen.Feed
    AppTab.CONTACTS -> Screen.NewChat
    AppTab.PROFILE -> Screen.Profile
    AppTab.SETTINGS -> Screen.Settings
}

sealed interface Screen {
    val depth: Int
    data object Login : Screen { override val depth = 0 }
    data object SetupProfile : Screen { override val depth = 0 }
    data object Chats : Screen { override val depth = 1 }
    data object NewChat : Screen { override val depth = 2 }
    data class Chat(val id: String, val title: String) : Screen { override val depth = 2 }
    data object Settings : Screen { override val depth = 2 }
    data object Feed : Screen { override val depth = 2 }
    data object Profile : Screen { override val depth = 2 }
    data class Post(val id: String) : Screen { override val depth = 3 }
    data class Call(val callId: String, val chatId: String, val incoming: Boolean) : Screen { override val depth = 3 }
}
