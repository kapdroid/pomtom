package com.kapdroid.pomtom.stats.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kapdroid.pomtom.designsystem.components.Moon
import com.kapdroid.pomtom.designsystem.components.Tomato
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.softCard
import com.kapdroid.pomtom.domain.repository.DailyFocus

private const val STACK = 5
private const val FULL_MOON = 4

/** How many tomatoes to draw for a day, and how many more there were. */
internal fun stackOf(sessions: Int): Pair<Int, Int> = minOf(sessions, STACK) to (sessions - STACK).coerceAtLeast(0)

internal fun moonFill(sessions: Int): Float = (sessions.toFloat() / FULL_MOON).coerceAtMost(1f)

internal fun bestDay(days: List<DailyFocus>): String? =
    days.reversed().maxByOrNull { it.focusedMs }?.takeIf { it.focusedMs > 0 }?.dayName()

private fun DailyFocus.dayName() = date.dayOfWeek.name.lowercase().replaceFirstChar(Char::uppercase)

private fun DailyFocus.spoken() =
    "${dayName()}: $sessionCount ${if (sessionCount == 1) "session" else "sessions"}, ${formatDuration(focusedMs)}"

/** The last seven days as stacks of tomatoes, one for every finished session. */
@Composable
internal fun TomatoWeek(days: List<DailyFocus>) {
    val colors = PomtomTheme.colors
    Row(Modifier.fillMaxWidth().softCard().padding(horizontal = 10.dp, vertical = 14.dp), verticalAlignment = Alignment.Bottom) {
        days.forEachIndexed { i, day ->
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = day.spoken() },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.height(210.dp), Arrangement.Bottom, Alignment.CenterHorizontally) {
                    val (shown, more) = stackOf(day.sessionCount)
                    if (more > 0) Text("+$more", style = PomtomTheme.typography.caption, color = colors.ink2)
                    repeat(shown) { Tomato(1f, 36.dp) }
                    if (shown == 0) Spacer(Modifier.padding(bottom = 8.dp).size(24.dp, 5.dp).background(colors.ink3.copy(alpha = 0.3f), CircleShape))
                }
                DayLetter(day, today = i == days.lastIndex)
            }
        }
    }
}

@Composable
private fun DayLetter(day: DailyFocus, today: Boolean) {
    val colors = PomtomTheme.colors
    Box(
        Modifier.padding(top = 6.dp).size(32.dp).then(if (today) Modifier.background(colors.ink, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Text(day.dayName().take(1), style = PomtomTheme.typography.label, color = if (today) colors.surface else colors.ink2) }
}

/** The same week by night: focus time as a line of hills, sessions as filling moons. */
@Composable
internal fun NightWeek(days: List<DailyFocus>) {
    val colors = PomtomTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val best = days.maxByOrNull { it.focusedMs }
        if (best != null && best.focusedMs > 0) {
            Column(Modifier.fillMaxWidth().softCard().padding(16.dp).clearAndSetSemantics {}) {
                Text("${formatDuration(best.focusedMs)} on ${bestDay(days)}", style = PomtomTheme.typography.label, color = colors.accentText)
                Hills(days.map { it.focusedMs.toFloat() / best.focusedMs })
            }
        }
        Column(Modifier.fillMaxWidth().softCard().padding(horizontal = 10.dp, vertical = 16.dp), Arrangement.spacedBy(10.dp)) {
            Row {
                days.forEachIndexed { i, day ->
                    Column(
                        Modifier.weight(1f).clearAndSetSemantics { contentDescription = day.spoken() },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Moon(moonFill(day.sessionCount), 34.dp)
                        DayLetter(day, today = i == days.lastIndex)
                    }
                }
            }
            Text(
                "Finish $FULL_MOON sessions for a full moon",
                Modifier.fillMaxWidth(),
                style = PomtomTheme.typography.caption,
                color = colors.ink3,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Hills(heights: List<Float>) {
    val line = PomtomTheme.colors.ember
    Canvas(Modifier.fillMaxWidth().height(130.dp).padding(top = 14.dp)) {
        // Each day sits in the middle of its seventh, right above its moon.
        val points = heights.mapIndexed { i, v -> Offset(size.width * (i + 0.5f) / heights.size, size.height * (0.94f - 0.84f * v)) }
        val curve = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.zipWithNext { a, b -> val mid = (a.x + b.x) / 2; cubicTo(mid, a.y, mid, b.y, b.x, b.y) }
        }
        val area = Path().apply { addPath(curve); lineTo(points.last().x, size.height); lineTo(points.first().x, size.height); close() }
        drawPath(area, Brush.verticalGradient(listOf(line.copy(alpha = 0.55f), line.copy(alpha = 0.03f))))
        drawPath(curve, line, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        val top = points.minBy { it.y }
        drawCircle(Color.White.copy(alpha = 0.25f), 11.dp.toPx(), top)
        drawCircle(Color(0xFFFFEFCB), 6.dp.toPx(), top)
    }
}
