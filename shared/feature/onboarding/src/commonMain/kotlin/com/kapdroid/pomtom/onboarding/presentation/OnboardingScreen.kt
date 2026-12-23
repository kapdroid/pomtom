package com.kapdroid.pomtom.onboarding.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kapdroid.pomtom.designsystem.components.AuroraBackground
import com.kapdroid.pomtom.designsystem.components.BackInterceptor
import com.kapdroid.pomtom.designsystem.components.ChunkyButton
import com.kapdroid.pomtom.designsystem.components.ProgressBar
import com.kapdroid.pomtom.designsystem.components.ProgressMark
import com.kapdroid.pomtom.designsystem.components.ProgressRing
import com.kapdroid.pomtom.designsystem.components.SkyScene
import com.kapdroid.pomtom.designsystem.components.SoundBadge
import com.kapdroid.pomtom.designsystem.components.Tomato
import com.kapdroid.pomtom.designsystem.components.sunset
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.WithWindowMetrics
import com.kapdroid.pomtom.designsystem.util.softCard
import com.kapdroid.pomtom.domain.entity.AppSettings
import com.kapdroid.pomtom.domain.entity.AudioTrack
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

private class Page(val title: String, val body: String, val art: @Composable () -> Unit)

@Composable
fun OnboardingScreen(onComplete: () -> Unit, viewModel: OnboardingViewModel = koinViewModel()) {
    val sounds by viewModel.sounds.collectAsStateWithLifecycle()
    val isCompleting by viewModel.isCompleting.collectAsStateWithLifecycle()
    var soundId by rememberSaveable { mutableStateOf<String?>(AppSettings.DEFAULT_SOUND_ID) }
    val colors = PomtomTheme.colors
    val pages = listOf(
        if (colors.sky) Page("Focus till sunset", "Start the timer and the sun begins to sink. When the moon is up, you're done.") { SunsetArt() }
        else Page("Grow a tomato", "Start the timer and it ripens from green to red. Stay with it until it's ready to pick.") { RipeningArt() },
        Page("Give it a goal", "Pick something to work on, and every focus counts toward it.") { GoalsArt() },
        Page("Strict, if you need it", "Fullscreen, and leaving the app ends the session. Turn it off in Settings to pause, skip or use other apps.") { StrictArt() },
        Page("Pick your sound", "It plays while you focus and stops for breaks. Change it any time.") { SoundsArt(sounds, soundId) { soundId = it } },
    )
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    BackInterceptor(enabled = pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }

    AuroraBackground {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .align(Alignment.End)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, enabled = !isCompleting) { viewModel.complete(soundId, onComplete) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Skip", style = PomtomTheme.typography.bodyEmphasis, color = colors.ink2) }
            HorizontalPager(pager, Modifier.fillMaxWidth().weight(1f), pageSpacing = 20.dp) { PageContent(pages[it]) }
            Row(
                Modifier.padding(vertical = 18.dp).clearAndSetSemantics { contentDescription = "Step ${pager.currentPage + 1} of ${pages.size}" },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(pages.size) { i ->
                    val here = i == pager.currentPage
                    Box(Modifier.size(if (here) 24.dp else 8.dp, 8.dp).background(if (here) colors.ink else colors.ink3.copy(alpha = 0.35f), CircleShape))
                }
            }
            val last = pager.currentPage == pages.lastIndex
            ChunkyButton(
                label = if (last) "Let's go" else "Next",
                onClick = {
                    if (last) viewModel.complete(soundId, onComplete)
                    else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                },
                enabled = !isCompleting,
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PageContent(page: Page) {
    val words: @Composable () -> Unit = {
        Text(page.title, Modifier.semantics { heading() }, style = PomtomTheme.typography.display, color = PomtomTheme.colors.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(page.body, Modifier.widthIn(max = 420.dp), style = PomtomTheme.typography.bodyEmphasis, color = PomtomTheme.colors.ink2, textAlign = TextAlign.Center)
    }
    WithWindowMetrics { metrics ->
        // Scrolls on small screens and with large text; centred when everything fits.
        if (metrics.isLandscape) {
            Row(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
                Box(Modifier.weight(1f).verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) { page.art() }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) { words() }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Arrangement.Center, Alignment.CenterHorizontally) {
                page.art()
                Spacer(Modifier.height(30.dp))
                words()
            }
        }
    }
}

@Composable
private fun RipeningArt() {
    Row(Modifier.clearAndSetSemantics {}, verticalAlignment = Alignment.Bottom) {
        Tomato(0f, 84.dp)
        Tomato(0.5f, 108.dp)
        Tomato(1f, 140.dp)
    }
}

@Composable
private fun SunsetArt() {
    Row(Modifier.clearAndSetSemantics {}, Arrangement.spacedBy(8.dp)) {
        listOf(0f, 0.55f, 1f).forEach { SkyScene(sunset(it), Modifier.size(104.dp, 250.dp).clip(PomtomTheme.shapes.card)) }
    }
}

@Composable
private fun GoalsArt() {
    val colors = PomtomTheme.colors
    Column(Modifier.widthIn(max = 420.dp).clearAndSetSemantics {}, Arrangement.spacedBy(10.dp)) {
        listOf(
            Triple("Thesis chapter", 0.9f, listOf(colors.amber, colors.ember)),
            Triple("Read 20 hours", 0.5f, listOf(colors.violet, colors.violet)),
            Triple("Practise guitar", 0.1f, listOf(colors.sage, colors.sage)),
        ).forEach { (title, done, fill) ->
            Row(Modifier.fillMaxWidth().softCard().padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                ProgressMark(done, if (colors.sky) 36.dp else 48.dp)
                Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                    Text(title, style = PomtomTheme.typography.bodyEmphasis, color = colors.ink)
                    ProgressBar(done, fill, Modifier.fillMaxWidth().height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun StrictArt() {
    val colors = PomtomTheme.colors
    ProgressRing(0.6f, 210.dp, Modifier.clearAndSetSemantics {}) {
        Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(96.dp))
    }
}

@Composable
private fun SoundsArt(sounds: List<AudioTrack>, selected: String?, onSelect: (String?) -> Unit) {
    val choices = sounds.map { it.id to it.displayName } + (null to "Silence")
    Column(Modifier.widthIn(max = 480.dp), Arrangement.spacedBy(8.dp)) {
        // Large text needs wider tiles for the names.
        choices.chunked(if (LocalDensity.current.fontScale > 1.3f) 2 else 3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (id, name) -> SoundChoice(id, name, id == selected, Modifier.weight(1f)) { onSelect(id) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SoundChoice(id: String?, name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = PomtomTheme.colors
    Column(
        modifier
            .softCard()
            .then(if (selected) Modifier.border(3.dp, colors.ink, PomtomTheme.shapes.card) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SoundBadge(id)
        Text(name, style = PomtomTheme.typography.caption, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
