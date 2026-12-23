package com.kapdroid.pomtom.domain.usecase

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.joinAll
import com.kapdroid.pomtom.common.EventBus
import com.kapdroid.pomtom.domain.entity.GoalAttachMode
import com.kapdroid.pomtom.domain.entity.GoalColor
import com.kapdroid.pomtom.domain.entity.GoalType
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.domain.fakes.FakeClock
import com.kapdroid.pomtom.domain.fakes.FakeGoalsRepository
import com.kapdroid.pomtom.domain.fakes.FakeSessionRepository
import com.kapdroid.pomtom.domain.fakes.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SessionLifecycleTest {
    private val clock = FakeClock()
    private val sessions = FakeSessionRepository()
    private val goals = FakeGoalsRepository()
    private val bus = EventBus()
    private val start = StartFocusSessionUseCase(sessions, goals, FakeSettingsRepository(), bus, clock)
    private val complete = CompleteFocusSessionUseCase(sessions, IncrementGoalProgressUseCase(goals, sessions, bus, clock), bus, clock)
    private val abort = AbortFocusSessionUseCase(sessions, bus, clock)

    @Test fun `bug - breaks are never strict`() = runTest {
        assertTrue(start(SessionPhase.FOCUS, 0).strictMode)
        assertFalse(start(SessionPhase.SHORT_BREAK, 1).strictMode)
    }

    @Test fun `bug - completing twice credits the goal once`() = runTest {
        val g = goals.create("Read", GoalType.SESSIONS, 4, GoalAttachMode.NEXT_SESSION, GoalColor.SAGE, 0L)
        val s = start()
        complete(s.id, 1_000L); complete(s.id, 1_000L)
        assertEquals(1, goals.getById(g.id)?.progress)
    }

    @Test fun `bug - leaving the app right after finishing does not break the session`() = runTest {
        val s = start()
        complete(s.id, 1_000L); abort(s.id, 900L)
        assertEquals(SessionStatus.COMPLETED, sessions.getById(s.id)?.status)
        assertEquals(1_000L, sessions.getById(s.id)?.actualMs)
    }

    @Test fun `bug - two screens finishing at the same moment credit the goal once`() = runTest {
        goals.create("Pages", GoalType.SESSIONS, 4, GoalAttachMode.NEXT_SESSION, GoalColor.AMBER, 0L)
        val s = sessions.start(60_000L, SessionPhase.FOCUS, 0, false, "g1", clock.nowMs)
        sessions.latencyMs = 10
        listOf(launch { complete(s.id, 60_000L) }, launch { complete(s.id, 60_000L) }).joinAll()
        assertEquals(1, goals.getById("g1")?.progress)
    }

    @Test fun `bug - a session broken at the last moment earns nothing`() = runTest {
        goals.create("Pages", GoalType.SESSIONS, 4, GoalAttachMode.NEXT_SESSION, GoalColor.AMBER, 0L)
        val s = sessions.start(60_000L, SessionPhase.FOCUS, 0, false, "g1", clock.nowMs)
        sessions.latencyMs = 10
        val finishing = launch { complete(s.id, 60_000L) }
        delay(5)
        sessions.abort(s.id, clock.nowMs, 59_000L)
        finishing.join()
        assertEquals(0, goals.getById("g1")?.progress)
    }
}
