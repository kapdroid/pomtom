package com.kapdroid.pomtom.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class PomtomColors(
    val bg0: Color,
    val bg1: Color,
    val bg2: Color,
    val bg3: Color,
    val surface: Color,
    val surface2: Color,
    val cream: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val amber: Color,
    val ember: Color,
    val rose: Color,
    val sage: Color,
    val violet: Color,
    val onAccent: Color,
    val isDark: Boolean,
    /** Accent for text. Same as [amber] unless that is too light to read on this theme's background. */
    val accentText: Color = amber,
    /** Colours of the gradient behind whole screens, top to bottom. Empty draws the drifting glow instead. */
    val backdrop: List<Color> = emptyList(),
    /** Behind a running focus and its celebration. */
    val focusBackdrop: List<Color> = backdrop,
    /** Progress is a setting sun over hills instead of a ripening tomato. */
    val sky: Boolean = false,
)

val LocalPomtomColors = staticCompositionLocalOf<PomtomColors> {
    error("PomtomColors not provided. Wrap your composable in PomtomTheme.")
}
