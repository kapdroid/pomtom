package com.kapdroid.pomtom.timer

import kotlinx.coroutines.test.advanceTimeBy
import com.kapdroid.pomtom.domain.entity.GoalAttachMode
import com.kapdroid.pomtom.domain.entity.GoalColor
import com.kapdroid.pomtom.domain.entity.GoalType
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.timer.presentation.SessionNavigation
import com.kapdroid.pomtom.timer.presentation.SessionUiEvent
import com.kapdroid.pomtom.timer.presentation.SessionViewModel
import androidx.lifecycle.viewModelScope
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val MIN = 60_000L

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    private val main = StandardTestDispatcher()
    private val env = TimerTestEnv()

    @BeforeTest fun setUp() = Dispatchers.setMain(main)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    // The view model ticks forever, so it is always cancelled: a failed assertion must fail, not hang.
    private fun session(
        begin: suspend () -> Unit = { env.start() },
        block: suspend TestScope.(SessionViewModel) -> Unit,
    ) = runTest(main) {
        begin()
        val vm = env.sessionViewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        try { block(vm) } finally { vm.viewModelScope.cancel() }
    }

    // --- Behaviour locked in before any change -------------------------------------

    @Test fun `counts down while running`() = session { vm ->
        with(env) { pass(10 * MIN) }
        assertEquals(15 * MIN, vm.uiState.value.remainingMs)
        assertEquals(0.4f, vm.uiState.value.progress, 0.001f)
    }

    @Test fun `pause freezes the time and resume continues it`() = session { vm ->
        with(env) { pass(10 * MIN) }
        vm.onEvent(SessionUiEvent.Pause); runCurrent()
        with(env) { pass(30 * MIN) }
        assertTrue(vm.uiState.value.isPaused)
        assertEquals(15 * MIN, vm.uiState.value.remainingMs)
        vm.onEvent(SessionUiEvent.Resume); runCurrent()
        with(env) { pass(5 * MIN) }
        assertEquals(10 * MIN, vm.uiState.value.remainingMs)
        assertEquals(SessionStatus.RUNNING, env.last.status)
    }

    @Test fun `a finished focus is completed at the planned time and celebrated`() = session { vm ->
        with(env) { pass(25 * MIN - 1_000) }
        assertEquals(SessionStatus.RUNNING, env.last.status)
        with(env) { pass(4_000) }
        assertEquals(SessionStatus.COMPLETED, env.last.status)
        assertEquals(25 * MIN, env.last.actualMs)
        assertEquals(SessionNavigation.Celebrate(env.last.id, null), vm.navigationEvents.value)
    }

    @Test fun `finishing credits the attached goal exactly once`() = session(begin = {
        env.goals.create("Thesis", GoalType.SESSIONS, 4, GoalAttachMode.NEXT_SESSION, GoalColor.AMBER, 0L)
        env.start()
    }) {
        with(env) { pass(26 * MIN); pass(MIN); pass(MIN) }
        assertEquals(1, env.goals.getById(env.last.goalId!!)?.progress)
    }

    @Test fun `stop aborts with the elapsed time and goes back`() = session { vm ->
        assertNull(vm.navigationEvents.value)
        with(env) { pass(7 * MIN) }
        vm.onEvent(SessionUiEvent.Stop); runCurrent()
        assertEquals(SessionStatus.ABORTED, env.last.status)
        assertEquals(7 * MIN, env.last.actualMs)
        assertEquals(SessionNavigation.Back, vm.navigationEvents.value)
    }

    @Test fun `leaving a strict session ends it and says so`() = session { vm ->
        with(env) { pass(7 * MIN) }
        vm.onEvent(SessionUiEvent.Leave); runCurrent()
        assertEquals(SessionStatus.ABORTED, env.last.status)
        assertEquals(SessionNavigation.Left(7 * MIN), vm.navigationEvents.value)
    }

    // --- Bugs -----------------------------------------------------------------------

    @Test fun `bug - skipping a focus starts the break and does not count the focus`() = session { vm ->
        val focus = env.last
        with(env) { pass(3 * MIN) }
        vm.onEvent(SessionUiEvent.Skip); runCurrent()
        assertEquals(SessionStatus.ABORTED, env.sessions.getById(focus.id)?.status)
        assertEquals(SessionPhase.SHORT_BREAK, env.last.phase)
        assertEquals(1, env.last.cycleIndex)
        assertEquals(SessionStatus.RUNNING, env.last.status)
        assertNull(vm.navigationEvents.value)
        // The break itself must also be able to finish on the same screen.
        with(env) { pass(6 * MIN) }
        assertEquals(SessionStatus.COMPLETED, env.last.status)
    }

    @Test fun `bug - tapping skip twice starts one break`() = session { vm ->
        vm.onEvent(SessionUiEvent.Skip)
        vm.onEvent(SessionUiEvent.Skip)
        runCurrent()
        assertEquals(1, env.sessions.items.value.count { it.phase == SessionPhase.SHORT_BREAK })
    }

    @Test fun `bug - skipping a session that just finished starts no break`() = session { vm ->
        env.sessions.latencyMs = 10
        vm.onEvent(SessionUiEvent.Skip)
        advanceTimeBy(5)
        env.sessions.complete(env.last.id, env.clock.nowMs, 25 * MIN)
        advanceTimeBy(100)
        assertEquals(1, env.sessions.items.value.size)
    }

    @Test fun `bug - stop arriving as the session finishes keeps the celebration`() = session { vm ->
        env.sessions.latencyMs = 10
        vm.onEvent(SessionUiEvent.Stop)
        advanceTimeBy(5)
        env.sessions.complete(env.last.id, env.clock.nowMs, 25 * MIN)
        advanceTimeBy(100)
        assertNull(vm.navigationEvents.value)
    }

    @Test fun `bug - time running out during a skip keeps the break on screen`() = session { vm ->
        with(env) { pass(25 * MIN - 1_000) }
        env.sessions.latencyMs = 400
        vm.onEvent(SessionUiEvent.Skip)
        with(env) { pass(5_000) }
        advanceTimeBy(2_000)
        assertEquals(SessionPhase.SHORT_BREAK, env.last.phase)
        assertNull(vm.navigationEvents.value)
    }

    @Test fun `bug - skip and stop together end the session only once`() = session { vm ->
        env.sessions.latencyMs = 10
        vm.onEvent(SessionUiEvent.Stop)
        vm.onEvent(SessionUiEvent.Skip)
        advanceTimeBy(100)
        assertEquals(1, env.sessions.items.value.size)
        assertEquals(SessionNavigation.Back, vm.navigationEvents.value)
    }

    @Test fun `skipping a break goes home`() = session({ env.start(SessionPhase.SHORT_BREAK, 1) }) { vm ->
        vm.onEvent(SessionUiEvent.Skip); runCurrent()
        assertEquals(SessionStatus.COMPLETED, env.last.status)
        assertEquals(SessionNavigation.Back, vm.navigationEvents.value)
    }

    @Test fun `bug - a finished break goes home instead of starting focus unattended`() = session({ env.start(SessionPhase.SHORT_BREAK, 1) }) { vm ->
        with(env) { pass(5 * MIN) }
        assertEquals(SessionStatus.COMPLETED, env.last.status)
        assertEquals(SessionPhase.SHORT_BREAK, env.last.phase)
        assertEquals(SessionNavigation.Back, vm.navigationEvents.value)
    }

    @Test fun `bug - the round starts again after the long break`() = session({ env.start(SessionPhase.FOCUS, 10) }) { vm ->
        assertEquals(2, vm.uiState.value.round)
    }
}
