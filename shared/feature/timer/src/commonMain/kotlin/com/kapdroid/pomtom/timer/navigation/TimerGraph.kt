package com.kapdroid.pomtom.timer.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.kapdroid.pomtom.timer.presentation.HomeScreen
import kotlinx.serialization.Serializable

@Serializable
data object TimerHomeRoute

/**
 * Session and Strict routes. Both live at the **top-level** nav graph (registered in `AppNavHost`)
 * — not inside the timer tab's nested NavHost. Promoting it lets `shouldShowAppShell`
 * see them as the current outer destination and hide the bottom nav while a focus session
 * is running. If it stayed nested, the outer controller would always read TimerTabRoute
 * and the bottom nav would still show during focus.
 */
@Serializable
data object TimerSessionRoute

@Serializable
data object TimerStrictRoute

fun NavGraphBuilder.timerGraph(
    onOpenAudioMixer: () -> Unit,
    onOpenGoals: () -> Unit,
    onCreateGoal: () -> Unit,
    onOpenSession: (sessionId: String) -> Unit,
    onOpenStrict: (sessionId: String) -> Unit,
) {
    composable<TimerHomeRoute> {
        HomeScreen(
            onOpenSession = onOpenSession,
            onOpenStrict = onOpenStrict,
            onOpenAudioMixer = onOpenAudioMixer,
            onOpenGoals = onOpenGoals,
            onCreateGoal = onCreateGoal,
        )
    }
}
