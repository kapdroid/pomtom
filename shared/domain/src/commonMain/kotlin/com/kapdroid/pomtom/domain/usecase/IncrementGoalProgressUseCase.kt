package com.kapdroid.pomtom.domain.usecase

import com.kapdroid.pomtom.common.Clock
import com.kapdroid.pomtom.common.DomainEvent
import com.kapdroid.pomtom.common.EventBus
import com.kapdroid.pomtom.domain.entity.Goal
import com.kapdroid.pomtom.domain.entity.GoalType
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.domain.repository.GoalsRepository
import com.kapdroid.pomtom.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Instant
import kotlinx.datetime.toLocalDateTime

class IncrementGoalProgressUseCase(
    private val goals: GoalsRepository,
    private val sessions: SessionRepository,
    private val eventBus: EventBus,
    private val clock: Clock,
) {
    suspend operator fun invoke(goalId: String, focusedMs: Long): Goal? {
        val current = goals.getById(goalId) ?: return null
        if (current.isCompleted) return current

        val reached = when (current.type) {
            GoalType.SESSIONS -> current.progress + 1
            GoalType.MINUTES -> current.progress + (focusedMs / 60_000L).toInt()
            // One session is rarely a whole hour, and several can share a day: count from the history.
            GoalType.HOURS -> (finishedFor(current).sumOf { it.actualMs } / 3_600_000L).toInt()
            GoalType.DAYS -> finishedFor(current).distinctBy {
                Instant.fromEpochMilliseconds(it.startedAtMs).toLocalDateTime(clock.timeZone()).date
            }.size
        }
        val next = current.copy(progress = reached.coerceAtLeast(current.progress).coerceAtMost(current.target))
        if (next.progress == current.progress) return current
        goals.update(next)
        eventBus.emit(DomainEvent.GoalProgressed(goalId, next.progress, next.target))

        if (next.progress >= next.target) {
            val now = clock.nowMs()
            goals.markCompleted(goalId, now)
            eventBus.emit(DomainEvent.GoalCompleted(goalId))
            return next.copy(completedAtMs = now)
        }
        return next
    }

    private suspend fun finishedFor(goal: Goal) =
        sessions.observeBetween(goal.createdAtMs, clock.nowMs()).first().filter {
            it.goalId == goal.id && it.phase == SessionPhase.FOCUS && it.status == SessionStatus.COMPLETED
        }
}
