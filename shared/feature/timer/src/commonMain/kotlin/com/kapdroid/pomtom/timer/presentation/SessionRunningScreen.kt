package com.kapdroid.pomtom.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.designsystem.components.ConfirmDialog
import com.kapdroid.pomtom.designsystem.components.RoundButton
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.timer.presentation.components.ButtonLabel
import com.kapdroid.pomtom.timer.presentation.components.SessionStage
import com.kapdroid.pomtom.timer.presentation.components.StageColors
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SessionRunningScreen(
    onBack: () -> Unit,
    onCelebrate: (sessionId: String, goalId: String?) -> Unit,
    onOpenAudioMixer: () -> Unit,
    viewModel: SessionViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val nav by viewModel.navigationEvents.collectAsStateWithLifecycle()
    // This screen lives on while it fades out; it must not then close the celebration above it.
    var left by remember { mutableStateOf(false) }
    LaunchedEffect(nav) {
        if (nav != null) left = true
        when (val target = nav) {
            SessionNavigation.Back, is SessionNavigation.Left -> {
                onBack()
                viewModel.consumeNavigation()
            }
            is SessionNavigation.Celebrate -> {
                onCelebrate(target.sessionId, target.goalId)
                viewModel.consumeNavigation()
            }
            null -> Unit
        }
    }
    // No session here at all (e.g. restored after a process death). The wait lets a finished session
    // navigate to its celebration, and a skipped focus hand over to its break, before giving up.
    LaunchedEffect(state.isLoading, state.session == null) {
        if (!state.isLoading && state.session == null) {
            delay(1_000)
            if (!left) onBack()
        }
    }

    // Stopping and skipping both throw the focus away, so both ask: "Stop", "Skip" or nothing.
    var asking by rememberSaveable { mutableStateOf<String?>(null) }
    val end = { word: String -> viewModel.onEvent(if (word == "Skip") SessionUiEvent.Skip else SessionUiEvent.Stop) }
    val ask = { word: String ->
        // A break, or a focus barely begun, is nothing to lose.
        if (state.session?.phase == SessionPhase.FOCUS && state.elapsedMs >= 60_000L) asking = word else end(word)
    }
    asking?.let { word ->
        ConfirmDialog(
            title = "$word this focus?",
            text = (if (state.attachedGoal != null) "It won't count toward your goal." else "It won't count as a finished focus.") +
                if (state.isPaused) "" else " Pause instead if you'll be back.",
            confirm = word,
            cancel = "Keep going",
            onConfirm = { asking = null; end(word) },
            onCancel = { asking = null },
        )
    }

    SessionStage(state, Modifier.safeDrawingPadding(), onSound = onOpenAudioMixer) { look ->
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top,
        ) {
            Control(Icons.Rounded.Stop, "Stop", look) { ask("Stop") }
            Control(
                icon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                label = if (state.isPaused) "Resume" else "Pause",
                look = look,
                primary = true,
            ) { viewModel.onEvent(if (state.isPaused) SessionUiEvent.Resume else SessionUiEvent.Pause) }
            val focus = state.session?.phase == SessionPhase.FOCUS
            Control(Icons.Rounded.SkipNext, if (focus) "Skip to break" else "Skip break", look) { ask("Skip") }
        }
    }
}

@Composable
private fun Control(icon: ImageVector, label: String, look: StageColors, primary: Boolean = false, onClick: () -> Unit) {
    // The small buttons sit level with the foot of the big one, however many lines their names take.
    Column(Modifier.width(96.dp).padding(top = if (primary) 0.dp else 20.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        RoundButton(
            icon = icon,
            label = label,
            onClick = onClick,
            fill = if (primary) look.primary else look.flat,
            content = if (primary) look.onPrimary else look.onFlat,
            size = if (primary) 80.dp else 60.dp,
            primary = primary,
        )
        ButtonLabel(label, look)
    }
}
