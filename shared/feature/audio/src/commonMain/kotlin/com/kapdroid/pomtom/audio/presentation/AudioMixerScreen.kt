package com.kapdroid.pomtom.audio.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.audio.presentation.components.SilenceTile
import com.kapdroid.pomtom.audio.presentation.components.TrackTile
import com.kapdroid.pomtom.designsystem.components.AuroraBackground
import com.kapdroid.pomtom.designsystem.components.ChunkyButton
import com.kapdroid.pomtom.designsystem.components.ErrorStrip
import com.kapdroid.pomtom.designsystem.components.PillButton
import com.kapdroid.pomtom.designsystem.components.ScreenHeader
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.softCard
import com.kapdroid.pomtom.domain.entity.AudioSourceKind
import com.kapdroid.pomtom.filepicker.FileKind
import com.kapdroid.pomtom.filepicker.PickerCancelledException
import com.kapdroid.pomtom.filepicker.rememberFilePicker
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AudioMixerScreen(
    onClose: () -> Unit,
    viewModel: AudioMixerViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launcher = rememberFilePicker(kind = FileKind.AUDIO) { result ->
        result.fold(
            onSuccess = { picked -> viewModel.onAudioPicked(displayName = picked.displayName, absolutePath = picked.absolutePath) },
            onFailure = { error ->
                if (error !== PickerCancelledException) viewModel.onPickerError(error.message)
            },
        )
    }

    // Previews are exploratory — never let one leak past navigation. The
    // configured focus track is unaffected (managed by FocusAudioController).
    // Also when the app goes to the background: a preview is for listening while choosing.
    LifecycleStartEffect(viewModel) {
        onStopOrDispose { viewModel.stopAllPreviews() }
    }

    AuroraBackground {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.fillMaxHeight().widthIn(max = 720.dp).padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ScreenHeader("Sounds") {
                    PillButton("Add yours", onClick = { launcher.launch() }, icon = Icons.Rounded.Add, busy = state.isImporting)
                }
                ErrorStrip(state.errorMessage) { viewModel.onEvent(AudioMixerEvent.DismissError) }
                VolumeRow(volume = state.volume, onChange = { gain, save -> viewModel.onEvent(AudioMixerEvent.SetVolume(gain, save)) })
                TrackGrid(state, viewModel, Modifier.weight(1f))
                ChunkyButton(
                    label = state.focusTrackName?.let { "Use $it" } ?: "Focus in silence",
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TrackGrid(state: AudioMixerUiState, viewModel: AudioMixerViewModel, modifier: Modifier) {
    val rows = PomtomTheme.colors.sky
    LazyVerticalGrid(
        columns = GridCells.Adaptive(if (rows) 300.dp else 150.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(if (rows) 10.dp else 4.dp),
        verticalArrangement = Arrangement.spacedBy(if (rows) 8.dp else 4.dp),
    ) {
        // The list keeps its first row in view, so wait for the sounds or it would open scrolled past them.
        if (state.isLoading) return@LazyVerticalGrid
        items(state.tracks, key = { it.track.id }) { row ->
            TrackTile(
                row = row,
                onToggle = { viewModel.onEvent(AudioMixerEvent.ToggleTrack(row.track.id)) },
                onSelect = { viewModel.onEvent(AudioMixerEvent.SelectFocusAudio(row.track.id)) },
                onDelete = if (row.track.source == AudioSourceKind.CUSTOM) {
                    { viewModel.onEvent(AudioMixerEvent.DeleteCustom(row.track.id)) }
                } else null,
            )
        }
        item(key = "silence", span = { GridItemSpan(maxLineSpan) }) {
            SilenceTile(
                picked = state.tracks.none { it.isFocusAudio },
                onSelect = { viewModel.onEvent(AudioMixerEvent.SelectFocusAudio(null)) },
            )
        }
    }
}

@Composable
private fun VolumeRow(volume: Float, onChange: (gain: Float, save: Boolean) -> Unit) {
    val colors = PomtomTheme.colors
    var gain by remember(volume) { mutableFloatStateOf(volume) }
    Row(
        Modifier.fillMaxWidth().softCard().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (gain > 0f) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
            contentDescription = null,
            tint = colors.ink,
        )
        Slider(
            value = gain,
            onValueChange = { gain = it; onChange(it, false) },
            onValueChangeFinished = { onChange(gain, true) },
            modifier = Modifier.weight(1f).semantics { contentDescription = "Sound volume" },
            colors = SliderDefaults.colors(
                thumbColor = colors.amber,
                activeTrackColor = colors.amber,
                inactiveTrackColor = colors.ink3.copy(alpha = 0.25f),
            ),
        )
    }
}
