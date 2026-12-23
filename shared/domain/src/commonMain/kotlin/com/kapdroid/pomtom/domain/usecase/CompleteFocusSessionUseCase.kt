package com.kapdroid.pomtom.domain.usecase

import com.kapdroid.pomtom.domain.entity.SessionStatus
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.NonCancellable
import com.kapdroid.pomtom.common.Clock
import com.kapdroid.pomtom.common.DomainEvent
import com.kapdroid.pomtom.common.EventBus
import com.kapdroid.pomtom.domain.entity.FocusSession
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.repository.SessionRepository

class CompleteFocusSessionUseCase(
    private val sessions: SessionRepository,
    private val incrementGoalProgress: IncrementGoalProgressUseCase,
    private val eventBus: EventBus,
    private val clock: Clock,
) {
    /**
     * Runs to the end even if the caller goes away: marking the session finished is itself what makes
     * callers move on, and the goal must still get its credit. One at a time, so two callers that see
     * the timer hit zero together credit it once.
     */
    suspend operator fun invoke(sessionId: String, actualMs: Long): FocusSession =
        withContext(NonCancellable) { lock.withLock { finish(sessionId, actualMs) } }

    private suspend fun finish(sessionId: String, actualMs: Long): FocusSession {
        sessions.getById(sessionId)?.takeIf { it.isFinished }?.let { return it }
        val session = sessions.complete(sessionId, clock.nowMs(), actualMs)
        if (session.status != SessionStatus.COMPLETED) return session // stopped just before
        if (session.phase == SessionPhase.FOCUS) {
            session.goalId?.let { goalId ->
                incrementGoalProgress(goalId, session.actualMs)
            }
            eventBus.emit(DomainEvent.SessionCompleted(session.id, session.goalId, session.actualMs))
        } else {
            eventBus.emit(DomainEvent.BreakCompleted(session.id))
        }
        return session
    }

    private companion object { val lock = Mutex() }
}
