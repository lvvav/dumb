package com.dumb.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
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
import com.dumb.app.ui.theme.BloomColors

enum class AppTab { CHATS, FEED, CONTACTS, PROFILE, SETTINGS }

/**
 * Плавающая liquid-glass таббар в духе iOS:
 * капсула над системной панелью, пружинистый selection.
 */
@Composable
fun AppBottomBar(selected: AppTab, onTab: (AppTab) -> Unit, compact: Boolean = false) {
    val verticalPad by animateDpAsState(if (compact) 6.dp else 12.dp, tween(280), label = "barPad")
    val barHeight by animateDpAsState(
        if (compact) 56.dp else 68.dp,
        spring(stiffness = Spring.StiffnessMediumLow),
        label = "barH"
    )

    LiquidBar(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = verticalPad)
            .height(barHeight),
        shape = RoundedCornerShape(36.dp)
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarItem(AppTab.CHATS, "Чаты", Icons.Rounded.Email, selected, compact, onTab)
            BarItem(AppTab.CONTACTS, "Люди", Icons.Rounded.Group, selected, compact, onTab)
            BarItem(AppTab.SETTINGS, "Ещё", Icons.Rounded.Settings, selected, compact, onTab)
            BarItem(AppTab.PROFILE, "Я", Icons.Rounded.Person, selected, compact, onTab)
        }
    }
}

@Composable
private fun BarItem(
    tab: AppTab,
    label: String,
    icon: ImageVector,
    selected: AppTab,
    compact: Boolean,
    onTab: (AppTab) -> Unit
) {
    val active = tab == selected
    val scale by animateFloatAsState(
        targetValue = if (active) 1.1f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow),
        label = "tabScale"
    )
    val tint by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primary else BloomColors.TextDim,
        animationSpec = tween(220),
        label = "tabTint"
    )
    val pillAlpha by animateFloatAsState(if (active) 1f else 0f, tween(240), label = "pill")

    Column(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onTab(tab) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(width = 40.dp, height = 28.dp)
                    .graphicsLayer { alpha = pillAlpha * 0.2f }
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
            )
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
        }
        if (!compact) {
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
        }
    }
}
