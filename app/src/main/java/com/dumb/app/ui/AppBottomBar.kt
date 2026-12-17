package com.dumb.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dumb.app.ui.theme.BloomColors

enum class AppTab { CHATS, FEED, CONTACTS, PROFILE, SETTINGS }

@Composable
fun AppBottomBar(
    selected: AppTab,
    onTab: (AppTab) -> Unit,
    compact: Boolean = false,
    chatsBadge: Int = 0
) {
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = if (compact) 8.dp else 14.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidBar(
            Modifier.wrapContentWidth().height(if (compact) 56.dp else 64.dp),
            shape = RoundedCornerShape(32.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 8.dp).fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockItem(AppTab.CHATS, "Чаты", Icons.Outlined.ChatBubbleOutline, selected, chatsBadge, onTab)
                DockItem(AppTab.CONTACTS, "Контакты", Icons.Outlined.Person, selected, 0, onTab)
                DockItem(AppTab.SETTINGS, "Ещё", Icons.Outlined.Settings, selected, 0, onTab)
                DockItem(AppTab.PROFILE, "Я", Icons.Rounded.Person, selected, 0, onTab)
            }
        }
    }
}

@Composable
private fun DockItem(
    tab: AppTab,
    label: String,
    icon: ImageVector,
    selected: AppTab,
    badge: Int,
    onTab: (AppTab) -> Unit
) {
    val active = tab == selected
    val scale by animateFloatAsState(
        if (active) 1.08f else 1f,
        spring(0.55f, Spring.StiffnessMediumLow),
        label = "dock"
    )
    val tint by animateColorAsState(
        if (active) Color.White else BloomColors.TextDim,
        tween(200),
        label = "tint"
    )

    Column(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(18.dp))
            .clickable(remember { MutableInteractionSource() }, null) { onTab(tab) }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(icon, label, tint = tint, modifier = Modifier.size(24.dp))
            if (badge > 0) {
                Box(
                    Modifier
                        .offset(x = 6.dp, y = (-4).dp)
                        .defaultMinSize(18.dp, 18.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.5.dp, Color(0xFF151515), CircleShape)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (badge > 99) "99+" else "$badge",
                        color = Color.Black,
                        fontSize = 10.sp,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint, fontSize = 10.sp)
    }
}
