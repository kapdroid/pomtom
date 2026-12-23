package com.kapdroid.pomtom.timer.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal val RULER_MINUTES = 5..120

internal fun nearestRulerIndex(minutes: Int): Int = minutes.coerceIn(RULER_MINUTES) - RULER_MINUTES.first

private val TICK = 11.dp

/**
 * Slide to choose the focus length. [onSlide] follows the finger, [onPicked] fires once it comes to rest.
 */
@Composable
internal fun MinuteRuler(minutes: Int, onSlide: (Int) -> Unit, onPicked: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = PomtomTheme.colors
    val list = rememberLazyListState(nearestRulerIndex(minutes))
    val scope = rememberCoroutineScope()
    val halfTick = with(LocalDensity.current) { TICK.roundToPx() / 2 }
    val centre by remember {
        derivedStateOf {
            (list.firstVisibleItemIndex + if (list.firstVisibleItemScrollOffset > halfTick) 1 else 0) + RULER_MINUTES.first
        }
    }
    val slide by rememberUpdatedState(onSlide)
    val picked by rememberUpdatedState(onPicked)
    LaunchedEffect(list) { snapshotFlow { centre }.drop(1).collect { slide(it) } }
    LaunchedEffect(list) { snapshotFlow { list.isScrollInProgress }.drop(1).filter { !it }.collect { picked(centre) } }
    // The length can also change in Settings.
    LaunchedEffect(minutes) { if (!list.isScrollInProgress && centre != minutes) list.scrollToItem(nearestRulerIndex(minutes)) }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(60.dp)
            .clearAndSetSemantics {
                contentDescription = "Focus length"
                stateDescription = "$minutes minutes"
                val range = RULER_MINUTES.first.toFloat()..RULER_MINUTES.last.toFloat()
                // Volume keys and swipes move in steps of five minutes.
                progressBarRangeInfo = ProgressBarRangeInfo(minutes.toFloat(), range, steps = 22)
                setProgress { onPicked(it.roundToInt().coerceIn(RULER_MINUTES)); true }
            },
    ) {
        LazyRow(
            state = list,
            flingBehavior = rememberSnapFlingBehavior(list, SnapPosition.Start),
            contentPadding = PaddingValues(horizontal = (maxWidth - TICK) / 2),
            modifier = Modifier.fillMaxWidth().fadeEdges().pointerInput(list) {
                // Tapping a number brings it to the middle.
                detectTapGestures { at ->
                    val ticks = ((at.x - size.width / 2f) / TICK.toPx()).roundToInt()
                    scope.launch { list.animateScrollToItem((centre + ticks).coerceIn(RULER_MINUTES) - RULER_MINUTES.first) }
                }
            },
        ) {
            items(RULER_MINUTES.count()) { index ->
                val minute = RULER_MINUTES.first + index
                val here = minute == centre
                val labelled = minute % 5 == 0
                Column(
                    Modifier.width(TICK).height(60.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(26.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(width = if (here) 4.dp else 2.5.dp, height = if (here) 26.dp else if (labelled) 20.dp else 11.dp)
                                .background(if (here) colors.amber else colors.ink3.copy(alpha = if (labelled) 0.7f else 0.4f), CircleShape),
                        )
                    }
                    if (labelled) {
                        Text(
                            "$minute",
                            Modifier.wrapContentWidth(unbounded = true),
                            style = PomtomTheme.typography.caption,
                            color = if (here) colors.accentText else colors.ink3,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.fadeEdges() = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    drawRect(
        Brush.horizontalGradient(0f to Color.Transparent, 0.2f to Color.Black, 0.8f to Color.Black, 1f to Color.Transparent),
        blendMode = BlendMode.DstIn,
    )
}
