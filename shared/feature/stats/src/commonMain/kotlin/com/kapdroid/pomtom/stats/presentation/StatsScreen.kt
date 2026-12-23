package com.kapdroid.pomtom.stats.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.designsystem.components.AuroraBackground
import com.kapdroid.pomtom.designsystem.components.ProgressMark
import com.kapdroid.pomtom.designsystem.components.ScreenHeader
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.LocalBarSpace
import com.kapdroid.pomtom.designsystem.util.screenInsets
import com.kapdroid.pomtom.designsystem.util.softCard
import com.kapdroid.pomtom.domain.entity.FocusSession
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StatsScreen(onOpenHistory: () -> Unit, viewModel: StatsViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PomtomTheme.colors
    AuroraBackground {
        Box(Modifier.fillMaxSize().then(screenInsets()), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.fillMaxHeight().widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = LocalBarSpace.current + 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") {
                    ScreenHeader("Last 7 days") { if (state.streakDays > 0) StreakChip(state.streakDays) }
                }
                if (state.isLoading) return@LazyColumn
                item(key = "total") {
                    Column(Modifier.padding(start = 2.dp)) {
                        Text(formatDuration(state.totalFocusedMs), style = PomtomTheme.typography.display.copy(fontSize = 60.sp, lineHeight = 64.sp), color = colors.ink)
                        val n = state.sessionCount
                        Text(
                            if (colors.sky) "$n ${if (n == 1) "sunset" else "sunsets"} watched" else "$n ${if (n == 1) "tomato" else "tomatoes"} grown",
                            style = PomtomTheme.typography.bodyEmphasis,
                            color = colors.ink2,
                        )
                    }
                }
                item(key = "week") { if (colors.sky) NightWeek(state.byDay) else TomatoWeek(state.byDay) }
                item(key = "facts") {
                    Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) {
                        val tile = Modifier.weight(1f).fillMaxHeight()
                        Fact(bestDay(state.byDay) ?: "Not yet", "Your best day", tile)
                        Fact("${state.goalsCompleted}", if (state.goalsCompleted == 1) "Goal finished so far" else "Goals finished so far", tile)
                    }
                }
                item(key = "recent") { RecentCard(state.recentSessions, onOpenHistory) }
            }
        }
    }
}

@Composable
private fun StreakChip(days: Int) {
    val colors = PomtomTheme.colors
    val label = if (days == 1) "1 day" else "$days days"
    Row(
        Modifier
            .softCard(CircleShape)
            .heightIn(min = 40.dp)
            .padding(horizontal = 14.dp)
            .clearAndSetSemantics { contentDescription = "Streak: $label" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
        Text(label, style = PomtomTheme.typography.label, color = colors.accentText)
    }
}

@Composable
private fun Fact(value: String, label: String, modifier: Modifier) {
    Column(modifier.softCard().padding(16.dp).semantics(mergeDescendants = true) {}) {
        Text(value, style = PomtomTheme.typography.titleSans, color = PomtomTheme.colors.ink)
        Text(label, style = PomtomTheme.typography.caption, color = PomtomTheme.colors.ink3)
    }
}

@Composable
private fun RecentCard(items: List<RecentSessionItem>, onOpenHistory: () -> Unit) {
    val colors = PomtomTheme.colors
    Column(Modifier.fillMaxWidth().softCard().padding(vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Recent", Modifier.weight(1f).semantics { heading() }, style = PomtomTheme.typography.titleSans, color = colors.ink)
            Box(
                Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "Open history", onClick = onOpenHistory)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text("See all", style = PomtomTheme.typography.label, color = colors.accentText) }
        }
        if (items.isEmpty()) {
            Text(
                "Your sessions show up here once you've focused.",
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = PomtomTheme.typography.body,
                color = colors.ink2,
            )
        }
        items.forEach { SessionRow(it.session, it.goalTitle) }
    }
}

/** One finished session, in Recent and in History. */
@Composable
internal fun SessionRow(session: FocusSession, goalTitle: String?) {
    val colors = PomtomTheme.colors
    val done = session.status == SessionStatus.COMPLETED
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            if (session.phase == SessionPhase.FOCUS) {
                // A broken session stays as unripe as it was when it was left.
                val reached = if (done) 1f else session.actualMs.toFloat() / session.plannedMs.coerceAtLeast(1)
                ProgressMark(reached, if (colors.sky) 28.dp else 36.dp)
            } else {
                Icon(Icons.Rounded.Coffee, contentDescription = null, tint = colors.sage)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(goalTitle ?: session.phase.title(), style = PomtomTheme.typography.bodyEmphasis, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val detail = listOfNotNull(
                formatHourMinute(session.startedAtMs),
                "strict".takeIf { session.strictMode },
                ending(session),
            )
            Text(detail.joinToString(", "), style = PomtomTheme.typography.caption, color = colors.ink3)
        }
        Text(formatDuration(session.actualMs), style = PomtomTheme.typography.bodyEmphasis, color = colors.ink, textAlign = TextAlign.End)
    }
}

/** How it ended, unless it simply ran to the end. */
internal fun ending(session: FocusSession): String? = when (session.status) {
    // Skipping a break counts as taking it, so only its length tells.
    SessionStatus.COMPLETED -> "skipped".takeIf { session.phase != SessionPhase.FOCUS && session.actualMs < session.plannedMs - 1_000 }
    SessionStatus.ABORTED -> "stopped early"
    SessionStatus.RUNNING -> "running"
    SessionStatus.PAUSED -> "paused"
}

private fun SessionPhase.title(): String = when (this) {
    SessionPhase.FOCUS -> "Focus"
    SessionPhase.SHORT_BREAK -> "Short break"
    SessionPhase.LONG_BREAK -> "Long break"
}

internal fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0m"
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        else -> "${minutes}m"
    }
}

internal fun formatHourMinute(epochMs: Long): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
}
