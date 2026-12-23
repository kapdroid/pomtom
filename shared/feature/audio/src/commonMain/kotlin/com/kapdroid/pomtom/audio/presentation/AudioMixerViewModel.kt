package com.kapdroid.pomtom.audio.presentation

import com.kapdroid.pomtom.audio.focus.FocusAudioController
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kapdroid.pomtom.audio.AudioEngine
import com.kapdroid.pomtom.audio.AudioSource
import com.kapdroid.pomtom.audio.TrackState
import com.kapdroid.pomtom.domain.entity.AudioSourceKind
import com.kapdroid.pomtom.domain.entity.AudioTrack
import com.kapdroid.pomtom.domain.repository.AudioLibraryRepository
import com.kapdroid.pomtom.domain.repository.SettingsRepository
import com.kapdroid.pomtom.domain.usecase.ImportCustomAudioUseCase
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AudioMixerUiState(
    val isLoading: Boolean = true,
    val tracks: List<TrackRow> = emptyList(),
    val errorMessage: String? = null,
    val isImporting: Boolean = false,
    val focusTrackName: String? = null,
    val volume: Float = 0.6f,
)

data class TrackRow(
    val track: AudioTrack,
    val state: TrackState,
    /** True if this row is the configured focus-session sound. */
    val isFocusAudio: Boolean = false,
)

sealed interface AudioMixerEvent {
    /** Preview a track (single-track invariant: pauses any other preview first). */
    data class ToggleTrack(val trackId: String) : AudioMixerEvent
    /** One volume for every sound. [save] is false while the slider is still being dragged. */
    data class SetVolume(val gain: Float, val save: Boolean) : AudioMixerEvent
    data class DeleteCustom(val trackId: String) : AudioMixerEvent
    /** The sound that plays with a focus. Null means silence. */
    data class SelectFocusAudio(val trackId: String?) : AudioMixerEvent
    data object DismissError : AudioMixerEvent
}

class AudioMixerViewModel(
    private val library: AudioLibraryRepository,
    private val importCustomAudio: ImportCustomAudioUseCase,
    private val engine: AudioEngine,
    private val settingsRepository: SettingsRepository,
    private val focusAudio: FocusAudioController,
) : ViewModel() {

    private val errorMessage = MutableStateFlow<String?>(null)
    private val importing = MutableStateFlow(false)

    /**
     * Track ids the user started playing from this screen ("previews"). Tracks
     * that the [com.kapdroid.pomtom.audio.focus.FocusAudioController] armed for
     * an active session are deliberately excluded — backing out of the mixer
     * must not silence a running focus session.
     */
    private val previewIds = mutableSetOf<String>()

    /** Something here silenced the running session's own sound, which must come back on leaving. */
    private var focusSilenced = false

    val uiState: StateFlow<AudioMixerUiState> = combine(
        library.observeAll(),
        engine.state,
        errorMessage,
        importing,
        settingsRepository.observe(),
    ) { tracks, engineState, error, isImporting, settings ->
        val focusTrackId = settings.focusAudioTrackId
        val rows = tracks
            .sortedBy(AudioTrack::displayName)
            .map { track ->
                TrackRow(
                    track = track,
                    state = engineState[track.id] ?: TrackState(trackId = track.id),
                    isFocusAudio = focusTrackId != null && focusTrackId == track.id,
                )
            }
        AudioMixerUiState(
            isLoading = false,
            tracks = rows,
            errorMessage = error,
            isImporting = isImporting,
            volume = settings.masterVolume,
            focusTrackName = rows.firstOrNull { it.isFocusAudio }?.track?.displayName,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AudioMixerUiState(),
    )

    fun onEvent(event: AudioMixerEvent) {
        when (event) {
            is AudioMixerEvent.ToggleTrack -> toggleTrack(event.trackId)
            is AudioMixerEvent.SetVolume -> setVolume(event.gain, event.save)
            is AudioMixerEvent.DeleteCustom -> deleteCustom(event.trackId)
            is AudioMixerEvent.SelectFocusAudio -> selectFocusAudio(event.trackId)
            AudioMixerEvent.DismissError -> errorMessage.value = null
        }
    }

    private fun selectFocusAudio(trackId: String?) {
        viewModelScope.launch {
            runCatching { settingsRepository.setFocusAudioTrackId(trackId) }
                .onFailure {
                    Napier.w(it) { "Could not update focus audio selection" }
                    errorMessage.value = it.message ?: "Could not save selection"
                }
            // Listening to one sound and choosing another, or silence, ends the listening.
            if (trackId !in previewIds) stopAllPreviews()
        }
    }

    fun onAudioPicked(displayName: String, absolutePath: String) {
        if (importing.value) return
        importing.value = true
        viewModelScope.launch {
            val result = importCustomAudio(sourceUri = absolutePath, displayName = displayName)
            result.onFailureMessage { errorMessage.value = it }
            importing.value = false
        }
    }

    fun onPickerError(message: String?) {
        if (message.isNullOrBlank()) return
        errorMessage.value = message
    }

    private fun toggleTrack(trackId: String) {
        val rows = uiState.value.tracks
        val current = rows.firstOrNull { it.track.id == trackId } ?: return
        viewModelScope.launch {
            if (!current.state.isLoaded) {
                val source = current.track.toAudioSource()
                val loaded = engine.loadTrack(trackId, source)
                if (loaded.isFailure) {
                    errorMessage.value = loaded.exceptionOrNull()?.message ?: "Could not load track"
                    return@launch
                }
            }
            if (current.state.isPlaying) {
                engine.pause(trackId)
                previewIds.remove(trackId)
                focusSilenced = true // it may have been the session's own sound
            } else {
                engine.setVolume(trackId, settingsRepository.current().masterVolume)
                // The engine plays one sound at a time, so this also silences the running session's.
                previewIds.clear()
                previewIds.add(trackId)
                focusSilenced = true
                engine.play(trackId)
            }
        }
    }

    /**
     * Pause anything the user previewed in this screen. Called from the
     * screen's `onDispose` so previews don't leak past navigation. Does not
     * touch the focus-session track armed by [FocusAudioController].
     */
    fun stopAllPreviews() {
        if (previewIds.isEmpty() && !focusSilenced) return
        focusSilenced = false
        focusAudio.restore(previewIds.toSet())
        previewIds.clear()
    }

    private fun setVolume(gain: Float, save: Boolean) {
        engine.state.value.keys.forEach { engine.setVolume(it, gain) }
        if (save) viewModelScope.launch { settingsRepository.setMasterVolume(gain) }
    }

    private fun deleteCustom(trackId: String) {
        engine.unload(trackId)
        previewIds.remove(trackId)
        viewModelScope.launch {
            // Clear the focus selection first if it pointed at this track,
            // so the controller doesn't try to load a track that no longer exists.
            if (settingsRepository.current().focusAudioTrackId == trackId) {
                runCatching { settingsRepository.setFocusAudioTrackId(null) }
            }
            runCatching { library.deleteCustom(trackId) }
                .onFailure {
                    Napier.w(it) { "Could not delete custom track $trackId" }
                    errorMessage.value = it.message
                }
        }
    }
}

private fun AudioTrack.toAudioSource(): AudioSource = when (source) {
    AudioSourceKind.BUNDLED -> AudioSource.Bundled(
        resourcePath = resourcePath ?: error("bundled track missing resourcePath"),
    )
    AudioSourceKind.CUSTOM -> AudioSource.Local(
        filePath = localPath ?: error("custom track missing localPath"),
    )
}

private inline fun <T> com.kapdroid.pomtom.common.Result<T>.onFailureMessage(block: (String) -> Unit) {
    if (this is com.kapdroid.pomtom.common.Result.Failure) {
        block(error.message ?: "Something went wrong")
    }
}
