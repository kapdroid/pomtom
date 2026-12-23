package com.kapdroid.pomtom.timer.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.designsystem.components.AuroraBackground
import com.kapdroid.pomtom.designsystem.components.ChunkyButton
import com.kapdroid.pomtom.designsystem.components.ProgressBar
import com.kapdroid.pomtom.designsystem.components.ProgressMark
import com.kapdroid.pomtom.designsystem.components.RipeningColors
import com.kapdroid.pomtom.designsystem.components.SkyScene
import com.kapdroid.pomtom.designsystem.components.fadeIntoPage
import com.kapdroid.pomtom.designsystem.components.night
import com.kapdroid.pomtom.designsystem.components.LocalWallpaperPath
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.WithWindowMetrics
import com.kapdroid.pomtom.designsystem.util.softCard
import com.kapdroid.pomtom.domain.entity.Goal
import com.kapdroid.pomtom.timer.presentation.components.ConfettiOverlay
import com.kapdroid.pomtom.timer.presentation.components.stageColors
import com.kapdroid.pomtom.timer.presentation.util.finishLine
import com.kapdroid.pomtom.timer.presentation.util.goalMarks
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CelebrateScreen(
    sessionId: String,
    goalId: String?,
    onStartBreak: () -> Unit,
    onClose: () -> Unit,
    onSetNextGoal: () -> Unit,
    viewModel: CelebrateViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(sessionId, goalId) {
        viewModel.onEvent(CelebrateUiEvent.Bind(sessionId = sessionId, goalId = goalId))
    }
    val sky = PomtomTheme.colors.sky
    val scene = if (sky && LocalWallpaperPath.current == null) night else null
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }

    AuroraBackground(focus = true) {
        WithWindowMetrics { metrics ->
            val look = stageColors(scene.takeUnless { metrics.isLandscape })
            val words: @Composable () -> Unit = {
                Text(
                    text = when {
                        state.goalCompleted -> if (sky) "Goal reached!" else "Goal picked!"
                        sky -> "Moon is up"
                        else -> "Fully ripe!"
                    },
                    modifier = Modifier.semantics { heading() },
                    style = PomtomTheme.typography.display,
                    color = look.top,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (state.isLoading) "" else finishLine(state.goal, state.sessionFocusedMs, state.sessionsCount, state.focusedMs),
                    style = PomtomTheme.typography.titleSans,
                    color = look.top,
                    textAlign = TextAlign.Center,
                )
            }
            val actions: @Composable ColumnScope.() -> Unit = {
                state.goal?.let { GoalCard(it) }
                Spacer(Modifier.height(16.dp))
                ChunkyButton(
                    label = if (state.isLoading) "Take a break" else "Take a ${state.breakMinutes} minute break",
                    onClick = { viewModel.onEvent(CelebrateUiEvent.StartBreak(onStartBreak)) },
                    // The length isn't known for the first moment.
                    enabled = !state.isLoading,
                    inkFill = !sky,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(
                    Modifier
                        .padding(top = 6.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = if (state.goalCompleted) onSetNextGoal else onClose)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (state.goalCompleted) "Choose the next goal" else "Done for now",
                        style = PomtomTheme.typography.bodyEmphasis,
                        color = if (scene != null && !metrics.isLandscape) look.ground else PomtomTheme.colors.ink,
                    )
                }
            }

            if (metrics.isLandscape) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        if (scene != null) SkyScene(scene, Modifier.fillMaxSize().fadeIntoPage())
                        else Box(Modifier.scale(pop.value)) { ProgressMark(1f, metrics.heightDp * 0.6f) }
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).safeDrawingPadding().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        words()
                        Spacer(Modifier.height(18.dp))
                        actions()
                    }
                }
            } else {
                if (scene != null) SkyScene(scene, Modifier.fillMaxSize())
                Column(
                    Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // The buttons stay put; a long goal name or large text scrolls above them.
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = if (scene != null) Arrangement.Top else Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (scene != null) {
                            Spacer(Modifier.height(metrics.heightDp * 0.3f)) // The moon hangs here.
                        } else {
                            Box(Modifier.scale(pop.value)) { ProgressMark(1f, min(260.dp, metrics.heightDp * 0.32f)) }
                            Spacer(Modifier.height(10.dp))
                        }
                        words()
                        Spacer(Modifier.height(16.dp))
                    }
                    actions()
                }
            }
            if (scene == null) ConfettiOverlay(pieceCount = 44, seed = sessionId.hashCode().toLong())
        }
    }
}

@Composable
private fun GoalCard(goal: Goal) {
    val colors = PomtomTheme.colors
    Column(Modifier.fillMaxWidth().softCard().padding(horizontal = 18.dp, vertical = 14.dp), Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            Text(goal.title, Modifier.weight(1f), style = PomtomTheme.typography.bodyEmphasis, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${goal.progress} of ${goal.target}", style = PomtomTheme.typography.bodyEmphasis, color = colors.ink)
        }
        val marks = goalMarks(goal)
        if (marks == null || colors.sky) {
            ProgressBar(goal.percent, if (colors.sky) listOf(colors.violet, colors.ember) else RipeningColors, Modifier.fillMaxWidth().height(10.dp))
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val size = min(26.dp, (maxWidth - 4.dp * (marks.size - 1)) / marks.size)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    marks.forEach { done -> ProgressMark(if (done) 1f else 0f, size, Modifier.alpha(if (done) 1f else 0.4f)) }
                }
            }
        }
    }
}
