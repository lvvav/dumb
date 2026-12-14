package com.dumb.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeChild
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

// Состояние блюра, которое корень приложения передаёт всем стеклянным элементам
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * Стеклянная поверхность для плавающих элементов (шапки, нижняя панель, поле ввода, меню).
 * Четыре слоя: тонированная подложка, тёмный внешний контур, световой блик на гранях и мягкая тень.
 * Настоящий блюр фона здесь не делаем: на Compose он требует отдельного слоя RenderEffect и
 * плохо работает на старых телефонах. Вместо него — полупрозрачный градиент, который выглядит так же дорого.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    tint: Color? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            // 4. Мягкая тень: стекло парит над контентом
            .shadow(elevation = 12.dp, shape = shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            // Настоящий блюр фона (haze); без состояния — просто градиент
            .then(LocalHazeState.current?.let { Modifier.hazeChild(it, shape) } ?: Modifier)
            // 1. Подложка: тёмное тонирование rgba(22, 22, 24, 0.72) и лёгкое «запотевание» сверху
            .background(Color(0x6B161618))
            .background(Brush.verticalGradient(listOf(Color(0x2EFFFFFF), Color(0x08FFFFFF), Color(0x00FFFFFF))))
            .then(if (tint != null) Modifier.background(tint) else Modifier)
            // 2. Тёмный внешний контур: отделяет стекло от чёрного фона
            .border(1.dp, Color(0xFF050505), shape)
            // 3. Специулярный блик: тонкая обводка, светлее сверху (0.22) и почти прозрачная снизу (0.04)
            .border(0.5.dp, Brush.verticalGradient(listOf(Color(0x59FFFFFF), Color(0x0FFFFFFF))), shape)
    ) { content() }
}
