package com.kapdroid.pomtom.timer

import com.kapdroid.pomtom.domain.entity.GoalAttachMode
import com.kapdroid.pomtom.domain.entity.GoalColor
import com.kapdroid.pomtom.domain.entity.GoalType
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.timer.presentation.CelebrateUiEvent
import com.kapdroid.pomtom.timer.presentation.CelebrateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CelebrateViewModelTest {
    private val main = StandardTestDispatcher()
    private val env = TimerTestEnv()

    @BeforeTest fun setUp() = Dispatchers.setMain(main)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private suspend fun TestScope.finishFocus(index: Int = 0): CelebrateViewModel {
        val s = env.start(SessionPhase.FOCUS, index)
        env.complete(s.id, 25 * 60_000L)
        return env.celebrateViewModel().also {
            it.onEvent(CelebrateUiEvent.Bind(s.id, s.goalId)); runCurrent()
        }
    }

    @Test fun `bug - the goal is only complete when its target is reached`() = runTest(main) {
        env.goals.create("Thesis", GoalType.SESSIONS, 2, GoalAttachMode.NEXT_SESSION, GoalColor.AMBER, 0L)
        assertFalse(finishFocus().uiState.value.goalCompleted)
        assertTrue(finishFocus().uiState.value.goalCompleted)
    }

    @Test fun `bug - a finished focus can start its break`() = runTest(main) {
        val vm = finishFocus()
        assertEquals(5, vm.uiState.value.breakMinutes)
        var opened = 0
        // A double tap must not start two breaks.
        repeat(2) { vm.onEvent(CelebrateUiEvent.StartBreak { opened++ }) }
        runCurrent()
        assertEquals(1, opened)
        assertEquals(SessionPhase.SHORT_BREAK, env.last.phase)
        assertEquals(1, env.last.cycleIndex)
        assertTrue(env.last.isActive)
    }

    @Test fun `bug - the fourth focus earns the long break`() = runTest(main) {
        val vm = finishFocus(index = 6)
        assertEquals(20, vm.uiState.value.breakMinutes)
        vm.onEvent(CelebrateUiEvent.StartBreak {}); runCurrent()
        assertEquals(SessionPhase.LONG_BREAK, env.last.phase)
    }
}
