package com.kapdroid.pomtom.timer.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.kapdroid.pomtom.designsystem.components.AuroraBackground
import com.kapdroid.pomtom.designsystem.components.CompanionAssets
import com.kapdroid.pomtom.designsystem.components.FocusCompanion
import com.kapdroid.pomtom.designsystem.components.LocalWallpaperPath
import com.kapdroid.pomtom.designsystem.components.PlayingBars
import com.kapdroid.pomtom.designsystem.components.ProgressMark
import com.kapdroid.pomtom.designsystem.components.ProgressRing
import com.kapdroid.pomtom.designsystem.components.RipeningColors
import com.kapdroid.pomtom.designsystem.components.Sky
import com.kapdroid.pomtom.designsystem.components.SkyScene
import com.kapdroid.pomtom.designsystem.components.fadeIntoPage
import com.kapdroid.pomtom.designsystem.components.Tomato
import com.kapdroid.pomtom.designsystem.components.dawn
import com.kapdroid.pomtom.designsystem.components.skyStretch
import com.kapdroid.pomtom.designsystem.components.soundIcon
import com.kapdroid.pomtom.designsystem.components.sunset
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.SystemBarIcons
import com.kapdroid.pomtom.designsystem.util.WithWindowMetrics
import com.kapdroid.pomtom.domain.entity.CompanionType
import com.kapdroid.pomtom.domain.entity.SessionPhase
import com.kapdroid.pomtom.timer.presentation.AmbientStatus
import com.kapdroid.pomtom.timer.presentation.SessionUiState
import com.kapdroid.pomtom.timer.presentation.util.TimeFormat
import com.kapdroid.pomtom.timer.presentation.util.sessionHeadline
import com.kapdroid.pomtom.timer.presentation.util.timerStyle

/** Text and control colours: the theme's own, or whatever reads on the landscape behind them. */
internal class StageColors(
    /** Header and time. */
    val top: Color,
    val chip: Color,
    /** Labels at the bottom, where a landscape shows its darkest hill. */
    val ground: Color,
    val flat: Color,
    val onFlat: Color,
    val primary: Color,
    val onPrimary: Color,
)

@Composable
internal fun stageColors(scene: Sky?): StageColors {
    val c = PomtomTheme.colors
    if (scene == null) return StageColors(c.ink, c.surface, c.ink2, c.surface, c.ink, c.ink, c.surface)
    val day = scene.onSky != Color.White
    val flat = if (day) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.12f)
    return StageColors(
        top = scene.onSky,
        // Always away from the text colour, so a chip never costs contrast.
        chip = if (day) Color.White.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.18f),
        ground = Color.White,
        flat = flat,
        onFlat = Color.White,
        primary = if (day) Color(0xFFFFF1DC) else c.amber,
        onPrimary = if (day) scene.onSky else c.onAccent,
    )
}

/** The landscape for this moment, or null when the theme draws a tomato or the user has a wallpaper. */
@Composable
internal fun stageScene(phase: SessionPhase?, progress: Float): Sky? = when {
    !PomtomTheme.colors.sky || LocalWallpaperPath.current != null -> null
    phase == null || phase == SessionPhase.FOCUS -> sunset(progress)
    else -> dawn(progress)
}

/** A running session, normal or strict. Only [controls] differ; they always fit, whatever the text size. */
@Composable
internal fun SessionStage(
    state: SessionUiState,
    safeArea: Modifier,
    onSound: (() -> Unit)?,
    badge: @Composable (StageColors) -> Unit = {},
    controls: @Composable ColumnScope.(StageColors) -> Unit,
) {
    // The session is gone a moment before its screen is; keep its last picture until then.
    val last = remember { arrayOf(state) }
    if (state.session != null || state.isLoading) last[0] = state
    StageContent(last[0], safeArea, onSound, badge, controls)
}

@Composable
private fun StageContent(
    state: SessionUiState,
    safeArea: Modifier,
    onSound: (() -> Unit)?,
    badge: @Composable (StageColors) -> Unit,
    controls: @Composable ColumnScope.(StageColors) -> Unit,
) {
    val session = state.session
    val focus = session?.phase != SessionPhase.SHORT_BREAK && session?.phase != SessionPhase.LONG_BREAK
    AuroraBackground(focus = true) {
        WithWindowMetrics { metrics ->
            val scene = stageScene(session?.phase, state.progress)
            val landscape = metrics.isLandscape
            // Sideways, the landscape is a picture on the left and the words get the plain side.
            val look = stageColors(scene.takeUnless { landscape })
            SystemBarIcons(darkStatus = look.top.luminance() < 0.5f, darkAfter = !PomtomTheme.colors.isDark)
            val timeInRing = state.companion == CompanionType.OFF && scene == null

            val words: @Composable ColumnScope.(Dp, @Composable ColumnScope.() -> Unit) -> Unit = { timeSize, middle ->
                StageHeader(
                    title = sessionHeadline(session?.phase ?: SessionPhase.FOCUS, state.progress, state.isPaused, PomtomTheme.colors.sky, moon = PomtomTheme.colors.sky && scene == null),
                    color = look.top,
                ) {
                    badge(look)
                    if (session != null) {
                        val total = state.sessionConfig.cyclesBeforeLong
                        Chip("${state.round} of $total", look, spoken = "Round ${state.round} of $total")
                    }
                }
                middle()
                if (!timeInRing) TimeText(state.remainingMs, timeSize, look.top)
                Text(
                    text = state.attachedGoal?.title ?: if (focus) "Just focus" else "Look away, stretch, drink water",
                    style = PomtomTheme.typography.titleSans,
                    color = look.top,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val picture: @Composable (Modifier) -> Unit = { modifier ->
                BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
                    val room = min(340.dp, min(maxWidth, maxHeight))
                    when {
                        session == null -> Unit
                        scene != null -> if (room >= 90.dp && focus) Animal(state.companion, min(220.dp, room), state.isPaused)
                        timeInRing && room < 150.dp -> TimeText(state.remainingMs, 56.dp, look.top)
                        room >= 100.dp -> ProgressRing(
                            progress = state.progress,
                            diameter = room,
                            strokeWidth = room * 0.045f,
                            fill = ringFill(focus),
                        ) {
                            if (timeInRing) TimeText(state.remainingMs, room * 0.22f, look.top)
                            else Character(state.companion, if (focus) state.progress else 1f, room * 0.64f, resting = true, paused = state.isPaused)
                        }
                    }
                }
            }
            val sound: @Composable () -> Unit = {
                if (onSound != null || state.ambient.isPlaying) SoundPill(state.ambient, look, onSound)
            }

            if (landscape) {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        if (scene != null) SkyScene(scene, Modifier.fillMaxSize().fadeIntoPage())
                        Column(Modifier.fillMaxSize().leftHalf().then(safeArea).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            picture(Modifier.weight(1f).fillMaxWidth().padding(bottom = 12.dp))
                            sound()
                        }
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().rightHalf().then(safeArea).padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            words(min(84.dp, metrics.heightDp * 0.18f)) {}
                        }
                        Spacer(Modifier.height(10.dp))
                        controls(look)
                    }
                }
            } else {
                // Where the words end, so the sun stays below them on short screens and with large text.
                var wordsEnd by remember { mutableFloatStateOf(0f) }
                val screen = with(LocalDensity.current) { metrics.heightDp.toPx() }
                if (scene != null) SkyScene(scene, Modifier.fillMaxSize(), skyStretch(wordsEnd, screen))
                Column(
                    Modifier.fillMaxSize().then(safeArea).padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val rest = Modifier.weight(1f).fillMaxWidth().padding(vertical = 14.dp)
                    words(min(metrics.widthDp * 0.21f, metrics.heightDp * 0.1f)) {
                        if (scene == null) picture(rest) else Spacer(Modifier.height(metrics.heightDp * 0.03f))
                    }
                    if (scene != null) picture(Modifier.onGloballyPositioned { wordsEnd = it.positionInRoot().y }.then(rest)) else Spacer(Modifier.height(18.dp))
                    sound()
                    Spacer(Modifier.height(20.dp))
                    controls(look)
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
internal fun ringFill(focus: Boolean): List<Color> = with(PomtomTheme.colors) {
    if (!focus) listOf(sage, sage) else if (sky) listOf(violet, ember) else RipeningColors
}

/** Half a sideways screen only has to avoid what is on its own side. */
@Composable
internal fun Modifier.leftHalf() = consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.End))

@Composable
internal fun Modifier.rightHalf() = consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))

/** A big line of text with chips on the right; they move below it when large text leaves no room. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StageHeader(title: String, color: Color, chips: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(6.dp)) {
        Text(title, Modifier.align(Alignment.CenterVertically).padding(end = 10.dp), style = PomtomTheme.typography.title, color = color)
        Row(Modifier.align(Alignment.CenterVertically), horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
    }
}

@Composable
internal fun Chip(text: String, look: StageColors, spoken: String = text, icon: @Composable () -> Unit = {}) {
    Row(
        Modifier
            .background(look.chip, CircleShape)
            .heightIn(min = 36.dp)
            .padding(horizontal = 13.dp, vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Text(text, style = PomtomTheme.typography.label, color = look.top, maxLines = 1, softWrap = false)
    }
}

@Composable
internal fun TimeText(ms: Long, size: Dp, color: Color) {
    Text(TimeFormat.mmss(ms), style = timerStyle(size), color = color, softWrap = false)
}

/** Whoever keeps the user company, drawn with its progress if it is the tomato. */
@Composable
internal fun Character(companion: CompanionType, progress: Float, size: Dp, resting: Boolean = false, paused: Boolean = false) {
    when {
        companion != CompanionType.TOMATO -> Animal(companion, size, paused)
        // Sundown over a wallpaper has no landscape, so the moon fills instead.
        PomtomTheme.colors.sky -> ProgressMark(progress, size)
        else -> Tomato(progress, size, resting = resting)
    }
}

@Composable
private fun Animal(companion: CompanionType, size: Dp, paused: Boolean) {
    val (asset, label) = when (companion) {
        CompanionType.OFF, CompanionType.TOMATO -> return
        CompanionType.MEDITATING_FOX -> CompanionAssets.MEDITATING_FOX to "Meditating fox"
        CompanionType.MOON_CAT -> CompanionAssets.MOON_CAT to "Cat fishing on the moon"
        CompanionType.PLAYFUL_CAT -> CompanionAssets.PLAYFUL_CAT to "Playful cat"
    }
    FocusCompanion(asset, contentDescription = label, sizeDp = size, paused = paused)
}

@Composable
private fun SoundPill(ambient: AmbientStatus, look: StageColors, onClick: (() -> Unit)?) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(look.flat)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = "Choose a sound", onClick = onClick) else Modifier)
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(soundIcon(ambient.trackId), contentDescription = null, tint = look.onFlat, modifier = Modifier.size(20.dp))
        Text(
            if (ambient.hasChoice || ambient.isPlaying) ambient.label else "Add a sound",
            Modifier.weight(1f, fill = false),
            style = PomtomTheme.typography.bodyEmphasis,
            color = look.onFlat,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (ambient.isPlaying) PlayingBars(look.onFlat)
    }
}

/** A name under a round button. The button already says it to a screen reader. */
@Composable
internal fun ButtonLabel(text: String, look: StageColors) {
    Text(text, Modifier.clearAndSetSemantics {}, style = PomtomTheme.typography.caption, color = look.ground, textAlign = TextAlign.Center)
}
