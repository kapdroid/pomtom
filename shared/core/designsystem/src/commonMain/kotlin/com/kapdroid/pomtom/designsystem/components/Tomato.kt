package com.kapdroid.pomtom.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import kotlin.math.abs

/** Progress as 0..1, whatever comes in. */
internal fun Float.clean(): Float = if (isNaN()) 0f else coerceIn(0f, 1f)

/** Blends through [stops], which are spread evenly over 0..1. */
internal fun blend(stops: List<Color>, at: Float): Color {
    val x = at.clean() * (stops.size - 1)
    val i = x.toInt().coerceAtMost(stops.size - 2)
    return lerp(stops[i], stops[i + 1], x - i)
}

data class SkinColors(val light: Color, val mid: Color, val deep: Color, val blush: Color)

/** Green when just planted, orange halfway, red when done. */
fun skinColors(ripeness: Float) = SkinColors(
    light = blend(listOf(Color(0xFFECF8A6), Color(0xFFFFE08A), Color(0xFFFFB199)), ripeness),
    mid = blend(listOf(Color(0xFFA6DB5E), Color(0xFFFFB03B), Color(0xFFFF5B4D)), ripeness),
    deep = blend(listOf(Color(0xFF57AE52), Color(0xFFF47A2A), Color(0xFFDB2A4A)), ripeness),
    blush = blend(listOf(Color(0xFFFFD65C), Color(0xFFFF8A4A), Color(0xFFFF8570)), ripeness),
)

/** The green, orange and red of [skinColors], for the ring around the tomato. */
val RipeningColors = listOf(0f, 0.5f, 1f).map { skinColors(it).mid }

// Drawn on a 240 x 240 board. Lazy, so the colour rules above can be tested without a graphics library.
private val body by lazy {
    path("M120 62C138 44 176 46 198 72C222 101 219 154 193 185C172 210 146 216 120 215C94 216 68 210 47 185C21 154 18 101 42 72C64 46 102 44 120 62Z")
}
private val stem by lazy { path("M120 60C118 44 122 34 132 25") }
private val shine by lazy { path("M52 100C56 88 64 79 75 75") }
private val smile by lazy { path("M111 150q9 9 18 0") }
private val asleep by lazy { path("M86 142q8 7 16 0M138 142q8 7 16 0M114 153q6 5 12 0") }
private val leaves by lazy {
    listOf(-78f to 50, -40f to 60, 0f to 46, 42f to 60, 80f to 50).map { (angle, l) ->
        angle to path("M-11 -4C-15 14 -9 ${l - 12} 1 ${l}C10 ${l - 14} 15 12 10 -4Z")
    }
}
private val face = Color(0xFF3A1030)
private val leafDark = Color(0xFF2F9A60)

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

/** The app's character. It is the progress bar: [ripeness] 0 is green, 1 is ready to pick. */
@Composable
fun Tomato(ripeness: Float, size: Dp, modifier: Modifier = Modifier, resting: Boolean = false) {
    val skin = remember(ripeness) { skinColors(ripeness) }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 240f
        scale(k, k, pivot = Offset.Zero) { tomato(skin, resting) }
    }
}

private fun DrawScope.tomato(skin: SkinColors, resting: Boolean) {
    scale(1f, 0.14f, pivot = Offset(120f, 218f)) {
        drawCircle(
            Brush.radialGradient(listOf(Color(0x552B2566), Color.Transparent), Offset(120f, 218f), 88f),
            88f, Offset(120f, 218f),
        )
    }
    drawPath(
        body,
        Brush.radialGradient(0f to skin.light, 0.42f to skin.mid, 1f to skin.deep, center = Offset(88f, 104f), radius = 164f),
    )
    drawPath(body, Brush.radialGradient(listOf(skin.blush.copy(alpha = 0.7f), skin.blush.copy(alpha = 0f)), Offset(168f, 180f), 92f))
    drawPath(shine, Color.White.copy(alpha = 0.25f), style = Stroke(16f, cap = StrokeCap.Round))
    drawPath(shine, Color.White.copy(alpha = 0.8f), style = Stroke(6f, cap = StrokeCap.Round))
    val cheek = Color(0x99FF8FA3)
    drawOval(cheek, Offset(65f, 151f), Size(22f, 14f))
    drawOval(cheek, Offset(153f, 151f), Size(22f, 14f))
    val line = Stroke(4f, cap = StrokeCap.Round)
    if (resting) {
        drawPath(asleep, face, style = line)
    } else {
        for (x in listOf(94f, 146f)) {
            drawCircle(face, 6.2f, Offset(x, 142f))
            drawCircle(Color.White, 2f, Offset(x + 2.2f, 139.5f))
        }
        drawPath(smile, face, style = line)
    }
    drawPath(stem, leafDark, style = Stroke(10f, cap = StrokeCap.Round))
    val leaf = Brush.verticalGradient(listOf(leafDark, Color(0xFF6CCB7A)), startY = -4f, endY = 56f)
    leaves.forEach { (angle, shape) ->
        translate(120f, 57f) { rotate(angle, Offset.Zero) { drawPath(shape, leaf) } }
    }
}

/** A small mark for progress in lists: a ripening tomato, or by night a filling moon. */
@Composable
fun ProgressMark(progress: Float, size: Dp, modifier: Modifier = Modifier) {
    if (PomtomTheme.colors.sky) Moon(progress, size, modifier) else Tomato(progress, size, modifier)
}

/** New moon at 0, half at 0.5, full at 1. */
@Composable
fun Moon(fill: Float, size: Dp, modifier: Modifier = Modifier) {
    val lit = fill.clean()
    Canvas(modifier.size(size)) {
        val d = this.size.minDimension
        drawCircle(Color.White.copy(alpha = 0.16f), d / 2)
        if (lit <= 0f) return@Canvas
        val r = d / 2
        // The right half, plus or minus an ellipse for the moving edge.
        val edge = abs(1f - 2f * lit) * r
        val right = Path().apply { arcTo(Rect(0f, 0f, d, d), -90f, 180f, false); close() }
        val oval = Path().apply { addOval(Rect(r - edge, 0f, r + edge, d)) }
        val op = if (lit < 0.5f) PathOperation.Difference else PathOperation.Union
        drawPath(Path.combine(op, right, oval), moonLight)
        if (lit >= 1f && d > 90 * density) craters(Offset(r, r), r)
    }
}

internal val moonLight = Color(0xFFFFEFCB)

/** A rounded progress bar. */
@Composable
fun ProgressBar(progress: Float, fill: List<Color>, modifier: Modifier = Modifier) {
    val track = PomtomTheme.colors.ink3.copy(alpha = 0.18f)
    Canvas(modifier) {
        val round = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = round)
        val done = progress.clean()
        if (done > 0f) {
            val width = (size.width * done).coerceAtLeast(size.height)
            // The gradient spans the whole bar, so its end colour only shows once it is full.
            drawRoundRect(Brush.horizontalGradient(fill, endX = size.width), size = Size(width, size.height), cornerRadius = round)
        }
    }
}
