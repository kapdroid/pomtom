package com.kapdroid.pomtom.goals.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.designsystem.components.AuroraBackground
import com.kapdroid.pomtom.designsystem.components.ChoicePills
import com.kapdroid.pomtom.designsystem.components.ChunkyButton
import com.kapdroid.pomtom.designsystem.components.ConfirmDialog
import com.kapdroid.pomtom.designsystem.components.PillButton
import com.kapdroid.pomtom.designsystem.components.ProgressBar
import com.kapdroid.pomtom.designsystem.components.ProgressMark
import com.kapdroid.pomtom.designsystem.components.ScreenHeader
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.LocalBarSpace
import com.kapdroid.pomtom.designsystem.util.screenInsets
import com.kapdroid.pomtom.designsystem.util.softCard
import com.kapdroid.pomtom.domain.entity.Goal
import com.kapdroid.pomtom.domain.entity.GoalAttachMode
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GoalsScreen(onCreate: () -> Unit, viewModel: GoalsViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sky = PomtomTheme.colors.sky
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    state.all.firstOrNull { it.id == deleting }?.let { goal ->
        ConfirmDialog(
            title = "Delete ${goal.title}?",
            text = "Its progress is lost. Your sessions stay in History.",
            confirm = "Delete",
            cancel = "Keep it",
            onConfirm = { deleting = null; viewModel.onEvent(GoalsUiEvent.Delete(goal.id)) },
            onCancel = { deleting = null },
        )
    }
    AuroraBackground {
        Box(Modifier.fillMaxSize().then(screenInsets()), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.fillMaxHeight().widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = LocalBarSpace.current + 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") {
                    ScreenHeader("Goals") { PillButton("New goal", onClick = onCreate, icon = Icons.Rounded.Add) }
                }
                if (state.isLoading) return@LazyColumn
                if (state.all.isEmpty()) {
                    item(key = "empty") { NoGoals(onCreate) }
                    return@LazyColumn
                }
                item(key = "filter") {
                    ChoicePills(GoalsFilter.entries, state.filter, GoalsFilter::label, { viewModel.onEvent(GoalsUiEvent.SelectFilter(it)) })
                }
                val (done, active) = state.visible.partition { it.isCompleted }
                val card: @Composable (Goal) -> Unit = { goal ->
                    GoalCard(
                        goal = goal,
                        onToggleAttach = { viewModel.onEvent(GoalsUiEvent.ToggleAttach(goal.id)) },
                        onDelete = { deleting = goal.id },
                    )
                }
                items(active, key = { it.id }) { card(it) }
                if (done.isNotEmpty()) item(key = "done") {
                    Text(
                        if (sky) "Full moons" else "Picked",
                        Modifier.padding(start = 4.dp, top = 8.dp).semantics { heading() },
                        style = PomtomTheme.typography.titleSans,
                        color = PomtomTheme.colors.ink,
                    )
                }
                items(done, key = { it.id }) { card(it) }
                if (state.visible.isEmpty()) item(key = "none") {
                    Text(
                        if (state.filter == GoalsFilter.DONE) "Nothing finished yet. Your first one will show up here." else "Every goal is done. Time for a new one?",
                        Modifier.fillMaxWidth().padding(vertical = 40.dp),
                        style = PomtomTheme.typography.bodyEmphasis,
                        color = PomtomTheme.colors.ink2,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalCard(goal: Goal, onToggleAttach: () -> Unit, onDelete: () -> Unit) {
    val colors = PomtomTheme.colors
    val fill = goal.color.gradient()
    Column(Modifier.fillMaxWidth().softCard().padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 6.dp)) {
        Row(Modifier.padding(end = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) { ProgressMark(goal.percent, if (colors.sky) 46.dp else 60.dp) }
            Column(Modifier.weight(1f)) {
                Text(goal.title, style = PomtomTheme.typography.titleSans, color = colors.ink)
                Text("${goal.progress} of ${goal.target} ${goal.type.unitLabel()}", style = PomtomTheme.typography.label, color = colors.ink3)
                Spacer(Modifier.height(8.dp))
                ProgressBar(goal.percent, listOf(fill.start, fill.end), Modifier.fillMaxWidth().height(9.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            if (goal.isCompleted) {
                Row(Modifier.padding(start = 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.sage)
                    Text("Done", style = PomtomTheme.typography.label, color = colors.ink2)
                }
            } else {
                AttachChip(goal.attachMode == GoalAttachMode.NEXT_SESSION, onToggleAttach)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${goal.title}", tint = colors.ink3)
            }
        }
    }
}

/** Whether the next focus counts toward this goal. */
@Composable
private fun AttachChip(attached: Boolean, onToggle: () -> Unit) {
    val colors = PomtomTheme.colors
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (attached) colors.ink else colors.surface2)
            .toggleable(attached, role = Role.Switch, onValueChange = { onToggle() })
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val content = if (attached) colors.surface else colors.ink
        if (attached) Icon(Icons.Rounded.Check, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        Text(if (attached) "Up next" else "Focus on this next", style = PomtomTheme.typography.label, color = content)
    }
}

@Composable
private fun NoGoals(onCreate: () -> Unit) {
    val colors = PomtomTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(top = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProgressMark(if (colors.sky) 0.25f else 0f, if (colors.sky) 110.dp else 170.dp)
        Text("Plant your first goal".takeUnless { colors.sky } ?: "Start your first moon", style = PomtomTheme.typography.title, color = colors.ink, textAlign = TextAlign.Center)
        Text(
            if (colors.sky) "Every focus fills it a little, until it's full." else "Every focus ripens it a little, until it's ready to pick.",
            style = PomtomTheme.typography.bodyEmphasis,
            color = colors.ink2,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        ChunkyButton("Add a goal", onClick = onCreate, icon = Icons.Rounded.Add)
    }
}
