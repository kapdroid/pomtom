package com.kapdroid.pomtom.timer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kapdroid.pomtom.common.Clock
import com.kapdroid.pomtom.domain.entity.CompanionType
import com.kapdroid.pomtom.domain.entity.FocusSession
import com.kapdroid.pomtom.domain.entity.Goal
import com.kapdroid.pomtom.domain.entity.SessionConfig
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.domain.repository.GoalsRepository
import com.kapdroid.pomtom.domain.repository.SettingsRepository
import com.kapdroid.pomtom.domain.usecase.AbortFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.CompleteFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.ObserveActiveSessionUseCase
import com.kapdroid.pomtom.domain.usecase.PauseFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.ResumeFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.StartFocusSessionUseCase
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SessionUiState(
    val session: FocusSession? = null,
    val attachedGoal: Goal? = null,
    val sessionConfig: SessionConfig = SessionConfig(),
    val nowMs: Long = 0L,
    val isLoading: Boolean = true,
    val ambient: AmbientStatus = AmbientStatus.Idle,
    val companion: CompanionType = CompanionType.Default,
) {
    val remainingMs: Long get() = session?.let {
        when (it.status) {
            SessionStatus.RUNNING -> (it.plannedMs - (it.actualMs + (nowMs - it.resumedAtMs).coerceAtLeast(0L))).coerceAtLeast(0L)
            SessionStatus.PAUSED -> (it.plannedMs - it.actualMs).coerceAtLeast(0L)
            else -> 0L
        }
    } ?: 0L

    val elapsedMs: Long get() = session?.let {
        when (it.status) {
            SessionStatus.RUNNING -> it.actualMs + (nowMs - it.resumedAtMs).coerceAtLeast(0L)
            else -> it.actualMs
        }
    } ?: 0L

    val progress: Float get() = session?.let {
        if (it.plannedMs <= 0) 0f else (elapsedMs.toFloat() / it.plannedMs.toFloat()).coerceIn(0f, 1f)
    } ?: 0f

    /** 1-based position of this focus, or of the one before this break, in the run up to a long break. */
    val round: Int get() = ((session?.cycleIndex ?: 0) / 2) % sessionConfig.cyclesBeforeLong + 1

    val isPaused: Boolean get() = session?.status == SessionStatus.PAUSED
    val isRunning: Boolean get() = session?.status == SessionStatus.RUNNING
}

sealed interface SessionUiEvent {
    data object Pause : SessionUiEvent
    data object Resume : SessionUiEvent
    data object Stop : SessionUiEvent
    /** The app was left during a strict session. */
    data object Leave : SessionUiEvent
    data object Skip : SessionUiEvent
}

sealed interface SessionNavigation {
    data object Back : SessionNavigation
    /** Back, after a strict session ended because the app was left. */
    data class Left(val focusedMs: Long) : SessionNavigation
    data class Celebrate(val sessionId: String, val goalId: String?) : SessionNavigation
}

class SessionViewModel(
    private val observeActiveSession: ObserveActiveSessionUseCase,
    private val pauseSession: PauseFocusSessionUseCase,
    private val resumeSession: ResumeFocusSessionUseCase,
    private val completeSession: CompleteFocusSessionUseCase,
    private val abortSession: AbortFocusSessionUseCase,
    private val startSession: StartFocusSessionUseCase,
    private val settingsRepository: SettingsRepository,
    private val goalsRepository: GoalsRepository,
    private val ticker: SessionTickerService,
    private val clock: Clock,
    private val ambientStatus: Flow<AmbientStatus>,
) : ViewModel() {

    private val nowMs = MutableStateFlow(clock.nowMs())
    private val navigation = MutableStateFlow<SessionNavigation?>(null)
    private var completedId: String? = null
    /** The session Stop or Skip is already ending; a second tap must not act on it too. */
    private var endingId: String? = null

    init {
        viewModelScope.launch {
            ticker.ticks().collect { nowMs.value = it }
        }
        // Completion-trigger loop — combine the session and the tick so this
        // re-evaluates on every ticker emission (~250ms), not only when the
        // session row in the DB changes. The previous version only checked
        // inside `observeActiveSession.collect`, which fires once at start
        // and then never again until pause/complete updates the row — so the
        // timer would visually reach 00:00 but `finishSession()` would never
        // run (no SessionCompleted event, no chime, no celebrate screen,
        // strict mode stays locked).
        viewModelScope.launch {
            combine(observeActiveSession(), nowMs) { session, now -> session to now }
                .collect { (session, now) ->
                    if (session != null && session.status == SessionStatus.RUNNING && session.id != completedId) {
                        val elapsed = ticker.computeElapsedMs(session, now)
                        if (elapsed >= session.plannedMs) {
                            Napier.d { "PomtomCompletion: triggering finishSession (elapsed=$elapsed planned=${session.plannedMs} phase=${session.phase})" }
                            completedId = session.id
                            finishSession(session, elapsed.coerceAtMost(session.plannedMs))
                        }
                    }
                }
        }
    }

    val uiState: StateFlow<SessionUiState> =
        combine(
            observeActiveSession(),
            settingsRepository.observe(),
            goalsRepository.observeAll(),
            nowMs,
            ambientStatus,
        ) { session, settings, goals, time, ambient ->
            val goal = session?.goalId?.let { id -> goals.firstOrNull { it.id == id } }
            SessionUiState(
                session = session,
                attachedGoal = goal,
                sessionConfig = settings.sessionConfig,
                nowMs = time,
                isLoading = false,
                ambient = ambient,
                companion = settings.companion,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SessionUiState(),
        )

    val navigationEvents: StateFlow<SessionNavigation?> = navigation
    fun consumeNavigation() { navigation.value = null }

    fun onEvent(event: SessionUiEvent) {
        val state = uiState.value
        val session = state.session ?: return
        when (event) {
            SessionUiEvent.Pause -> if (session.status == SessionStatus.RUNNING) {
                viewModelScope.launch {
                    pauseSession(session.id, state.elapsedMs)
                }
            }
            SessionUiEvent.Resume -> if (session.status == SessionStatus.PAUSED) {
                viewModelScope.launch { resumeSession(session.id) }
            }
            SessionUiEvent.Stop, SessionUiEvent.Leave -> if (session.id != endingId) {
                endingId = session.id
                viewModelScope.launch {
                    val stopped = abortSession(session.id, state.elapsedMs)
                    // If it finished first, its celebration is already on the way.
                    if (stopped.status == SessionStatus.ABORTED) {
                        navigation.value = if (event is SessionUiEvent.Leave) SessionNavigation.Left(stopped.actualMs) else SessionNavigation.Back
                    }
                }
            }
            SessionUiEvent.Skip -> if (session.id != endingId) {
                endingId = session.id
                viewModelScope.launch {
                    if (session.phase == SessionPhase.FOCUS) {
                        // A skipped focus was not finished, so it earns no goal progress.
                        val stopped = abortSession(session.id, state.elapsedMs)
                        if (stopped.status != SessionStatus.ABORTED) return@launch // it finished first
                        val next = session.cycleIndex + 1
                        startSession(phase = state.sessionConfig.phaseAt(next), cycleIndex = next)
                    } else {
                        completeSession(session.id, state.elapsedMs)
                        navigation.value = SessionNavigation.Back
                    }
                }
            }
        }
    }

    private suspend fun finishSession(session: FocusSession, actualMs: Long) {
        Napier.d { "PomtomCompletion: finishSession invoked for ${session.id} actualMs=$actualMs phase=${session.phase}" }
        val finished = completeSession(session.id, actualMs)
        if (session.phase == SessionPhase.FOCUS) {
            // Stop or Skip ended it first, and decides where to go.
            if (finished.status != SessionStatus.COMPLETED) return
            Napier.d { "PomtomCompletion: navigating to Celebrate(${session.id})" }
            navigation.value = SessionNavigation.Celebrate(session.id, session.goalId)
        } else {
            // Home offers the next focus: starting it here would run it with nobody watching.
            navigation.value = SessionNavigation.Back
        }
    }
}
