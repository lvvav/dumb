package com.dumb.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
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

enum class AppTab { CHATS, FEED, CONTACTS, PROFILE }

@Composable
fun AppBottomBar(selected: AppTab, onTab: (AppTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(BloomColors.SurfaceHigh)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BarItem(AppTab.CHATS, "Чаты", Icons.Filled.Email, selected, onTab)
        BarItem(AppTab.CONTACTS, "Контакты", Icons.Filled.Search, selected, onTab)
        BarItem(AppTab.FEED, "Лента", Icons.Filled.Star, selected, onTab)
        BarItem(AppTab.PROFILE, "Профиль", Icons.Filled.Person, selected, onTab)
    }
}

@Composable
private fun BarItem(tab: AppTab, label: String, icon: ImageVector, selected: AppTab, onTab: (AppTab) -> Unit) {
    val active = tab == selected
    val tint = if (active) MaterialTheme.colorScheme.primary else BloomColors.TextDim
    Column(
        Modifier.clip(RoundedCornerShape(20.dp)).clickable { onTab(tab) }.padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}
