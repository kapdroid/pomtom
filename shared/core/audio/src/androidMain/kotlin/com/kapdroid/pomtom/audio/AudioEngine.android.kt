package com.kapdroid.pomtom.audio

import android.content.Context
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Compose Resources packages bundled assets under
//   assets/composeResources/{moduleQualifier}/{path}
// The qualifier matches the generated resources package of the consuming app.
private const val COMPOSE_RESOURCES_ASSET_PREFIX =
    "composeResources/pomtom.composeapp.generated.resources"

actual class AudioEngine(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val players = mutableMapOf<String, ExoPlayer>()
    private val _state = MutableStateFlow<Map<String, TrackState>>(emptyMap())
    actual val state: StateFlow<Map<String, TrackState>> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var hasFocus: Boolean = false
    private var focusDelayed: Boolean = false
    private var serviceRunning: Boolean = false

    /** Tracks silenced by a call or another app for a moment. The service stays up, as it can't restart from the background. */
    private val interrupted = mutableSetOf<String>()

    init {
        scope.launch {
            _state
                .map { snapshot -> snapshot.values.any(TrackState::isPlaying) }
                .distinctUntilChanged()
                .collect { anyPlaying -> updateForegroundService(anyPlaying) }
        }
    }

    private val mediaAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    // Separate attributes for one-shot UI sounds (completion chime). Routed to the
    // notification volume channel so the chime is audible even when the user has
    // turned media volume down to zero during their focus block. Sonification is
    // the right content type for a "ding" — short, attention-getting, non-musical.
    private val chimeAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_NOTIFICATION_EVENT)
        .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
        .build()

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> pauseAll()
            // A phone call, say: go quiet, stay in line for the speaker, and pick up again afterwards.
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasFocus = false
                interrupted += _state.value.filterValues { it.isPlaying }.keys
                interrupted.forEach { id ->
                    players[id]?.playWhenReady = false
                    // Still buffering, the player itself would report no change.
                    mergeState(id) { it.copy(isPlaying = false) }
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasFocus = true
                val resume = interrupted.toList()
                interrupted.clear()
                resume.forEach(::begin)
            }
        }
    }

    actual suspend fun loadTrack(trackId: String, source: AudioSource): Result<Unit> = runCatching {
        withContext(Dispatchers.Main) {
            unloadInternal(trackId)
            val player = ExoPlayer.Builder(context)
                .setAudioAttributes(mediaAttributes, /* handleAudioFocus = */ false)
                .setHandleAudioBecomingNoisy(true)
                .build()
                .apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    volume = 0.6f
                    setMediaItem(toMediaItem(source))
                    addListener(playerListener(trackId))
                    prepare()
                }
            players[trackId] = player
            mergeState(trackId) { it.copy(isLoaded = true, errorMessage = null) }
        }
    }.onFailure { throwable ->
        Napier.e(throwable) { "Failed to load track $trackId" }
        mergeState(trackId) {
            it.copy(isLoaded = false, errorMessage = throwable.message ?: "load_failed")
        }
    }

    actual fun setVolume(trackId: String, gain: Float) {
        val clamped = gain.coerceIn(0f, 1f)
        runOnMain {
            players[trackId]?.volume = clamped
            mergeState(trackId) { it.copy(volume = clamped) }
        }
    }

    actual fun play(trackId: String) {
        runOnMain {
            if (trackId !in players) return@runOnMain
            if (!ensureFocus()) {
                silenceOthers(trackId)
                if (focusDelayed) {
                    // Started during a call: wait for the speaker. The service has to start now, as
                    // it can't once the app is in the background.
                    interrupted += trackId
                    updateForegroundService(anyPlaying = true)
                } else {
                    relinquishFocusIfIdle()
                }
                return@runOnMain
            }
            begin(trackId)
        }
    }

    /** Starts a sound once audio focus is held. */
    private fun begin(trackId: String) {
        val player = players[trackId] ?: return
        interrupted -= trackId
        // Count the new sound in before the old one goes: a moment with none stops the service,
        // which can't start again once the app is in the background.
        mergeState(trackId) { it.copy(isPlaying = true, errorMessage = null) }
        silenceOthers(trackId)
        if (player.playbackState == Player.STATE_IDLE) player.prepare() // it failed earlier: try again
        player.playWhenReady = true
    }

    /** One sound at a time, whoever asks: the session or a preview. */
    private fun silenceOthers(trackId: String) {
        players.keys.filter { it != trackId }.forEach { other ->
            interrupted -= other
            players[other]?.playWhenReady = false
            if (_state.value[other]?.isPlaying == true) mergeState(other) { it.copy(isPlaying = false) }
        }
    }

    actual fun pause(trackId: String) {
        runOnMain {
            interrupted -= trackId
            players[trackId]?.playWhenReady = false
            mergeState(trackId) { it.copy(isPlaying = false) }
            relinquishFocusIfIdle()
        }
    }

    actual fun stop(trackId: String) {
        runOnMain {
            interrupted -= trackId
            players[trackId]?.let {
                it.playWhenReady = false
                it.seekTo(0L)
            }
            mergeState(trackId) { it.copy(isPlaying = false) }
            relinquishFocusIfIdle()
        }
    }

    actual fun playAll() {
        runOnMain {
            if (players.isEmpty() || !ensureFocus()) return@runOnMain
            players.forEach { (id, player) ->
                player.playWhenReady = true
                mergeState(id) { it.copy(isPlaying = true, errorMessage = null) }
            }
        }
    }

    actual fun pauseAll() {
        runOnMain {
            interrupted.clear()
            players.forEach { (id, player) ->
                player.playWhenReady = false
                mergeState(id) { it.copy(isPlaying = false) }
            }
            relinquishFocusIfIdle()
        }
    }

    actual fun stopAll() {
        runOnMain {
            interrupted.clear()
            players.forEach { (id, player) ->
                player.playWhenReady = false
                player.seekTo(0L)
                mergeState(id) { it.copy(isPlaying = false) }
            }
            relinquishFocusIfIdle()
        }
    }

    actual fun unload(trackId: String) {
        runOnMain { unloadInternal(trackId) }
    }

    // One-shot playback uses a fresh ExoPlayer per call so it doesn't collide
    // with the long-loop `players` map. We DO NOT request audio focus here —
    // when the ambient AudioEngine is playing, IT already holds AUDIOFOCUS_GAIN
    // and a second same-app focus request can stall this transient player. For
    // a 2s chime, briefly layering over the ambient is the right UX. We use
    // chimeAttributes (USAGE_NOTIFICATION_EVENT) so the chime plays on the
    // notification volume channel — audible even when the user has muted media
    // volume during their focus block. Cleanup is driven by Player.Listener:
    // on STATE_ENDED or any error, the transient releases itself.
    actual fun playOneShot(source: AudioSource, gain: Float) {
        val volume = gain.coerceIn(0f, 1f)
        if (volume == 0f) return
        runOnMain {
            Napier.d { "playOneShot start: ${source.key} @ gain=$volume" }
            val transient = ExoPlayer.Builder(context)
                .setAudioAttributes(chimeAttributes, /* handleAudioFocus = */ false)
                .build()
            transient.repeatMode = Player.REPEAT_MODE_OFF
            transient.volume = volume
            transient.setMediaItem(toMediaItem(source))
            transient.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_ENDED) {
                        Napier.d { "playOneShot ended: ${source.key}" }
                        transient.release()
                    }
                }
                override fun onPlayerError(error: PlaybackException) {
                    Napier.e(error) { "playOneShot error: ${source.key} (${error.errorCodeName})" }
                    transient.release()
                }
            })
            transient.prepare()
            transient.playWhenReady = true
        }
    }

    actual fun release() {
        runOnMain {
            players.keys.toList().forEach { unloadInternal(it) }
            relinquishFocusIfIdle()
            if (serviceRunning) {
                PomtomAudioService.stop(context)
                serviceRunning = false
            }
        }
        scope.cancel()
    }

    private fun updateForegroundService(anyPlaying: Boolean) {
        if (anyPlaying && !serviceRunning) {
            // Refused when the app is in the background. Losing the service is better than crashing.
            serviceRunning = runCatching { PomtomAudioService.start(context) }
                .onFailure { Napier.w(it) { "Audio service could not start" } }
                .isSuccess
        } else if (!anyPlaying && serviceRunning && interrupted.isEmpty()) {
            PomtomAudioService.stop(context)
            serviceRunning = false
        }
    }

    private fun unloadInternal(trackId: String) {
        interrupted -= trackId
        players.remove(trackId)?.release()
        _state.update { current -> current - trackId }
        relinquishFocusIfIdle()
    }

    private fun toMediaItem(source: AudioSource): MediaItem = when (source) {
        // Compose Resources packages bundled assets under
        //   assets/composeResources/{moduleQualifier}/{path}
        // The qualifier comes from the consuming app's namespace.
        is AudioSource.Bundled -> MediaItem.fromUri(
            "asset:///$COMPOSE_RESOURCES_ASSET_PREFIX/${source.resourcePath}",
        )
        is AudioSource.Local -> MediaItem.fromUri(source.filePath)
    }

    private fun mergeState(trackId: String, transform: (TrackState) -> TrackState) {
        _state.update { current ->
            val existing = current[trackId] ?: TrackState(trackId = trackId)
            current + (trackId to transform(existing))
        }
    }

    private fun playerListener(trackId: String): Player.Listener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            Napier.e(error) { "Playback error for $trackId" }
            mergeState(trackId) {
                it.copy(isPlaying = false, errorMessage = "Can’t play this file")
            }
            interrupted -= trackId
            relinquishFocusIfIdle()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            mergeState(trackId) { it.copy(isPlaying = isPlaying) }
        }
    }

    private fun ensureFocus(): Boolean {
        if (hasFocus) return true
        val manager = audioManager ?: return true
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    PlatformAudioAttributes.Builder()
                        .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                        .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(focusListener, mainHandler)
                .build()
                .also { focusRequest = it }
            manager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(
                focusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            )
        }
        hasFocus = granted == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        focusDelayed = granted == AudioManager.AUDIOFOCUS_REQUEST_DELAYED
        return hasFocus
    }

    private fun relinquishFocusIfIdle() {
        if (interrupted.isNotEmpty() || _state.value.values.any { it.isPlaying }) return
        updateForegroundService(anyPlaying = false)
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { manager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            manager.abandonAudioFocus(focusListener)
        }
        hasFocus = false
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }
}
