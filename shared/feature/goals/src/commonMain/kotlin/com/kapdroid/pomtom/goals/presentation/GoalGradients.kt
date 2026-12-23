package com.kapdroid.pomtom.goals.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.theme.palettes.CarbonPalette
import com.kapdroid.pomtom.designsystem.theme.palettes.NightPalette
import com.kapdroid.pomtom.domain.entity.GoalColor
import com.kapdroid.pomtom.domain.entity.GoalType

internal data class GoalGradient(val start: Color, val end: Color, val name: String)

@Composable
@ReadOnlyComposable
internal fun GoalColor.gradient(): GoalGradient {
    // Carbon has no colours of its own, and five greys tell no goals apart.
    val colors = PomtomTheme.colors.let { if (it == CarbonPalette) NightPalette else it }
    return when (this) {
        GoalColor.AMBER -> GoalGradient(colors.amber, colors.ember, "Sunset")
        // In the light themes ember sits right next to amber, too close to tell two goals apart.
        GoalColor.EMBER -> (if (colors.isDark) colors.ember else Color(0xFFB9540B)).let { GoalGradient(it, it, "Ember") }
        GoalColor.ROSE -> GoalGradient(colors.rose, colors.rose, "Bloom")
        GoalColor.SAGE -> GoalGradient(colors.sage, colors.sage, "Forest")
        GoalColor.VIOLET -> GoalGradient(colors.violet, colors.violet, "Dusk")
    }
}

internal fun GoalType.unitLabel(): String = when (this) {
    GoalType.SESSIONS -> "sessions"
    GoalType.MINUTES -> "minutes"
    GoalType.HOURS -> "hours"
    GoalType.DAYS -> "days"
}

/** Ones up to ten, where a single session matters, then fives. */
internal fun nextTarget(target: Int, up: Boolean): Int = when {
    up -> if (target < 10) target + 1 else target + 5
    target <= 10 -> (target - 1).coerceAtLeast(1)
    else -> (target - 5).coerceAtLeast(10)
}
