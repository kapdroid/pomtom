package com.kapdroid.pomtom.goals.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.designsystem.components.AuroraBackground
import com.kapdroid.pomtom.designsystem.components.ChoicePills
import com.kapdroid.pomtom.designsystem.components.ErrorStrip
import com.kapdroid.pomtom.designsystem.components.IconPill
import com.kapdroid.pomtom.designsystem.components.PillButton
import com.kapdroid.pomtom.designsystem.components.ProgressMark
import com.kapdroid.pomtom.designsystem.components.RoundButton
import com.kapdroid.pomtom.designsystem.components.ScreenHeader
import com.kapdroid.pomtom.designsystem.components.Toggle
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.softCard
import com.kapdroid.pomtom.domain.entity.GoalColor
import com.kapdroid.pomtom.domain.entity.GoalType
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NewGoalScreen(onBack: () -> Unit, viewModel: NewGoalViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedId) {
        if (state.savedId != null) {
            viewModel.consumeSaved()
            onBack()
        }
    }
    val colors = PomtomTheme.colors
    AuroraBackground {
        // Includes the keyboard, so the field being typed in stays visible.
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            // Sideways with the keyboard open there is only room for the field, so the title scrolls away.
            val short = maxHeight < 300.dp
            val header = @Composable {
                ScreenHeader(
                    "New goal",
                    Modifier.padding(vertical = 14.dp),
                    leading = { IconPill(Icons.Rounded.Close, "Discard goal", onBack) },
                ) {
                    PillButton("Save", onClick = { viewModel.onEvent(NewGoalUiEvent.Save) }, enabled = state.canSave, busy = state.isSaving, solid = true)
                }
            }
            Column(Modifier.fillMaxHeight().widthIn(max = 720.dp).padding(horizontal = 20.dp)) {
                if (!short) header()
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (short) header()
                    ErrorStrip(state.errorMessage) { viewModel.onEvent(NewGoalUiEvent.DismissError) }
                    NameCard(state.title) { viewModel.onEvent(NewGoalUiEvent.TitleChanged(it)) }
                    TargetCard(state.target, state.type) { viewModel.onEvent(NewGoalUiEvent.StepTarget(it)) }
                    ChoicePills(GoalType.entries, state.type, { it.unitLabel().replaceFirstChar(Char::uppercase) }, { viewModel.onEvent(NewGoalUiEvent.TypeSelected(it)) })
                    ColorRow(state.color) { viewModel.onEvent(NewGoalUiEvent.ColorSelected(it)) }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .softCard()
                            .toggleable(state.attachOnSave, role = Role.Switch, onValueChange = { viewModel.onEvent(NewGoalUiEvent.ToggleAttachOnSave) })
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Focus on this next", style = PomtomTheme.typography.bodyEmphasis, color = colors.ink)
                            Text("Sessions you finish count toward it.", style = PomtomTheme.typography.caption, color = colors.ink3)
                        }
                        Toggle(state.attachOnSave)
                    }
                }
            }
        }
    }
}

@Composable
private fun NameCard(value: String, onChange: (String) -> Unit) {
    val colors = PomtomTheme.colors
    val style = PomtomTheme.typography.titleSans.copy(color = colors.ink)
    Row(Modifier.fillMaxWidth().softCard().padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        ProgressMark(if (colors.sky) 0.25f else 0f, if (colors.sky) 44.dp else 60.dp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(colors.accentText),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            decorationBox = { field ->
                Box(Modifier.padding(vertical = 14.dp)) {
                    if (value.isEmpty()) Text("What are you working on?", style = style.copy(color = colors.ink3))
                    field()
                }
            },
            modifier = Modifier.weight(1f).semantics { contentDescription = "Goal name" },
        )
    }
}

@Composable
private fun TargetCard(target: Int, type: GoalType, onStep: (up: Boolean) -> Unit) {
    val colors = PomtomTheme.colors
    Row(Modifier.fillMaxWidth().softCard().padding(horizontal = 18.dp, vertical = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        RoundButton(Icons.Rounded.Remove, "Fewer", { onStep(false) }, fill = colors.surface2, content = colors.ink)
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$target", style = PomtomTheme.typography.timer.copy(fontSize = PomtomTheme.typography.display.fontSize * 1.4f, lineHeight = PomtomTheme.typography.display.lineHeight * 1.4f), color = colors.ink)
            Text(type.unitLabel(), style = PomtomTheme.typography.label, color = colors.ink3)
        }
        RoundButton(Icons.Rounded.Add, "More", { onStep(true) }, fill = colors.surface2, content = colors.ink)
    }
}

@Composable
private fun ColorRow(selected: GoalColor, onSelect: (GoalColor) -> Unit) {
    val colors = PomtomTheme.colors
    Row(Modifier.fillMaxWidth().softCard().padding(horizontal = 14.dp, vertical = 12.dp), Arrangement.SpaceBetween) {
        GoalColor.entries.forEach { color ->
            val fill = color.gradient()
            val on = color == selected
            Box(
                Modifier
                    .size(52.dp)
                    .then(if (on) Modifier.border(3.dp, colors.ink, CircleShape) else Modifier)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(fill.start, fill.end)))
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(color) }
                    .semantics { contentDescription = "${fill.name} colour" },
                contentAlignment = Alignment.Center,
            ) { if (on) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onAccent) }
        }
    }
}
