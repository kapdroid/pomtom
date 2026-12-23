package com.kapdroid.pomtom.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.designsystem.components.AuroraBackground
import com.kapdroid.pomtom.designsystem.components.ChunkyButton
import com.kapdroid.pomtom.designsystem.components.PlayingBars
import com.kapdroid.pomtom.designsystem.components.ProgressMark
import com.kapdroid.pomtom.designsystem.components.ProgressRing
import com.kapdroid.pomtom.designsystem.components.SkyScene
import com.kapdroid.pomtom.designsystem.components.fadeIntoPage
import com.kapdroid.pomtom.designsystem.components.SoundBadge
import com.kapdroid.pomtom.designsystem.components.skyStretch
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.LocalBarSpace
import com.kapdroid.pomtom.designsystem.util.screenInsets
import com.kapdroid.pomtom.designsystem.util.SystemBarIcons
import com.kapdroid.pomtom.designsystem.util.WithWindowMetrics
import com.kapdroid.pomtom.domain.entity.CompanionType
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.domain.entity.SessionStatus
import com.kapdroid.pomtom.timer.presentation.components.Character
import com.kapdroid.pomtom.timer.presentation.components.Chip
import com.kapdroid.pomtom.timer.presentation.components.DurationPicker
import com.kapdroid.pomtom.timer.presentation.components.HomeCard
import com.kapdroid.pomtom.timer.presentation.components.MinuteRuler
import com.kapdroid.pomtom.timer.presentation.components.RULER_MINUTES
import com.kapdroid.pomtom.timer.presentation.components.StageHeader
import com.kapdroid.pomtom.timer.presentation.components.TimeText
import com.kapdroid.pomtom.timer.presentation.components.leftHalf
import com.kapdroid.pomtom.timer.presentation.components.rightHalf
import com.kapdroid.pomtom.timer.presentation.components.ringFill
import com.kapdroid.pomtom.timer.presentation.components.stageColors
import com.kapdroid.pomtom.timer.presentation.components.stageScene
import com.kapdroid.pomtom.timer.presentation.util.greeting
import com.kapdroid.pomtom.timer.presentation.util.sessionHeadline
import com.kapdroid.pomtom.timer.presentation.util.unit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onOpenSession: (String) -> Unit,
    onOpenStrict: (String) -> Unit,
    onOpenAudioMixer: () -> Unit,
    onOpenGoals: () -> Unit,
    onCreateGoal: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val nav by viewModel.navigationEvents.collectAsStateWithLifecycle()
    LaunchedEffect(nav) {
        when (val target = nav) {
            is HomeNavigation.OpenSession -> {
                onOpenSession(target.sessionId)
                viewModel.consumeNavigation()
            }
            is HomeNavigation.OpenStrict -> {
                onOpenStrict(target.sessionId)
                viewModel.consumeNavigation()
            }
            null -> Unit
        }
    }
    val colors = PomtomTheme.colors
    val session = state.activeSession
    // A session keeps running when the user comes back here, so the picture keeps counting too.
    val now by produceState(Clock.System.now().toEpochMilliseconds(), session) {
        while (session?.status == SessionStatus.RUNNING) {
            value = Clock.System.now().toEpochMilliseconds()
            delay(250)
        }
    }
    val live = SessionUiState(session = session, nowMs = now)
    /** The length under the user's finger, not chosen yet. */
    var sliding by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.pendingFocus) { sliding = null }
    val select = { length: Duration -> viewModel.onEvent(HomeUiEvent.SelectDuration(length)) }

    AuroraBackground {
        // Both layouts scroll, so nothing is cut off on small phones or with large text.
        WithWindowMetrics { metrics ->
            val scene = stageScene(session?.phase, live.progress)
            val look = stageColors(scene.takeUnless { metrics.isLandscape })
            SystemBarIcons(darkStatus = look.top.luminance() < 0.5f, darkAfter = !colors.isDark)

            val header: @Composable () -> Unit = {
                StageHeader(
                    title = when {
                        session != null -> sessionHeadline(session.phase, live.progress, live.isPaused, colors.sky, moon = colors.sky && scene == null)
                        colors.sky -> greeting(state.hour)
                        else -> "Ready to grow?"
                    },
                    color = look.top,
                ) {
                    if (state.finishedToday > 0) {
                        Chip("${state.finishedToday} today", look, spoken = "${state.finishedToday} finished today") { ProgressMark(1f, 20.dp) }
                    }
                }
            }
            val time: @Composable (Dp) -> Unit = { size ->
                val length = sliding?.minutes ?: state.pendingFocus
                TimeText(if (session != null) live.remainingMs else length.inWholeMilliseconds, size, look.top)
                Text(
                    "Round ${state.cycleNumber} of ${state.settings.sessionConfig.cyclesBeforeLong}",
                    style = PomtomTheme.typography.bodyEmphasis,
                    color = look.top,
                )
            }
            val picture: @Composable (Dp) -> Unit = { size ->
                val focus = session == null || session.phase == SessionPhase.FOCUS
                // Nothing planted yet is a green tomato, but an unlit moon would only be a grey disc.
                val grown = if (!focus || session == null && colors.sky) 1f else live.progress
                val character = @Composable { d: Dp -> Character(state.settings.companion, grown, d, paused = live.isPaused) }
                when {
                    scene != null || state.settings.companion == CompanionType.OFF -> Unit
                    session == null -> character(size)
                    else -> ProgressRing(live.progress, size, strokeWidth = size * 0.045f, fill = ringFill(focus)) { character(size * 0.64f) }
                }
            }
            val lengths: @Composable () -> Unit = {
                if (session == null) {
                    if (colors.sky) {
                        DurationPicker(state.durationOptions, state.pendingFocus, select)
                    } else {
                        MinuteRuler(
                            minutes = state.pendingFocus.inWholeMinutes.toInt(),
                            onSlide = { sliding = it },
                            onPicked = {
                                // A longer length chosen in Settings rests at the end of the ruler; leave it alone.
                                if (it == state.pendingFocus.inWholeMinutes.toInt().coerceIn(RULER_MINUTES)) sliding = null
                                else select(it.minutes)
                            },
                        )
                    }
                }
            }
            val cards: @Composable () -> Unit = {
                HomeCard(
                    title = if (state.ambient.hasChoice || state.ambient.isPlaying) state.ambient.label else "Silence",
                    detail = when {
                        state.ambient.isPlaying -> "Playing"
                        state.ambient.hasChoice -> "Plays while you focus"
                        else -> "Choose a focus sound"
                    },
                    onClickLabel = "Choose a focus sound",
                    onClick = onOpenAudioMixer,
                    picture = { SoundBadge(state.ambient.trackId) },
                    trailing = if (state.ambient.isPlaying) ({ PlayingBars(colors.accentText) }) else null,
                )
                val goal = state.attachedGoal
                if (goal == null) {
                    HomeCard(
                        title = "Add a goal",
                        detail = "Watch it ripen as you focus".takeUnless { colors.sky } ?: "Fill a moon as you focus",
                        onClickLabel = "Add a goal",
                        onClick = onCreateGoal,
                        picture = { Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accentText) },
                    )
                } else {
                    HomeCard(
                        title = goal.title,
                        detail = "${goal.progress} of ${goal.target} ${goal.type.unit()}",
                        onClickLabel = "Open goals",
                        onClick = onOpenGoals,
                        picture = { ProgressMark(goal.percent, if (colors.sky) 34.dp else 44.dp) },
                    )
                }
            }
            val start: @Composable () -> Unit = {
                ChunkyButton(
                    label = when {
                        session == null -> "Start focus"
                        session.phase == SessionPhase.FOCUS -> "Back to focus"
                        else -> "Back to break"
                    },
                    onClick = {
                        sliding?.let { select(it.minutes) }
                        viewModel.onEvent(HomeUiEvent.BeginFocus)
                    },
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            val top = screenInsets()
            val bar = LocalBarSpace.current
            if (metrics.isLandscape) {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        if (scene != null) SkyScene(scene, Modifier.fillMaxSize().fadeIntoPage())
                        Column(
                            Modifier.fillMaxSize().leftHalf().then(top).padding(start = 20.dp, end = 20.dp, bottom = bar + 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) { picture(min(maxHeight, 240.dp)) }
                            cards()
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight().rightHalf().then(top).padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = bar + 12.dp)) {
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            header()
                            time(min(72.dp, metrics.heightDp * 0.18f))
                            lengths()
                        }
                        Spacer(Modifier.height(10.dp))
                        start()
                    }
                }
            } else {
                var wordsEnd by remember { mutableIntStateOf(0) }
                val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
                val screen = with(LocalDensity.current) { metrics.heightDp.toPx() }
                val above = with(LocalDensity.current) { 14.dp.toPx() } + statusBar
                if (scene != null) SkyScene(scene, Modifier.fillMaxSize(), skyStretch(above + wordsEnd, screen), sun = metrics.heightDp >= 700.dp)
                Column(Modifier.fillMaxSize().then(top).padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = bar + 12.dp)) {
                    // Only the choices scroll on a small phone; the button that starts it all is always there.
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(Modifier.onSizeChanged { wordsEnd = it.height }.padding(bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            header()
                            // With no picture at all, the time takes its place.
                            val bare = scene == null && state.settings.companion == CompanionType.OFF
                            Spacer(Modifier.height(if (bare) metrics.heightDp * 0.1f else if (scene != null) metrics.heightDp * 0.02f else 8.dp))
                            picture((64.dp + (metrics.heightDp - 640.dp) * 0.7f).coerceIn(64.dp, 260.dp))
                            time(min(metrics.widthDp * 0.21f, metrics.heightDp * 0.1f) * if (bare) 1.3f else 1f)
                        }
                        Column(
                            Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            lengths()
                            cards()
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    start()
                }
            }
        }
    }
}
