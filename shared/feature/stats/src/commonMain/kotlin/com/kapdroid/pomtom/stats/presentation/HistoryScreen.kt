package com.kapdroid.pomtom.stats.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.designsystem.components.AuroraBackground
import com.kapdroid.pomtom.designsystem.components.IconPill
import com.kapdroid.pomtom.designsystem.components.ScreenHeader
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.LocalBarSpace
import com.kapdroid.pomtom.designsystem.util.screenInsets
import com.kapdroid.pomtom.designsystem.util.softCard
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HistoryScreen(onBack: () -> Unit, viewModel: HistoryViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PomtomTheme.colors
    AuroraBackground {
        Box(Modifier.fillMaxSize().then(screenInsets()), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.fillMaxHeight().widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = LocalBarSpace.current + 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "header") {
                    ScreenHeader("History", leading = { IconPill(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack) })
                }
                if (state.groups.isEmpty() && !state.isLoading) item(key = "empty") {
                    Text(
                        "Every session you finish is kept here.",
                        Modifier.fillMaxWidth().padding(vertical = 60.dp),
                        style = PomtomTheme.typography.bodyEmphasis,
                        color = colors.ink2,
                        textAlign = TextAlign.Center,
                    )
                }
                state.groups.forEach { group ->
                    item(key = "header-${group.date}") {
                        Text(
                            dayTitle(group.date, today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date),
                            Modifier.padding(start = 4.dp, top = 8.dp).semantics { heading() },
                            style = PomtomTheme.typography.titleSans,
                            color = colors.ink,
                        )
                    }
                    item(key = "card-${group.date}") {
                        Column(Modifier.fillMaxWidth().softCard().padding(vertical = 6.dp)) {
                            group.entries.forEach { SessionRow(it.session, it.goalTitle) }
                        }
                    }
                }
            }
        }
    }
}

internal fun dayTitle(date: LocalDate, today: LocalDate): String = when (today.toEpochDays() - date.toEpochDays()) {
    0 -> "Today"
    1 -> "Yesterday"
    else -> "${date.dayOfWeek.name.words()}, ${date.dayOfMonth} ${date.month.name.words()}"
}

private fun String.words() = lowercase().replaceFirstChar(Char::uppercase)
