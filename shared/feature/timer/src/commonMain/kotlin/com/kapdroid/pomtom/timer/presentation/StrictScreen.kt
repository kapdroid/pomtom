package com.kapdroid.pomtom.timer.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.designsystem.components.BackInterceptor
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.WithWindowMetrics
import com.kapdroid.pomtom.designsystem.util.stableSafeAreaPadding
import com.kapdroid.pomtom.platform.FocusModeController
import com.kapdroid.pomtom.timer.presentation.components.Chip
import com.kapdroid.pomtom.timer.presentation.components.SessionStage
import com.kapdroid.pomtom.timer.presentation.components.StageColors
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

private const val HOLD_DURATION_MS = 3_000

@Composable
fun StrictScreen(
    /** With the focused time if the session ended because the app was left. */
    onExit: (leftAfterMs: Long?) -> Unit,
    onCelebrate: (sessionId: String, goalId: String?) -> Unit,
    viewModel: SessionViewModel = koinViewModel(),
    focusModeController: FocusModeController = koinInject(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val nav by viewModel.navigationEvents.collectAsStateWithLifecycle()

    // Lock the user in. While the session is running or paused, the system back
    // gesture is intercepted and discarded — the only escape is the in-screen
    // 3-second hold-to-emergency-exit gesture (which routes through onAbort →
    // SessionUiEvent.Stop → navigation back to home).
    BackInterceptor(enabled = state.isRunning || state.isPaused)

    DisposableEffect(focusModeController) {
        focusModeController.enable()
        onDispose { focusModeController.disable() }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val current = viewModel.uiState.value
                if (current.isRunning || current.isPaused) {
                    viewModel.onEvent(SessionUiEvent.Leave)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Single navigation guard. Emergency exit fires both `SessionNavigation.Back` AND
    // makes the active session null — without this guard, both LaunchedEffects below
    // would call onExit/onCelebrate, leading to a double pop and the user landing on
    // the wrong screen (or empty back stack).
    var hasNavigatedAway by remember { mutableStateOf(false) }

    LaunchedEffect(nav) {
        when (val target = nav) {
            SessionNavigation.Back, is SessionNavigation.Left -> {
                if (!hasNavigatedAway) {
                    hasNavigatedAway = true
                    onExit((target as? SessionNavigation.Left)?.focusedMs)
                }
                viewModel.consumeNavigation()
            }
            is SessionNavigation.Celebrate -> {
                if (!hasNavigatedAway) {
                    hasNavigatedAway = true
                    onCelebrate(target.sessionId, target.goalId)
                }
                viewModel.consumeNavigation()
            }
            null -> Unit
        }
    }
    LaunchedEffect(state.session == null, state.isLoading) {
        if (state.isLoading || state.session != null) return@LaunchedEffect
        delay(1_000) // let a finished session reach its celebration first
        if (!hasNavigatedAway) {
            hasNavigatedAway = true
            onExit(null)
        }
    }

    WithWindowMetrics { metrics ->
        val roomy = !metrics.isLandscape || metrics.heightDp >= 400.dp
        SessionStage(
            state = state,
            // Stays the same when FocusModeController hides the system bars, so nothing jumps.
            safeArea = stableSafeAreaPadding(),
            // Opening the sound mixer would leave this screen.
            onSound = null,
            badge = { look ->
                Chip("Strict", look, spoken = "Strict mode is on") {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = look.top, modifier = Modifier.size(16.dp))
                }
            },
        ) { look ->
            // A small phone held sideways only has room for the time.
            if (roomy) {
                Text(
                    text = "Leaving the app or locking the phone ends this session.",
                    style = PomtomTheme.typography.caption,
                    color = look.ground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
            }
            HoldToExitButton(look) { viewModel.onEvent(SessionUiEvent.Stop) }
        }
    }
}

@Composable
private fun HoldToExitButton(look: StageColors, onAbort: () -> Unit) {
    var holding by remember { mutableStateOf(false) }
    val holdProgress = remember { Animatable(0f) }

    LaunchedEffect(holding) {
        if (holding) {
            holdProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = HOLD_DURATION_MS, easing = LinearEasing),
            )
            if (holding) onAbort()
        } else {
            holdProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 220, easing = LinearEasing),
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(look.flat)
            // A screen reader can't hold, so its double-tap is the deliberate act.
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick("End session") { onAbort(); true }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        tryAwaitRelease()
                        holding = false
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val width = maxWidth
        Box(
            modifier = Modifier
                .width(width * holdProgress.value)
                .fillMaxSize()
                .align(Alignment.CenterStart)
                .background(look.onFlat.copy(alpha = 0.22f)),
        )
        val secondsLeft = ((HOLD_DURATION_MS / 1000f) * (1f - holdProgress.value))
            .coerceAtLeast(0f)
        Text(
            text = if (holding) "Keep holding, ${formatSeconds(secondsLeft)} s"
            else "Hold to give up",
            style = PomtomTheme.typography.bodyEmphasis,
            color = look.onFlat,
        )
    }
}

private fun formatSeconds(value: Float): String {
    val rounded = (value * 10f).roundToInt() / 10f
    val whole = rounded.toInt()
    val tenth = ((rounded - whole) * 10f).roundToInt()
    return "$whole.$tenth"
}
