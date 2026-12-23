package com.kapdroid.pomtom.timer.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme

/** Timer digits sized to the screen rather than the font setting: they are already the biggest thing on it. */
@Composable
internal fun timerStyle(size: Dp): TextStyle =
    PomtomTheme.typography.timer.copy(fontSize = with(LocalDensity.current) { size.toSp() }, lineHeight = 1.1.em)
