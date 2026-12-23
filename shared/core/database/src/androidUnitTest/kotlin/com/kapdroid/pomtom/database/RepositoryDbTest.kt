package com.kapdroid.pomtom.database

import com.kapdroid.pomtom.domain.entity.GoalColor
import com.kapdroid.pomtom.domain.entity.GoalAttachMode
import com.kapdroid.pomtom.domain.entity.GoalType
import com.kapdroid.pomtom.database.repository.GoalsRepositoryImpl
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.kapdroid.pomtom.common.Clock
import com.kapdroid.pomtom.common.UuidIdGenerator
import com.kapdroid.pomtom.database.repository.SessionRepositoryImpl
import com.kapdroid.pomtom.database.repository.StatsRepositoryImpl
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

private const val MIN = 60_000L

class RepositoryDbTest {
    private val clock = object : Clock {
        var now = LocalDateTime(2026, 12, 23, 9, 0).toInstant(TimeZone.UTC)
        override fun nowMs() = now.toEpochMilliseconds()
        override fun nowInstant(): Instant = now
        override fun timeZone() = TimeZone.UTC
        override fun today() = now.toLocalDateTime(TimeZone.UTC).date
    }
    private val db = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        .also { PomtomDatabase.Schema.create(it) }
        .let { PomtomDatabase(it) }
    private val sessions = SessionRepositoryImpl(db, UuidIdGenerator())
    private val stats = StatsRepositoryImpl(db, clock)

    private suspend fun session(
        daysAgo: Int,
        minutes: Long = 25,
        phase: SessionPhase = SessionPhase.FOCUS,
        finish: Boolean = true,
    ) {
        val at = clock.today().minus(daysAgo, DateTimeUnit.DAY).atTime(8, 0).toInstant(TimeZone.UTC).toEpochMilliseconds()
        val s = sessions.start(25 * MIN, phase, 0, false, null, at)
        if (finish) sessions.complete(s.id, at + minutes * MIN, minutes * MIN) else sessions.abort(s.id, at + MIN, MIN)
    }

    // --- Behaviour locked in before any change -------------------------------------

    @Test fun `weekly totals count only completed focus from the last seven days`() = runTest {
        session(0); session(1, 45); session(6, 15)
        session(7, 90)
        session(0, 5, SessionPhase.SHORT_BREAK)
        session(0, finish = false)
        val s = stats.observeSnapshot(7).first()
        assertEquals(85 * MIN, s.totalFocusedMs)
        assertEquals(3, s.sessionCount)
        assertEquals(listOf(15L, 0, 0, 0, 0, 45, 25), s.byDay.map { it.focusedMs / MIN })
    }

    @Test fun `streak counts consecutive days ending today`() = runTest {
        session(0); session(1); session(2); session(4)
        assertEquals(3, stats.observeSnapshot(7).first().streakDays)
    }

    @Test fun `a session round-trips through pause resume and complete`() = runTest {
        val s = sessions.start(25 * MIN, SessionPhase.FOCUS, 2, true, null, clock.nowMs())
        assertEquals(s, sessions.observeActive().first())
        sessions.pause(s.id, clock.nowMs(), 3 * MIN)
        assertEquals(SessionStatus.PAUSED, sessions.getById(s.id)?.status)
        sessions.resume(s.id, clock.nowMs() + MIN)
        assertEquals(clock.nowMs() + MIN, sessions.getById(s.id)?.resumedAtMs)
        sessions.complete(s.id, clock.nowMs(), 25 * MIN)
        assertEquals(null, sessions.observeActive().first())
        assertEquals(SessionStatus.COMPLETED, sessions.getById(s.id)?.status)
    }

    // --- Bugs -----------------------------------------------------------------------

    @Test fun `bug - the streak survives until today's session is done`() = runTest {
        session(1); session(2); session(3)
        assertEquals(3, stats.observeSnapshot(7).first().streakDays)
    }

    @Test fun `bug - a streak can be longer than the visible week`() = runTest {
        repeat(12) { session(it) }
        assertEquals(12, stats.observeSnapshot(7).first().streakDays)
    }

    @Test fun `a missed day ends the streak`() = runTest {
        session(2); session(3)
        assertEquals(0, stats.observeSnapshot(7).first().streakDays)
    }

    @Test fun `bug - a finished session can't be paused resumed or broken afterwards`() = runTest {
        val s = sessions.start(25 * MIN, SessionPhase.FOCUS, 0, true, null, clock.nowMs())
        sessions.complete(s.id, clock.nowMs(), 25 * MIN)
        sessions.pause(s.id, clock.nowMs(), MIN)
        sessions.resume(s.id, clock.nowMs())
        sessions.abort(s.id, clock.nowMs(), MIN)
        val after = sessions.getById(s.id)
        assertEquals(SessionStatus.COMPLETED to 25 * MIN, after?.status to after?.actualMs)
    }

    @Test fun `only the chosen goal stays up next and the others keep their progress`() = runTest {
        val goals = GoalsRepositoryImpl(db, UuidIdGenerator())
        val old = goals.create("Old", GoalType.SESSIONS, 3, GoalAttachMode.NEXT_SESSION, GoalColor.SAGE, 1L)
        val always = goals.create("Always", GoalType.SESSIONS, 3, GoalAttachMode.ALL_SESSIONS, GoalColor.SAGE, 2L)
        val new = goals.create("New", GoalType.SESSIONS, 3, GoalAttachMode.NEXT_SESSION, GoalColor.SAGE, 3L)
        goals.update(old.copy(progress = 2))
        goals.keepOnlyNext(new.id)
        assertEquals(old.copy(progress = 2, attachMode = GoalAttachMode.MANUAL), goals.getById(old.id))
        assertEquals(listOf(always, new), listOf(goals.getById(always.id), goals.getById(new.id)))
    }

    @Test fun `bug - the goal a session gets is the one shown first`() = runTest {
        val goals = GoalsRepositoryImpl(db, UuidIdGenerator())
        goals.create("Old", GoalType.SESSIONS, 3, GoalAttachMode.NEXT_SESSION, GoalColor.SAGE, 1L)
        goals.create("New", GoalType.SESSIONS, 3, GoalAttachMode.NEXT_SESSION, GoalColor.SAGE, 2L)
        assertEquals(goals.observeActive().first().first().title, goals.nextAttachable()?.title)
    }
}
