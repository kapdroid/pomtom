package com.kapdroid.pomtom.timer

import com.kapdroid.pomtom.domain.entity.FocusSession
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.domain.usecase.ObserveActiveSessionUseCase
import com.kapdroid.pomtom.platform.SessionNotifier
import com.kapdroid.pomtom.timer.presentation.util.TimeFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Mirrors the active session into the system notification. App-scoped, like FocusAudioController. */
class SessionNotificationController(
    private val observeActiveSession: ObserveActiveSessionUseCase,
    private val notifier: SessionNotifier,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {
    private var collector: Job? = null

    fun start() {
        if (collector?.isActive == true) return
        collector = scope.launch { observeActiveSession().distinctUntilChanged().collect(::show) }
    }

    private fun show(session: FocusSession?) {
        if (session == null) return notifier.clear()
        val isFocus = session.phase == SessionPhase.FOCUS
        val leftMs = session.plannedMs - session.actualMs
        if (session.status == SessionStatus.PAUSED) {
            notifier.showPaused(if (isFocus) "Focus paused" else "Break paused", "${TimeFormat.mmss(leftMs)} left")
        } else {
            notifier.showRunning(
                title = if (isFocus) "Focusing" else "On a break",
                endsAtMs = session.resumedAtMs + leftMs,
                doneTitle = if (isFocus) "Focus done" else "Break's over",
                doneText = if (isFocus) "Nice work. Time for a break." else "Ready for the next focus?",
            )
        }
    }
}
