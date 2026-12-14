package com.dumb.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dumb.app.ui.theme.BloomColors

enum class AppTab { CHATS, FEED, CONTACTS, PROFILE, SETTINGS }

// compact = true, когда список прокручен вниз: панель становится ниже, подписи скрываются
@Composable
fun AppBottomBar(selected: AppTab, onTab: (AppTab) -> Unit, compact: Boolean = false) {
    val verticalPad by animateDpAsState(if (compact) 4.dp else 10.dp, tween(250), label = "barPad")
    GlassSurface(
        // Плавающая капсула: отступы по бокам и снизу, над системной панелью навигации
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = verticalPad),
        shape = RoundedCornerShape(32.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = if (compact) 2.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarItem(AppTab.CHATS, "Чаты", Icons.Rounded.Email, selected, compact, onTab)
            BarItem(AppTab.CONTACTS, "Контакты", Icons.Rounded.Group, selected, compact, onTab)
            BarItem(AppTab.SETTINGS, "Настройки", Icons.Rounded.Settings, selected, compact, onTab)
            BarItem(AppTab.PROFILE, "Профиль", Icons.Rounded.Person, selected, compact, onTab)
        }
    }
}

@Composable
private fun BarItem(tab: AppTab, label: String, icon: ImageVector, selected: AppTab, compact: Boolean, onTab: (AppTab) -> Unit) {
    val active = tab == selected
    val tint = if (active) MaterialTheme.colorScheme.primary else BloomColors.TextDim
    Column(
        Modifier.clip(RoundedCornerShape(20.dp)).clickable { onTab(tab) }.padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint)
        if (!compact) Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}
