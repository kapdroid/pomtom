package com.kapdroid.pomtom.timer.presentation.util

import com.kapdroid.pomtom.domain.entity.Goal
import com.kapdroid.pomtom.domain.entity.GoalType
import com.kapdroid.pomtom.domain.entity.SessionPhase

/**
 * The words above the timer. They tell the same story as the picture: the tomato, or the sun with [sky],
 * or the [moon] that fills in front of a wallpaper.
 */
internal fun sessionHeadline(phase: SessionPhase, progress: Float, paused: Boolean, sky: Boolean, moon: Boolean = false): String = when {
    paused -> "Paused"
    phase == SessionPhase.SHORT_BREAK -> "Break time"
    phase == SessionPhase.LONG_BREAK -> "Long break"
    progress < 0.25f -> if (moon) "Moonrise" else if (sky) "Sun is up" else "Just planted"
    progress < 0.5f -> if (moon) "Moon is growing" else if (sky) "Golden hour" else "Growing"
    progress < 0.75f -> if (moon) "Half moon" else if (sky) "Sun is setting" else "Turning orange"
    else -> if (moon) "Almost full" else if (sky) "Almost night" else "Almost ripe"
}

internal fun greeting(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..23 -> "Good evening"
    else -> "Up late?"
}

/** One mark per session, true when it is done. Null when the goal is too long or not counted in sessions. */
internal fun goalMarks(goal: Goal): List<Boolean>? =
    if (goal.type == GoalType.SESSIONS && goal.target in 1..10) List(goal.target) { it < goal.progress } else null

internal fun GoalType.unit(): String = when (this) {
    GoalType.SESSIONS -> "sessions"
    GoalType.MINUTES -> "min"
    GoalType.HOURS -> "hours"
    GoalType.DAYS -> "days"
}

internal fun duration(ms: Long): String {
    val total = (ms / 60_000L).toInt()
    val hours = total / 60
    val minutes = total % 60
    return when {
        total == 1 -> "1 minute"
        hours == 0 -> "$total minutes"
        minutes == 0 -> "${hours}h"
        else -> "${hours}h ${minutes}m"
    }
}

/** Why a strict session is gone when the user comes back. */
fun leftLine(focusedMs: Long): String =
    "You left the app${if (focusedMs >= 60_000L) " after ${duration(focusedMs)}" else ""}, so strict mode ended this focus."

/** What the user just did, under the celebration's title. */
internal fun finishLine(goal: Goal?, sessionMs: Long, goalSessions: Int, goalMs: Long): String = when {
    goal?.isCompleted == true && goalSessions > 0 ->
        "$goalSessions ${if (goalSessions == 1) "session" else "sessions"} and ${duration(goalMs)} on ${goal.title}"
    sessionMs < 60_000L -> goal?.title ?: "Focus finished"
    goal != null -> "${duration(sessionMs)} on ${goal.title}"
    else -> "${duration(sessionMs)} of focus"
}
