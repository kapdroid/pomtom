package com.kapdroid.pomtom.timer

import com.kapdroid.pomtom.common.Clock
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.domain.usecase.CompleteFocusSessionUseCase
import com.kapdroid.pomtom.domain.usecase.ObserveActiveSessionUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Ends a session whose time is up when no screen is there to do it, e.g. the app was swiped away
 * while the sound kept its process alive. App-scoped, like FocusAudioController.
 */
class SessionFinisher(
    private val observeActiveSession: ObserveActiveSessionUseCase,
    private val completeSession: CompleteFocusSessionUseCase,
    private val clock: Clock,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {
    private var collector: Job? = null

    fun start() {
        if (collector?.isActive == true) return
        collector = scope.launch {
            observeActiveSession().collectLatest { session ->
                if (session?.status != SessionStatus.RUNNING) return@collectLatest
                val endsAt = session.resumedAtMs + session.plannedMs - session.actualMs
                // Polls the wall clock because a long delay() stands still in deep sleep.
                while (clock.nowMs() < endsAt) delay(1_000)
                // An open session screen finishes it itself and celebrates; that cancels this block.
                delay(GRACE_MS)
                completeSession(session.id, session.plannedMs)
            }
        }
    }

    private companion object { const val GRACE_MS = 3_000L }
}
