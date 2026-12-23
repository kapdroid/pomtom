package com.kapdroid.pomtom.designsystem.util

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import androidx.compose.runtime.Composable

@Composable
fun Modifier.softCard(
    shape: Shape = PomtomTheme.shapes.card,
): Modifier {
    val colors = PomtomTheme.colors
    return this
        .clip(shape)
        .background(color = colors.surface, shape = shape)
        .border(width = 1.dp, color = colors.ink3.copy(alpha = 0.14f), shape = shape)
}
