package com.kapdroid.pomtom

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.audio.AudioEngine
import com.kapdroid.pomtom.audio.AudioSource
import com.kapdroid.pomtom.audio.focus.FocusAudioController
import com.kapdroid.pomtom.common.DomainEvent
import com.kapdroid.pomtom.common.EventBus
import io.github.aakira.napier.Napier
import com.kapdroid.pomtom.designsystem.components.LocalWallpaperPath
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.settings.presentation.palette
import com.kapdroid.pomtom.designsystem.util.SystemBarIcons
import com.kapdroid.pomtom.domain.repository.SettingsRepository
import com.kapdroid.pomtom.domain.repository.WallpaperRepository
import com.kapdroid.pomtom.navigation.AppNavHost
import com.kapdroid.pomtom.navigation.OnboardingRoute
import com.kapdroid.pomtom.navigation.TimerTabRoute
import com.kapdroid.pomtom.platform.Haptics
import com.kapdroid.pomtom.timer.SessionFinisher
import com.kapdroid.pomtom.timer.SessionNotificationController
import org.koin.compose.KoinContext
import org.koin.compose.koinInject

@Composable
fun App() {
    KoinContext {
        PlatformBootstrap {
            ThemedApp()
        }
    }
}

@Composable
private fun ThemedApp() {
    val settingsRepository: SettingsRepository = koinInject()
    val wallpaperRepository: WallpaperRepository = koinInject()
    val settings by remember(settingsRepository) { settingsRepository.observe() }
        .collectAsStateWithLifecycle(initialValue = com.kapdroid.pomtom.domain.entity.AppSettings.Defaults)

    val focusAudioController: FocusAudioController = koinInject()
    LaunchedEffect(focusAudioController) { focusAudioController.start() }
    val sessionNotifications: SessionNotificationController = koinInject()
    LaunchedEffect(sessionNotifications) { sessionNotifications.start() }
    val sessionFinisher: SessionFinisher = koinInject()
    LaunchedEffect(sessionFinisher) { sessionFinisher.start() }

    val palette = settings.theme.palette(isSystemInDarkTheme())
    val wallpaperPath by produceState<String?>(initialValue = null, settings.wallpaperId, wallpaperRepository) {
        value = settings.wallpaperId?.let { wallpaperRepository.getById(it)?.localPath }
    }
    val startDestination by produceState<Any?>(initialValue = null, settingsRepository) {
        value = if (settingsRepository.current().firstRunComplete) TimerTabRoute else OnboardingRoute
    }
    PomtomTheme(colors = palette) {
        SystemBarIcons(darkStatus = !palette.isDark)
        CompositionLocalProvider(LocalWallpaperPath provides wallpaperPath) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PomtomTheme.colors.bg0),
            ) {
                HapticsBridge()
                startDestination?.let { destination ->
                    AppNavHost(startDestination = destination)
                }
            }
        }
    }
}

// Bridges domain events into user-facing feedback: haptics on every lifecycle
// event, plus a one-shot completion chime when a focus session finishes. Kept
// at the App root so the feedback fires regardless of which screen is on top
// (the user might have already navigated away from Strict by the time the
// completion event lands — the chime should still play). Turning the focus sound
// down doesn't make the chime harder to hear; turning it off silences both.
@Composable
private fun HapticsBridge() {
    val eventBus: EventBus = koinInject()
    val haptics: Haptics = koinInject()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val audioEngine: AudioEngine = koinInject()
    val settingsRepository: SettingsRepository = koinInject()
    LaunchedEffect(eventBus, haptics, audioEngine, settingsRepository) {
        Napier.d { "PomtomBridge: subscribed to event bus" }
        eventBus.events.collect { event ->
            Napier.d { "PomtomBridge: event = $event" }
            when (event) {
                is DomainEvent.SessionCompleted, is DomainEvent.BreakCompleted -> {
                    // Off screen, the "session finished" notification makes the sound instead.
                    if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@collect
                    haptics.success()
                    val volume = settingsRepository.current().masterVolume
                    Napier.d { "PomtomBridge: SessionCompleted -> playOneShot(chime)" }
                    audioEngine.playOneShot(
                        source = AudioSource.Bundled("files/audio/chime.mp3"),
                        gain = if (volume > 0f) 1f else 0f,
                    )
                }
                is DomainEvent.SessionAborted -> haptics.warning()
                is DomainEvent.GoalCompleted -> haptics.success()
                is DomainEvent.SessionStarted -> haptics.tap()
                else -> Unit
            }
        }
    }
}
