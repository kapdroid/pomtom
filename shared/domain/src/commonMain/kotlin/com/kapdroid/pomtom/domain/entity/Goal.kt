package com.kapdroid.pomtom.domain.entity

enum class GoalType { SESSIONS, MINUTES, HOURS, DAYS }

enum class GoalAttachMode { NEXT_SESSION, ALL_SESSIONS, MANUAL }

enum class GoalColor { AMBER, EMBER, ROSE, SAGE, VIOLET }

data class Goal(
    val id: String,
    val title: String,
    val type: GoalType,
    val target: Int,
    val progress: Int,
    val attachMode: GoalAttachMode,
    val color: GoalColor,
    val createdAtMs: Long,
    val completedAtMs: Long?,
) {
    val isCompleted: Boolean get() = completedAtMs != null || progress >= target
    val percent: Float get() = if (target == 0) 0f else (progress.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}
