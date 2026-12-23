package com.kapdroid.pomtom.domain.usecase

import com.kapdroid.pomtom.common.EventBus
import com.kapdroid.pomtom.domain.entity.GoalAttachMode.MANUAL
import com.kapdroid.pomtom.domain.entity.GoalAttachMode.NEXT_SESSION
import com.kapdroid.pomtom.domain.entity.GoalType
import com.kapdroid.pomtom.domain.fakes.FakeClock
import com.kapdroid.pomtom.domain.fakes.FakeGoalsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Only one goal can be up next: the next focus counts toward one goal. */
class NextGoalTest {
    private val goals = FakeGoalsRepository()
    private val create = CreateGoalUseCase(goals, EventBus(), FakeClock())
    private suspend fun next() = goals.observeAll().first().filter { it.attachMode == NEXT_SESSION }.map { it.title }

    @Test fun `choosing a goal replaces the one that was up next`() = runTest {
        create("Thesis", GoalType.SESSIONS, 10)
        val guitar = create("Guitar", GoalType.SESSIONS, 10, MANUAL)
        SetGoalAttachModeUseCase(goals)(guitar.id, NEXT_SESSION)
        assertEquals(listOf("Guitar"), next())
        SetGoalAttachModeUseCase(goals)(guitar.id, MANUAL)
        assertEquals(emptyList(), next())
    }

    @Test fun `a new goal that goes next replaces the old one`() = runTest {
        create("Thesis", GoalType.SESSIONS, 10)
        create("Read", GoalType.HOURS, 5)
        assertEquals(listOf("Read"), next())
        create("Later", GoalType.HOURS, 5, MANUAL)
        assertEquals(listOf("Read"), next())
    }
}
