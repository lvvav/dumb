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

/** iOS Tab Bar: floating capsule, systemBlue active, labels under icons */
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
            .padding(horizontal = 24.dp, vertical = if (compact) 8.dp else 12.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidBar(
            Modifier
                .wrapContentWidth()
                .height(if (compact) 54.dp else 62.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Row(
                Modifier
                    .padding(horizontal = 8.dp)
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockItem(AppTab.CHATS, "Чаты", Icons.Outlined.ChatBubbleOutline, selected, chatsBadge, onTab)
                DockItem(AppTab.CONTACTS, "Контакты", Icons.Outlined.Person, selected, 0, onTab)
                DockItem(AppTab.SETTINGS, "Настройки", Icons.Outlined.Settings, selected, 0, onTab)
                DockItem(AppTab.PROFILE, "Профиль", Icons.Rounded.Person, selected, 0, onTab)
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
        if (active) 1.05f else 1f,
        spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "iosTab"
    )
    val tint by animateColorAsState(
        if (active) BloomColors.Accent else BloomColors.TextDim,
        tween(180),
        label = "iosTint"
    )

    Column(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onTab(tab) }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
            if (badge > 0) {
                Box(
                    Modifier
                        .offset(x = 7.dp, y = (-5).dp)
                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                        .clip(CircleShape)
                        .background(BloomColors.Red)
                        .border(1.5.dp, Color(0xFF1C1C1E), CircleShape)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (badge > 99) "99+" else badge.toString(),
                        color = Color.White,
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
