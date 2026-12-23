package com.kapdroid.pomtom.designsystem.util

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Height covered by the floating tab bar. Screens under it scroll this much further. */
val LocalBarSpace = compositionLocalOf { 0.dp }

/** Keeps a screen clear of the status bar and any cutout. The bottom is up to the screen: it scrolls under the tab bar. */
@Composable
fun screenInsets(): Modifier = Modifier.windowInsetsPadding(
    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
)
