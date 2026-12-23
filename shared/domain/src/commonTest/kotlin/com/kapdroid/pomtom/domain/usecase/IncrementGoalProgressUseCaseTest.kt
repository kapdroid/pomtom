package com.kapdroid.pomtom.domain.usecase

import com.kapdroid.pomtom.common.DomainEvent
import com.kapdroid.pomtom.common.EventBus
import com.kapdroid.pomtom.common.ofType
import com.kapdroid.pomtom.domain.entity.GoalAttachMode
import com.kapdroid.pomtom.domain.entity.GoalColor
import com.kapdroid.pomtom.domain.entity.GoalType
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.fakes.FakeClock
import com.kapdroid.pomtom.domain.fakes.FakeGoalsRepository
import com.kapdroid.pomtom.domain.fakes.FakeSessionRepository
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class IncrementGoalProgressUseCaseTest {

    @Test
    fun `MINUTES goal accumulates focused minutes`() = runTest {
        val clock = FakeClock()
        val goals = FakeGoalsRepository().apply {
            create("Deep work", GoalType.MINUTES, 60, GoalAttachMode.NEXT_SESSION, GoalColor.SAGE, clock.nowMs)
        }
        val useCase = IncrementGoalProgressUseCase(goals, FakeSessionRepository(), EventBus(), clock)

        useCase("g1", focusedMs = 25 * 60 * 1000L)
        assertEquals(25, goals.getById("g1")!!.progress)
    }

    @Test
    fun `reaching the target marks goal completed and emits event`() = runTest {
        val clock = FakeClock()
        val bus = EventBus()
        val goals = FakeGoalsRepository().apply {
            create("Pages", GoalType.SESSIONS, 1, GoalAttachMode.NEXT_SESSION, GoalColor.AMBER, clock.nowMs)
        }
        val useCase = IncrementGoalProgressUseCase(goals, FakeSessionRepository(), bus, clock)

        val deferred = async(start = CoroutineStart.UNDISPATCHED) { bus.events.ofType<DomainEvent.GoalCompleted>().first() }
        useCase("g1", focusedMs = 25 * 60 * 1000L)
        val event = deferred.await()

        assertEquals("g1", event.goalId)
        assertNotNull(goals.getById("g1")!!.completedAtMs)
    }

    /** Finishes [minutes] of focus for a new goal, once per entry, each [gapMs] after the last. */
    private suspend fun progressAfter(type: GoalType, minutes: List<Int>, gapMs: Long): Int {
        val clock = FakeClock()
        val goals = FakeGoalsRepository()
        val sessions = FakeSessionRepository()
        val goal = goals.create("Goal", type, 10, GoalAttachMode.NEXT_SESSION, GoalColor.VIOLET, clock.nowMs)
        val useCase = IncrementGoalProgressUseCase(goals, sessions, EventBus(), clock)
        minutes.forEach { m ->
            clock.advance(gapMs)
            val s = sessions.start(m * 60_000L, SessionPhase.FOCUS, 0, false, goal.id, clock.nowMs)
            sessions.complete(s.id, clock.nowMs, m * 60_000L)
            // Work on something else must not count for this goal.
            sessions.complete(sessions.start(600 * 60_000L, SessionPhase.FOCUS, 0, false, "other", clock.nowMs).id, clock.nowMs, 600 * 60_000L)
            useCase(goal.id, m * 60_000L)
        }
        return goals.getById(goal.id)!!.progress
    }

    @Test
    fun `bug - an hours goal adds up short sessions`() = runTest {
        assertEquals(0, progressAfter(GoalType.HOURS, listOf(25, 25), 60_000L))
        assertEquals(1, progressAfter(GoalType.HOURS, listOf(25, 25, 25), 60_000L))
        assertEquals(2, progressAfter(GoalType.HOURS, List(5) { 25 }, 60_000L))
    }

    @Test
    fun `bug - a days goal counts each day once`() = runTest {
        assertEquals(1, progressAfter(GoalType.DAYS, listOf(25, 25, 25), 60_000L))
        assertEquals(3, progressAfter(GoalType.DAYS, listOf(25, 25, 25), 24 * 3_600_000L))
    }
}
