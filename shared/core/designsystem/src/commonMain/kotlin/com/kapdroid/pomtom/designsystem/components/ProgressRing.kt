package com.kapdroid.pomtom.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme

/** A ring that fills clockwise through [fill]; [content] sits in the middle. */
@Composable
fun ProgressRing(
    progress: Float,
    diameter: Dp,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 13.dp,
    fill: List<Color> = RipeningColors,
    content: @Composable () -> Unit,
) {
    val colors = PomtomTheme.colors
    val track = if (colors.isDark) Color.White.copy(alpha = 0.14f) else colors.surface.copy(alpha = 0.6f)
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arc = Size(size.width - stroke.width, size.height - stroke.width)
            drawCircle(track, arc.width / 2, style = Stroke(stroke.width))
            val done = progress.clean()
            if (done > 0f) rotate(-90f) {
                // The first colour comes back at the very end, for the round cap that starts just before 0.
                val stops = fill.mapIndexed { i, c -> 0.97f * i / (fill.size - 1) to c } + (0.98f to fill.first())
                drawArc(Brush.sweepGradient(*stops.toTypedArray()), 0f, done * 360f, false, Offset(inset, inset), arc, style = stroke)
            }
        }
        content()
    }
}
