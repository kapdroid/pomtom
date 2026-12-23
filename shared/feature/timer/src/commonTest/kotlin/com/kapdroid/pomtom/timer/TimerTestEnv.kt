package com.kapdroid.pomtom.timer

import com.kapdroid.pomtom.common.EventBus
import com.kapdroid.pomtom.domain.entity.SessionConfig
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.AppSettings
import com.kapdroid.pomtom.domain.fakes.FakeClock
import com.kapdroid.pomtom.domain.fakes.FakeGoalsRepository
import com.kapdroid.pomtom.domain.fakes.FakeSessionRepository
import com.kapdroid.pomtom.domain.fakes.FakeSettingsRepository
import com.kapdroid.pomtom.domain.repository.SettingsRepository
import com.kapdroid.pomtom.domain.usecase.AbortFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.CompleteFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.IncrementGoalProgressUseCase
import com.kapdroid.pomtom.domain.usecase.ObserveActiveSessionUseCase
import com.kapdroid.pomtom.domain.usecase.PauseFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.ResumeFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.StartFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.UpdateSessionConfigUseCase
import com.kapdroid.pomtom.timer.presentation.AmbientStatus
import com.kapdroid.pomtom.timer.presentation.CelebrateViewModel
import com.kapdroid.pomtom.timer.presentation.HomeViewModel
import com.kapdroid.pomtom.timer.presentation.SessionTickerService
import com.kapdroid.pomtom.timer.presentation.SessionViewModel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

/** Everything a timer view model needs, wired to in-memory fakes and one controllable clock. */
class TimerTestEnv(config: SessionConfig = SessionConfig()) {
    val clock = FakeClock(initialMs = 1_700_000_000_000L)
    val sessions = FakeSessionRepository()
    val goals = FakeGoalsRepository()
    val settings = FakeSettingsRepository(AppSettings.Defaults.copy(sessionConfig = config))
    val bus = EventBus()
    val start = StartFocusSessionUseCase(sessions, goals, settings, bus, clock)
    val complete = CompleteFocusSessionUseCase(sessions, IncrementGoalProgressUseCase(goals, sessions, bus, clock), bus, clock)

    fun homeViewModel(settings: SettingsRepository = this.settings) = HomeViewModel(
        observeActiveSession = ObserveActiveSessionUseCase(sessions),
        startFocus = start,
        updateSessionConfig = UpdateSessionConfigUseCase(settings),
        settingsRepository = settings,
        goalsRepository = goals,
        sessionRepository = sessions,
        clock = clock,
        ambientStatus = flowOf(AmbientStatus.Idle),
    )

    fun celebrateViewModel() = CelebrateViewModel(goals, sessions, settings, start)

    fun sessionViewModel() = SessionViewModel(
        observeActiveSession = ObserveActiveSessionUseCase(sessions),
        pauseSession = PauseFocusSessionUseCase(sessions, clock),
        resumeSession = ResumeFocusSessionUseCase(sessions, clock),
        completeSession = complete,
        abortSession = AbortFocusSessionUseCase(sessions, bus, clock),
        startSession = start,
        settingsRepository = settings,
        goalsRepository = goals,
        ticker = SessionTickerService(clock),
        clock = clock,
        ambientStatus = flowOf(AmbientStatus.Idle),
    )

    /** Moves the wall clock and lets the 250 ms ticker observe it. */
    fun TestScope.pass(ms: Long) {
        clock.advance(ms)
        advanceTimeBy(300)
        runCurrent()
    }

    val last get() = sessions.items.value.last()
    val focusCount get() = sessions.items.value.count { it.phase == SessionPhase.FOCUS }
}
