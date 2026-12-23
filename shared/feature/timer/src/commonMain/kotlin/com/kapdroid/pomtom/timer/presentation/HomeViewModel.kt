package com.kapdroid.pomtom.timer.presentation

import kotlinx.coroutines.Job
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kapdroid.pomtom.common.Clock
import com.kapdroid.pomtom.domain.entity.AppSettings
import com.kapdroid.pomtom.domain.entity.FocusSession
import com.kapdroid.pomtom.domain.entity.Goal
import com.kapdroid.pomtom.domain.entity.SessionConfig
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.domain.repository.GoalsRepository
import com.kapdroid.pomtom.domain.repository.SessionRepository
import com.kapdroid.pomtom.domain.repository.SettingsRepository
import com.kapdroid.pomtom.domain.usecase.ObserveActiveSessionUseCase
import com.kapdroid.pomtom.domain.usecase.StartFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.UpdateSessionConfigUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

data class HomeUiState(
    val isLoading: Boolean = true,
    val settings: AppSettings = AppSettings.Defaults,
    val activeSession: FocusSession? = null,
    val attachedGoal: Goal? = null,
    val durationOptions: List<Duration> = listOf(15.minutes, 25.minutes, 45.minutes, 90.minutes),
    val pendingFocus: Duration = 25.minutes,
    /** 0..23, for the greeting. */
    val hour: Int = 12,
    /** Focuses completed since midnight. */
    val finishedToday: Int = 0,
    /** 1-based position of the running (or next) focus within the cycle that ends in a long break. */
    val cycleNumber: Int = 1,
    val ambient: AmbientStatus = AmbientStatus.Idle,
)

sealed interface HomeUiEvent {
    data class SelectDuration(val duration: Duration) : HomeUiEvent
    data object BeginFocus : HomeUiEvent
}

sealed interface HomeNavigation {
    data class OpenSession(val sessionId: String) : HomeNavigation
    data class OpenStrict(val sessionId: String) : HomeNavigation
}

class HomeViewModel(
    private val observeActiveSession: ObserveActiveSessionUseCase,
    private val startFocus: StartFocusSessionUseCase,
    private val updateSessionConfig: UpdateSessionConfigUseCase,
    private val settingsRepository: SettingsRepository,
    private val goalsRepository: GoalsRepository,
    private val sessionRepository: SessionRepository,
    private val clock: Clock,
    private val ambientStatus: Flow<AmbientStatus>,
) : ViewModel() {

    /** A tap on the duration picker that is not saved yet; the saved setting applies otherwise. */
    private val pendingFocus = MutableStateFlow<Duration?>(null)
    private val navigation = MutableStateFlow<HomeNavigation?>(null)
    private var beginning: Job? = null

    init {
        // A session can outlive the process; take the user straight back to it on launch.
        viewModelScope.launch { observeActiveSession().first()?.let(::open) }
    }

    val uiState: StateFlow<HomeUiState> =
        combine(
            settingsRepository.observe(),
            combine(observeActiveSession(), sessionRepository.observeRecent(limit = 100), ::Pair),
            goalsRepository.observeActive(),
            pendingFocus,
            ambientStatus,
        ) { settings, (session, recent), goals, pending, ambient ->
            val focus = pending ?: settings.sessionConfig.focus
            val cycleIndex = session?.cycleIndex ?: nextFocusCycleIndex(recent.firstOrNull())
            val attached = session?.goalId?.let { id -> goals.firstOrNull { it.id == id } }
                ?: goals.firstOrNull { it.attachMode == com.kapdroid.pomtom.domain.entity.GoalAttachMode.NEXT_SESSION }
            HomeUiState(
                isLoading = false,
                settings = settings,
                activeSession = session,
                attachedGoal = attached,
                // A length picked in Settings (60 min, say) must be visible and selectable here too.
                durationOptions = (HomeUiState().durationOptions + focus).distinct().sorted(),
                pendingFocus = focus,
                hour = Instant.fromEpochMilliseconds(clock.nowMs()).toLocalDateTime(clock.timeZone()).hour,
                finishedToday = recent.count {
                    it.phase == SessionPhase.FOCUS && it.status == SessionStatus.COMPLETED && it.isToday()
                },
                cycleNumber = (cycleIndex / 2) % settings.sessionConfig.cyclesBeforeLong + 1,
                ambient = ambient,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HomeUiState(),
        )

    val navigationEvents: StateFlow<HomeNavigation?> = navigation

    fun consumeNavigation() { navigation.value = null }

    fun onEvent(event: HomeUiEvent) {
        when (event) {
            is HomeUiEvent.SelectDuration -> {
                pendingFocus.value = event.duration
                viewModelScope.launch {
                    val current = settingsRepository.current().sessionConfig
                    if (current.focus != event.duration) {
                        updateSessionConfig(current.copy(focus = event.duration))
                    }
                    pendingFocus.compareAndSet(event.duration, null)
                }
            }
            HomeUiEvent.BeginFocus -> if (beginning?.isActive != true) beginning = viewModelScope.launch {
                observeActiveSession().first()?.let { return@launch open(it) }
                val current = settingsRepository.current().sessionConfig
                val target = pendingFocus.value ?: current.focus
                if (current.focus != target) updateSessionConfig(current.copy(focus = target))
                val last = sessionRepository.observeRecent(limit = 1).first().firstOrNull()
                open(startFocus(phase = SessionPhase.FOCUS, cycleIndex = nextFocusCycleIndex(last)))
            }
        }
    }

    private fun open(session: FocusSession) {
        navigation.value = if (session.strictMode) HomeNavigation.OpenStrict(session.id) else HomeNavigation.OpenSession(session.id)
    }

    /** Focus blocks sit on even indices and breaks on odd ones (see [SessionConfig.phaseAt]). */
    private fun nextFocusCycleIndex(last: FocusSession?): Int = when {
        last == null -> 0
        !last.isToday() -> 0
        last.phase != SessionPhase.FOCUS -> last.cycleIndex + 1
        last.status == SessionStatus.COMPLETED -> last.cycleIndex + 2
        else -> last.cycleIndex
    }

    private fun FocusSession.isToday() =
        Instant.fromEpochMilliseconds(startedAtMs).toLocalDateTime(clock.timeZone()).date == clock.today()
}
