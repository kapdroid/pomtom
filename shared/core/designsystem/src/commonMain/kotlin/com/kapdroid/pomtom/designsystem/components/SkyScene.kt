package com.kapdroid.pomtom.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import kotlin.random.Random

/** Text belongs in the top part of a sky; further down it would sit on the sun and the bright horizon. */
const val SKY_TEXT_LIMIT = 0.36f

private val skyStops = listOf(0f, SKY_TEXT_LIMIT, 0.54f, 0.68f)

/** One moment of a landscape. Heights are fractions of the picture, from the top. */
data class Sky(
    val sunY: Float,
    /** Top to bottom, at [skyStops]. */
    val sky: List<Color>,
    /** Back to front. The front one is the ground that controls stand on. */
    val hills: List<Color>,
    /** 0 is none, 1 is a full night. */
    val stars: Float = 0f,
    val moon: Boolean = false,
    val onSky: Color = Color.White,
) {
    val horizon: Float get() = 0.54f

    /** What text at [y] really sits on: the sky with the sun's glow, at its largest. */
    fun behindWords(y: Float): Color = lerp(skyAt(y), glowColor, glowAt((sunY - y) / SUN_MAX))

    fun skyAt(y: Float): Color {
        val i = skyStops.indexOfLast { it <= y }.coerceIn(0, skyStops.size - 2)
        return lerp(sky[i], sky[i + 1], ((y - skyStops[i]) / (skyStops[i + 1] - skyStops[i])).coerceIn(0f, 1f))
    }
}

/** The sun's radius, as a share of the height. */
private const val SUN_MAX = 0.07f
private const val GLOW_REACH = 1.8f
private val glowColor = Color(0xFFFFE0AE)
private val glowStops = listOf(0f to 0.7f, 0.35f to 0.3f, 1f to 0f)

/** How strong the glow is, [distance] sun radii from its centre. */
private fun glowAt(distance: Float): Float {
    val d = (distance / GLOW_REACH).coerceIn(0f, 1f)
    val (a, b) = glowStops.zipWithNext().first { d <= it.second.first }
    return a.second + (b.second - a.second) * (d - a.first) / (b.first - a.first)
}

private fun colors(vararg hex: Long) = hex.map { Color(it) }
private fun blendAll(moments: List<List<Color>>, at: Float) =
    moments.first().indices.map { i -> blend(moments.map { it[i] }, at) }

/** A focus: from golden hour at 0 to starlight at 1. */
fun sunset(progress: Float): Sky {
    val p = progress.clean()
    return Sky(
        sunY = 0.45f + 0.17f * p,
        sky = blendAll(
            listOf(
                colors(0xFF4457B5, 0xFF6A58B4, 0xFFE8A0A4, 0xFFFFCB9E),
                colors(0xFF252C78, 0xFF544099, 0xFFD27B9E, 0xFFFFAE82),
                colors(0xFF14153F, 0xFF33307A, 0xFF7A4F92, 0xFFC27A92),
            ),
            p,
        ),
        hills = blendAll(
            listOf(
                colors(0xFFB98CC0, 0xFF8D6CB2, 0xFF62529C, 0xFF3D3878),
                colors(0xFF8A5AA0, 0xFF634890, 0xFF433678, 0xFF2A2660),
                colors(0xFF513A74, 0xFF3B2F68, 0xFF2A2454, 0xFF1C1944),
            ),
            p,
        ),
        stars = p,
    )
}

/** A break: from first light at 0 to a clear morning at 1. */
fun dawn(progress: Float): Sky {
    val p = progress.clean()
    return Sky(
        sunY = 0.60f - 0.16f * p,
        sky = blendAll(
            listOf(
                colors(0xFF9DC3E6, 0xFFE9D3E0, 0xFFFFD3BC, 0xFFFFE6C4),
                colors(0xFF7CC4E8, 0xFFBFE3EE, 0xFFFFE9D2, 0xFFFFF3DC),
            ),
            p,
        ),
        hills = colors(0xFFA8D8C8, 0xFF73BFAE, 0xFF3F9C95, 0xFF1F6C74),
        onSky = Color(0xFF10424C),
    )
}

/** After a finished focus: the sun is down and the moon is up. */
val night = Sky(
    sunY = 0.24f,
    sky = colors(0xFF10123A, 0xFF2A2A6E, 0xFF4A3F90, 0xFF7A589E),
    hills = colors(0xFF5E4586, 0xFF45377A, 0xFF302860, 0xFF1E1B49),
    stars = 1f,
    moon = true,
)

/** How much taller than the screen the picture has to be, so words ending at [textBottom] stay clear of the sun. */
fun skyStretch(textBottom: Float, height: Float): Float =
    if (height <= 0f) 1f else (textBottom / (height * SKY_TEXT_LIMIT)).coerceAtLeast(1f)

/** Beside the words, the picture melts into the page instead of ending in a hard edge. */
fun Modifier.fadeIntoPage(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    drawRect(Brush.horizontalGradient(0f to Color.Transparent, 0.2f to Color.Black, 0.7f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
    // The status bar's icons are drawn for the page, so the page shows through behind them.
    drawRect(Brush.verticalGradient(0.05f to Color.Transparent, 0.3f to Color.Black, 0.66f to Color.Black, 0.9f to Color.Transparent), blendMode = BlendMode.DstIn)
}

/**
 * Paints [scene]; the hills keep their shape at any size. A [stretch] above 1 lets the ground run off the bottom.
 * Without [sun] where cards would leave only a slice of it in view.
 */
@Composable
fun SkyScene(scene: Sky, modifier: Modifier = Modifier, stretch: Float = 1f, sun: Boolean = true) {
    Canvas(modifier.clipToBounds()) {
        val w = size.width; val h = size.height * stretch
        drawRect(Brush.verticalGradient(*skyStops.zip(scene.sky).toTypedArray(), startY = 0f, endY = h))
        starField.forEach { (x, y, r) ->
            // Under the moon the headline is written in the lower band.
            if (scene.moon && y > 0.1f && x in 0.15f..0.85f) return@forEach
            drawCircle(Color.White.copy(alpha = (0.3f + r * 0.35f) * scene.stars), r * density, Offset(x * w, y * h))
        }
        if (sun) sun(scene, Offset(w / 2, scene.sunY * h), if (scene.moon) minOf(w * 0.15f, h * 0.08f) else minOf(w * 0.13f, h * SUN_MAX))
        ridges.forEachIndexed { i, ridge ->
            drawPath(ridge(w, h), Brush.verticalGradient(listOf(scene.hills[i], scene.hills[minOf(i + 1, 3)]), h * (0.5f + i * 0.05f), h * 0.72f))
        }
        trees.forEach { (x, y, t) -> drawPath(tree(x * w, y * h, t * h), scene.hills.last()) }
    }
}

private fun DrawScope.sun(scene: Sky, at: Offset, r: Float) {
    drawCircle(Brush.radialGradient(*glowStops.map { (d, a) -> d to glowColor.copy(alpha = a) }.toTypedArray(), center = at, radius = r * GLOW_REACH), r * GLOW_REACH, at)
    if (!scene.moon) {
        drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFF8DF), Color(0xFFFFC98A)), at.y - r, at.y + r), r, at)
        return
    }
    drawCircle(moonLight, r, at)
    craters(at, r)
}

internal fun DrawScope.craters(at: Offset, r: Float) {
    for ((dx, dy, s) in listOf(Triple(-0.33f, -0.26f, 0.18f), Triple(0.3f, 0.22f, 0.26f), Triple(0.18f, -0.45f, 0.11f))) {
        drawCircle(Color(0xFFEBD7AC), r * s, at + Offset(r * dx, r * dy))
    }
}

/** Clear of the bands where the header and the time are written. */
private val starField = Random(4).let { r ->
    List(60) {
        val y = if (it % 3 == 0) 0.02f + r.nextFloat() * 0.03f else 0.37f + r.nextFloat() * 0.12f
        Triple(r.nextFloat(), y, 0.7f + r.nextFloat() * 0.9f)
    }
}

/** Each ridge is a curve through three waypoints, given as fractions of the picture. */
private val ridges: List<(Float, Float) -> Path> = listOf(
    listOf(0.54f, 0.485f, 0.53f, 0.50f, 0.515f),
    listOf(0.592f, 0.565f, 0.595f, 0.565f, 0.584f),
    listOf(0.636f, 0.625f, 0.645f, 0.625f, 0.636f),
    listOf(0.685f, 0.672f, 0.686f, 0.676f, 0.68f),
).map { heights ->
    { w: Float, h: Float ->
        Path().apply {
            moveTo(0f, heights[0] * h)
            for (i in 1 until heights.size) {
                val x0 = w * (i - 1) / 4; val x1 = w * i / 4; val mid = (x0 + x1) / 2
                cubicTo(mid, heights[i - 1] * h, mid, heights[i] * h, x1, heights[i] * h)
            }
            lineTo(w, h); lineTo(0f, h); close()
        }
    }
}

private val trees = listOf(
    Triple(0.07f, 0.69f, 0.084f), Triple(0.145f, 0.69f, 0.06f), Triple(0.205f, 0.69f, 0.043f),
    Triple(0.85f, 0.69f, 0.095f), Triple(0.93f, 0.69f, 0.066f), Triple(0.78f, 0.69f, 0.046f),
)

private fun tree(x: Float, base: Float, t: Float) = Path().apply {
    for ((top, bottom, half) in listOf(Triple(1f, 0.58f, 0.18f), Triple(0.72f, 0.24f, 0.26f))) {
        moveTo(x, base - t * top); lineTo(x + t * half, base - t * bottom); lineTo(x - t * half, base - t * bottom); close()
    }
    moveTo(x - t * 0.05f, base - t * 0.3f); lineTo(x + t * 0.05f, base - t * 0.3f); lineTo(x + t * 0.05f, base); lineTo(x - t * 0.05f, base); close()
}
