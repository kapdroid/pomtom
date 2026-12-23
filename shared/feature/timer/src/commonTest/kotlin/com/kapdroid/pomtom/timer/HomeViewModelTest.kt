package com.kapdroid.pomtom.timer

import androidx.lifecycle.viewModelScope
import com.kapdroid.pomtom.domain.entity.SessionConfig
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.repository.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import com.kapdroid.pomtom.timer.presentation.HomeNavigation
import com.kapdroid.pomtom.timer.presentation.HomeUiEvent
import com.kapdroid.pomtom.timer.presentation.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

private const val MIN = 60_000L
private const val DAY = 24 * 60 * MIN

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val main = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(main)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun home(env: TimerTestEnv, settings: SettingsRepository = env.settings, block: suspend TestScope.(HomeViewModel) -> Unit) = runTest(main) {
        val vm = env.homeViewModel(settings)
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        try { block(vm) } finally { vm.viewModelScope.cancel() }
    }

    @Test fun `choosing a duration then beginning uses that duration`() = TimerTestEnv().let { env ->
        home(env) { vm ->
            vm.onEvent(HomeUiEvent.SelectDuration(45.minutes))
            vm.onEvent(HomeUiEvent.BeginFocus)
            runCurrent()
            assertEquals(45 * MIN, env.last.plannedMs)
            assertEquals(45.minutes, env.settings.current().sessionConfig.focus)
        }
    }

    @Test fun `strict mode on opens the strict screen`() = TimerTestEnv().let { env ->
        home(env) { vm ->
            vm.onEvent(HomeUiEvent.BeginFocus); runCurrent()
            assertEquals(HomeNavigation.OpenStrict(env.last.id), vm.navigationEvents.value)
        }
    }

    // --- Bugs -----------------------------------------------------------------------

    @Test fun `bug - the saved duration is shown after a restart`() = TimerTestEnv(SessionConfig(focus = 45.minutes)).let { env ->
        home(env) { vm ->
            assertEquals(45.minutes, vm.uiState.value.pendingFocus)
            vm.onEvent(HomeUiEvent.BeginFocus); runCurrent()
            assertEquals(45 * MIN, env.last.plannedMs)
        }
    }

    @Test fun `bug - a custom duration from settings is selectable on home`() = TimerTestEnv(SessionConfig(focus = 60.minutes)).let { env ->
        home(env) { vm ->
            val s = vm.uiState.value
            assertEquals(60.minutes, s.pendingFocus)
            assertTrue(s.pendingFocus in s.durationOptions, "${s.pendingFocus} not in ${s.durationOptions}")
            assertEquals(s.durationOptions.sorted(), s.durationOptions)
        }
    }

    @Test fun `bug - strict mode off opens the normal session screen`() = TimerTestEnv(SessionConfig(strictMode = false)).let { env ->
        home(env) { vm ->
            vm.onEvent(HomeUiEvent.BeginFocus); runCurrent()
            assertEquals(HomeNavigation.OpenSession(env.last.id), vm.navigationEvents.value)
        }
    }

    @Test fun `bug - begin returns to a session that is already running`() = TimerTestEnv(SessionConfig(strictMode = false)).let { env ->
        home(env) { vm ->
            val running = env.start(); runCurrent()
            vm.onEvent(HomeUiEvent.BeginFocus); runCurrent()
            assertEquals(1, env.sessions.items.value.size)
            assertEquals(HomeNavigation.OpenSession(running.id), vm.navigationEvents.value)
        }
    }

    @Test fun `bug - a session left running is reopened when the app starts again`() = TimerTestEnv(SessionConfig(strictMode = false)).let { env ->
        runTest(main) { env.start() }
        home(env) { vm -> assertEquals(HomeNavigation.OpenSession(env.last.id), vm.navigationEvents.value) }
    }

    private suspend fun TimerTestEnv.finished(phase: SessionPhase, index: Int, aborted: Boolean = false) {
        val s = start(phase, index)
        clock.advance(MIN)
        if (aborted) sessions.abort(s.id, clock.nowMs, MIN) else sessions.complete(s.id, clock.nowMs, MIN)
    }

    private fun nextIndex(expected: Int, history: suspend TimerTestEnv.() -> Unit) = TimerTestEnv().let { env ->
        runTest(main) { env.history() }
        home(env) { vm ->
            vm.onEvent(HomeUiEvent.BeginFocus); runCurrent()
            assertEquals(expected, env.last.cycleIndex)
        }
    }

    @Test fun `bug - the cycle continues after a break`() = nextIndex(2) {
        finished(SessionPhase.FOCUS, 0); finished(SessionPhase.SHORT_BREAK, 1)
    }

    @Test fun `bug - the cycle continues when the break is not taken`() = nextIndex(4) { finished(SessionPhase.FOCUS, 2) }

    @Test fun `bug - a broken focus is repeated`() = nextIndex(2) { finished(SessionPhase.FOCUS, 2, aborted = true) }

    @Test fun `bug - the header shows the hour and the real cycle`() = TimerTestEnv().let { env ->
        runTest(main) { env.finished(SessionPhase.FOCUS, 8); env.finished(SessionPhase.SHORT_BREAK, 9) }
        home(env) { vm ->
            assertEquals(22, vm.uiState.value.hour)
            assertEquals(2, vm.uiState.value.cycleNumber)
        }
    }

    @Test fun `home counts the focuses finished today, not breaks, broken ones or yesterday`() = TimerTestEnv().let { env ->
        runTest(main) {
            env.finished(SessionPhase.FOCUS, 0)
            env.clock.advance(DAY)
            env.finished(SessionPhase.FOCUS, 0)
            env.finished(SessionPhase.SHORT_BREAK, 1)
            env.finished(SessionPhase.FOCUS, 2)
            env.finished(SessionPhase.FOCUS, 4, aborted = true)
        }
        home(env) { vm -> assertEquals(2, vm.uiState.value.finishedToday) }
    }

    /** A real settings store takes a moment, which is when a second tap can slip in. */
    private fun TimerTestEnv.slowSettings() = object : SettingsRepository by settings {
        override suspend fun current() = settings.current().also { delay(50) }
        override suspend fun setSessionConfig(config: SessionConfig) { delay(50); settings.setSessionConfig(config) }
    }

    @Test fun `bug - tapping begin twice starts one session`() = TimerTestEnv().let { env ->
        home(env, env.slowSettings()) { vm ->
            vm.onEvent(HomeUiEvent.BeginFocus)
            vm.onEvent(HomeUiEvent.BeginFocus)
            advanceTimeBy(1_000)
            assertEquals(1, env.sessions.items.value.size)
        }
    }

    @Test fun `begin uses a duration that is still being saved`() = TimerTestEnv().let { env ->
        home(env, env.slowSettings()) { vm ->
            vm.onEvent(HomeUiEvent.SelectDuration(45.minutes))
            vm.onEvent(HomeUiEvent.BeginFocus)
            advanceTimeBy(1_000)
            assertEquals(45 * MIN, env.last.plannedMs)
        }
    }

    @Test fun `a new day starts at the first cycle`() = nextIndex(0) {
        finished(SessionPhase.FOCUS, 4); clock.advance(DAY)
    }
}
