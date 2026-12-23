package com.kapdroid.pomtom.timer

import com.kapdroid.pomtom.domain.entity.Goal
import com.kapdroid.pomtom.domain.entity.GoalAttachMode
import com.kapdroid.pomtom.domain.entity.GoalColor
import com.kapdroid.pomtom.domain.entity.GoalType
import com.kapdroid.pomtom.domain.entity.SessionPhase.FOCUS
import com.kapdroid.pomtom.domain.entity.SessionPhase.LONG_BREAK
import com.kapdroid.pomtom.domain.entity.SessionPhase.SHORT_BREAK
import com.kapdroid.pomtom.timer.presentation.components.RULER_MINUTES
import com.kapdroid.pomtom.timer.presentation.components.nearestRulerIndex
import com.kapdroid.pomtom.timer.presentation.util.finishLine
import com.kapdroid.pomtom.timer.presentation.util.goalMarks
import com.kapdroid.pomtom.timer.presentation.util.greeting
import com.kapdroid.pomtom.timer.presentation.util.leftLine
import com.kapdroid.pomtom.timer.presentation.util.sessionHeadline
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SceneCopyTest {
    @Test fun `the headline follows the tomato`() {
        assertEquals("Just planted", sessionHeadline(FOCUS, 0f, paused = false, sky = false))
        assertEquals("Growing", sessionHeadline(FOCUS, 0.3f, paused = false, sky = false))
        assertEquals("Turning orange", sessionHeadline(FOCUS, 0.5f, paused = false, sky = false))
        assertEquals("Almost ripe", sessionHeadline(FOCUS, 0.8f, paused = false, sky = false))
    }

    @Test fun `the headline follows the sun`() {
        assertEquals("Sun is up", sessionHeadline(FOCUS, 0f, paused = false, sky = true))
        assertEquals("Golden hour", sessionHeadline(FOCUS, 0.3f, paused = false, sky = true))
        assertEquals("Sun is setting", sessionHeadline(FOCUS, 0.5f, paused = false, sky = true))
        assertEquals("Almost night", sessionHeadline(FOCUS, 0.8f, paused = false, sky = true))
    }

    @Test fun `over a wallpaper the headline follows the filling moon`() {
        val said = listOf(0f, 0.3f, 0.5f, 0.8f).map { sessionHeadline(FOCUS, it, paused = false, sky = true, moon = true) }
        assertEquals(listOf("Moonrise", "Moon is growing", "Half moon", "Almost full"), said)
    }

    @Test fun `what was left behind is named`() {
        assertEquals("You left the app after 7 minutes, so strict mode ended this focus.", leftLine(7 * 60_000L))
        assertEquals("You left the app, so strict mode ended this focus.", leftLine(20_000L))
    }

    @Test fun `pause and breaks win over progress`() {
        assertEquals("Paused", sessionHeadline(FOCUS, 0.8f, paused = true, sky = false))
        assertEquals("Paused", sessionHeadline(SHORT_BREAK, 0.1f, paused = true, sky = true))
        assertEquals("Break time", sessionHeadline(SHORT_BREAK, 0.8f, paused = false, sky = false))
        assertEquals("Long break", sessionHeadline(LONG_BREAK, 0.8f, paused = false, sky = true))
    }

    @Test fun `the greeting fits the hour`() {
        val byHour = (0..23).groupBy(::greeting)
        assertEquals((5..11).toList(), byHour["Good morning"])
        assertEquals((12..16).toList(), byHour["Good afternoon"])
        assertEquals((17..23).toList() , byHour["Good evening"])
        assertEquals((0..4).toList(), byHour["Up late?"])
    }

    private fun goal(type: GoalType, target: Int, progress: Int) =
        Goal("g", "Thesis", type, target, progress, GoalAttachMode.NEXT_SESSION, GoalColor.AMBER, 0L, null)

    @Test fun `a short sessions goal is shown as one mark per session`() {
        assertEquals(List(5) { true } + List(5) { false }, goalMarks(goal(GoalType.SESSIONS, 10, 5)))
        assertEquals(List(3) { true }, goalMarks(goal(GoalType.SESSIONS, 3, 7)))
    }

    @Test fun `other goals use a bar`() {
        assertNull(goalMarks(goal(GoalType.SESSIONS, 11, 5)))
        assertNull(goalMarks(goal(GoalType.MINUTES, 10, 5)))
        assertNull(goalMarks(goal(GoalType.SESSIONS, 0, 0)))
    }

    @Test fun `the finish line says what was done`() {
        val min = 60_000L
        val thesis = goal(GoalType.SESSIONS, 10, 5)
        assertEquals("25 minutes on Thesis", finishLine(thesis, 25 * min, 5, 125 * min))
        assertEquals("1 minute of focus", finishLine(null, 1 * min, 0, 0))
        assertEquals("1h 30m of focus", finishLine(null, 90 * min, 0, 0))
        assertEquals("Focus finished", finishLine(null, 20_000, 0, 0))
        val done = thesis.copy(progress = 10, completedAtMs = 1L)
        assertEquals("10 sessions and 4h 10m on Thesis", finishLine(done, 25 * min, 10, 250 * min))
        assertEquals("1 session and 25 minutes on Thesis", finishLine(done, 25 * min, 1, 25 * min))
    }

    @Test fun `the ruler offers whole minutes the timer accepts`() {
        assertTrue(RULER_MINUTES.first() >= 1 && RULER_MINUTES.last() <= 180)
        listOf(15, 25, 45, 60, 90).forEach { assertEquals(it, RULER_MINUTES.elementAt(nearestRulerIndex(it))) }
        assertEquals(0, nearestRulerIndex(1))
        assertEquals(RULER_MINUTES.count() - 1, nearestRulerIndex(500))
    }
}
