package com.dumb.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Полупрозрачная «жидкостеклянная» поверхность: мягкий блик сверху, светящаяся рамка, лёгкая тонировка. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    tint: Color? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .clip(shape)
            .background(Color(0x59141418))
            .background(Brush.verticalGradient(listOf(Color(0x3DFFFFFF), Color(0x12FFFFFF), Color(0x08FFFFFF))))
            .then(if (tint != null) Modifier.background(tint) else Modifier)
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color(0x80FFFFFF), Color(0x12FFFFFF), Color(0x40FFFFFF))),
                shape
            )
    ) { content() }
}
