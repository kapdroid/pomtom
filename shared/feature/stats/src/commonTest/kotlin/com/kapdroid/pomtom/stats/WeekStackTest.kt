package com.kapdroid.pomtom.stats

import com.kapdroid.pomtom.domain.entity.FocusSession
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.domain.repository.DailyFocus
import com.kapdroid.pomtom.stats.presentation.bestDay
import com.kapdroid.pomtom.stats.presentation.dayTitle
import com.kapdroid.pomtom.stats.presentation.ending
import com.kapdroid.pomtom.stats.presentation.moonFill
import com.kapdroid.pomtom.stats.presentation.stackOf
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WeekStackTest {
    @Test fun `one tomato per session, and a number when they no longer fit`() {
        assertEquals(0 to 0, stackOf(0))
        assertEquals(5 to 0, stackOf(5))
        assertEquals(5 to 7, stackOf(12))
    }

    @Test fun `four sessions fill the moon`() {
        assertEquals(listOf(0f, 0.25f, 0.5f, 0.75f, 1f, 1f), listOf(0, 1, 2, 3, 4, 9).map(::moonFill))
    }

    private fun day(date: Int, minutes: Int) = DailyFocus(LocalDate(2026, 12, date), minutes * 60_000L, if (minutes > 0) 1 else 0)

    @Test fun `the best day has the most focus and the later one wins a tie`() {
        assertEquals("Wednesday", bestDay(listOf(day(21, 25), day(22, 0), day(23, 50))))
        assertEquals("Tuesday", bestDay(listOf(day(21, 25), day(22, 25))))
    }

    @Test fun `an empty week has no best day`() = assertNull(bestDay(listOf(day(21, 0), day(22, 0))))

    @Test fun `history names its days`() {
        val today = LocalDate(2027, 1, 1)
        assertEquals("Today", dayTitle(today, today))
        assertEquals("Yesterday", dayTitle(LocalDate(2026, 12, 31), today))
        assertEquals("Wednesday, 30 December", dayTitle(LocalDate(2026, 12, 30), today))
    }

    @Test fun `history says how a session ended`() {
        fun ended(phase: SessionPhase, status: SessionStatus, ms: Long) =
            ending(FocusSession("s", null, 0, 0, ms, 300_000, ms, phase, 0, status, false))
        assertEquals(null, ended(SessionPhase.FOCUS, SessionStatus.COMPLETED, 300_000))
        assertEquals(null, ended(SessionPhase.FOCUS, SessionStatus.COMPLETED, 200_000))
        assertEquals("stopped early", ended(SessionPhase.FOCUS, SessionStatus.ABORTED, 60_000))
        assertEquals("skipped", ended(SessionPhase.SHORT_BREAK, SessionStatus.COMPLETED, 2_000))
        assertEquals(null, ended(SessionPhase.LONG_BREAK, SessionStatus.COMPLETED, 299_800))
    }
}
