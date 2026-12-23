package com.kapdroid.pomtom.timer

import com.kapdroid.pomtom.domain.entity.GoalColor
import com.kapdroid.pomtom.domain.entity.GoalAttachMode
import com.kapdroid.pomtom.domain.entity.GoalType
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.domain.usecase.ObserveActiveSessionUseCase
import com.kapdroid.pomtom.domain.usecase.PauseFocusSessionUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val MIN = 60_000L

@OptIn(ExperimentalCoroutinesApi::class)
class SessionFinisherTest {
    private val env = TimerTestEnv()

    private fun TestScope.pass(ms: Long) { env.clock.advance(ms); advanceTimeBy(5_000) }

    private fun finisher(block: suspend TestScope.() -> Unit) = runTest {
        env.start()
        SessionFinisher(ObserveActiveSessionUseCase(env.sessions), env.complete, env.clock, backgroundScope).start()
        block()
    }

    @Test fun `bug - a session ends on time with no screen open`() = finisher {
        pass(24 * MIN)
        assertEquals(SessionStatus.RUNNING, env.last.status)
        pass(2 * MIN)
        assertEquals(SessionStatus.COMPLETED, env.last.status)
        assertEquals(25 * MIN, env.last.actualMs)
    }

    @Test fun `bug - a session ended without a screen still credits its goal`() {
        runTest { env.goals.create("Thesis", GoalType.SESSIONS, 4, GoalAttachMode.NEXT_SESSION, GoalColor.AMBER, 0L) }
        env.goals.latencyMs = 10
        finisher {
            pass(26 * MIN)
            assertEquals(1, env.goals.getById("g1")?.progress)
        }
    }

    @Test fun `the open screen gets to finish first`() = finisher {
        env.clock.advance(25 * MIN)
        advanceTimeBy(2_900)
        assertEquals(SessionStatus.RUNNING, env.last.status)
    }

    @Test fun `a paused session is left alone`() = finisher {
        PauseFocusSessionUseCase(env.sessions, env.clock)(env.last.id, MIN)
        pass(60 * MIN)
        assertEquals(SessionStatus.PAUSED, env.last.status)
    }
}
