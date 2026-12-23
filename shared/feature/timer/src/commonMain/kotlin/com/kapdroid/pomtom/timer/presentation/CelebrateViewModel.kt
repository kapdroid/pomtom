package com.kapdroid.pomtom.timer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kapdroid.pomtom.domain.entity.Goal
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.domain.repository.GoalsRepository
import com.kapdroid.pomtom.domain.repository.SessionRepository
import com.kapdroid.pomtom.domain.repository.SettingsRepository
import com.kapdroid.pomtom.domain.usecase.StartFocusSessionUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CelebrateUiState(
    val isLoading: Boolean = true,
    val sessionId: String = "",
    val goal: Goal? = null,
    val sessionsCount: Int = 0,
    val focusedMs: Long = 0L,
    val sessionFocusedMs: Long = 0L,
    val breakPhase: SessionPhase = SessionPhase.SHORT_BREAK,
    val breakMinutes: Int = 0,
) {
    val goalCompleted: Boolean get() = goal?.isCompleted == true
}

sealed interface CelebrateUiEvent {
    data class Bind(val sessionId: String, val goalId: String?) : CelebrateUiEvent
    data class StartBreak(val onStarted: () -> Unit) : CelebrateUiEvent
}

class CelebrateViewModel(
    private val goalsRepository: GoalsRepository,
    private val sessionRepository: SessionRepository,
    private val settingsRepository: SettingsRepository,
    private val startSession: StartFocusSessionUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CelebrateUiState())
    val uiState: StateFlow<CelebrateUiState> = _state.asStateFlow()
    private var breakIndex = 1
    private var breakStarted = false

    fun onEvent(event: CelebrateUiEvent) {
        when (event) {
            is CelebrateUiEvent.Bind -> bind(event.sessionId, event.goalId)
            is CelebrateUiEvent.StartBreak -> startBreak(event.onStarted)
        }
    }

    private fun startBreak(onStarted: () -> Unit) {
        if (breakStarted) return
        breakStarted = true
        viewModelScope.launch {
            startSession(phase = _state.value.breakPhase, cycleIndex = breakIndex)
            onStarted()
        }
    }

    private fun bind(sessionId: String, goalId: String?) {
        if (_state.value.sessionId == sessionId && !_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, sessionId = sessionId) }
        viewModelScope.launch {
            val session = sessionRepository.getById(sessionId)
            val goal = goalId?.let { goalsRepository.getById(it) }
            val config = settingsRepository.current().sessionConfig
            breakIndex = (session?.cycleIndex ?: 0) + 1
            val breakPhase = config.phaseAt(breakIndex)
            val (sessions, focused) = if (goalId != null) {
                aggregateForGoal(goalId)
            } else {
                0 to 0L
            }
            _state.update {
                it.copy(
                    isLoading = false,
                    goal = goal,
                    sessionsCount = sessions,
                    focusedMs = focused,
                    sessionFocusedMs = session?.actualMs ?: 0L,
                    breakPhase = breakPhase,
                    breakMinutes = config.durationFor(breakPhase).inWholeMinutes.toInt(),
                )
            }
        }
    }

    private suspend fun aggregateForGoal(goalId: String): Pair<Int, Long> {
        val sessions = sessionRepository.observeRecent(limit = 500).first().filter {
            it.goalId == goalId && it.phase == SessionPhase.FOCUS && it.status == SessionStatus.COMPLETED
        }
        return sessions.size to sessions.sumOf { it.actualMs }
    }
}
