package com.kapdroid.pomtom.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.kapdroid.pomtom.designsystem.components.SKY_TEXT_LIMIT
import com.kapdroid.pomtom.designsystem.components.dawn
import com.kapdroid.pomtom.designsystem.components.night
import com.kapdroid.pomtom.designsystem.components.skinColors
import com.kapdroid.pomtom.designsystem.components.skyStretch
import com.kapdroid.pomtom.designsystem.components.sunset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val steps = (0..20).map { it / 20f }

class SceneTest {
    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    // --- Ripe: the tomato is the progress bar ---

    @Test fun `the tomato starts green, turns orange and ends red`() {
        val green = skinColors(0f).mid; val orange = skinColors(0.5f).mid; val red = skinColors(1f).mid
        assertTrue(green.green > green.red, "start $green")
        assertTrue(orange.red > orange.green && orange.green > orange.blue * 2, "middle $orange")
        assertTrue(red.red > red.green * 2, "end $red")
    }

    @Test fun `it only ever ripens`() {
        val greenness = steps.map { skinColors(it).mid.let { c -> c.green - c.red } }
        assertEquals(greenness.sortedDescending(), greenness)
    }

    @Test fun `odd progress values never break the drawing`() {
        assertEquals(skinColors(0f), skinColors(-1f))
        assertEquals(skinColors(1f), skinColors(9f))
        assertEquals(skinColors(0f), skinColors(Float.NaN))
        assertEquals(sunset(0f), sunset(Float.NaN))
        assertEquals(sunset(1f), sunset(2f))
        assertEquals(dawn(0f), dawn(-3f))
    }

    // --- Sundown: the sun is the progress bar ---

    @Test fun `the sun sinks all session long and is gone at the end`() {
        val heights = steps.map { sunset(it).sunY }
        assertEquals(heights.distinct().sorted(), heights)
        assertTrue(sunset(0f).sunY < sunset(0f).horizon - 0.05f, "it starts above the hills")
        assertTrue(sunset(1f).sunY > sunset(1f).horizon + 0.05f, "it ends behind them")
    }

    @Test fun `stars come out as the sky darkens`() {
        assertEquals(0f, sunset(0f).stars)
        assertEquals(1f, sunset(1f).stars)
        val sky = steps.map { sunset(it).sky.first().luminance() }
        assertEquals(sky.sortedDescending(), sky)
    }

    @Test fun `a break runs the other way, from dawn to day`() {
        val heights = steps.map { dawn(it).sunY }
        assertEquals(heights.distinct().sortedDescending(), heights)
    }

    /** Everything written on the sky stays above [SKY_TEXT_LIMIT]; below it are only hills, sun and cards. */
    @Test fun `text on the sky is readable at every moment`() {
        val scenes = steps.map { "sunset $it" to sunset(it) } + steps.map { "dawn $it" to dawn(it) } + ("night" to night)
        val bad = scenes.flatMap { (name, s) ->
            (0..10).map { SKY_TEXT_LIMIT * it / 10f }.map { y -> Triple(name, y, contrast(s.onSky, s.skyAt(y))) }
        }.filter { it.third < 4.5f }
        assertTrue(bad.isEmpty(), bad.joinToString("\n"))
    }

    @Test fun `the glow around the sun never washes out the words above it`() {
        val bad = (steps.map(::sunset) + steps.map(::dawn)).flatMap { s ->
            (0..10).map { SKY_TEXT_LIMIT * it / 10f }.map { y -> Triple(s.sunY, y, contrast(s.onSky, s.behindWords(y))) }
        }.filter { it.third < 4.5f }
        assertTrue(bad.isEmpty(), bad.joinToString("\n"))
    }

    /** The celebration writes below the moon, down to the hills. */
    @Test fun `the night sky is readable all the way down`() {
        val behind = (0..10).map { night.skyAt(it / 10f) } + night.hills
        assertTrue(behind.all { contrast(night.onSky, it) >= 4.5f })
    }

    @Test fun `controls on the ground are readable`() {
        val scenes = steps.map(::sunset) + steps.map(::dawn) + night
        assertTrue(scenes.all { contrast(Color.White, it.hills.last()) >= 4.5f })
    }

    @Test
    fun `the sky grows when the words need more room`() {
        assertEquals(1f, skyStretch(textBottom = 200f, height = 900f))
        // Stretched, the words end exactly where the sun may begin.
        val stretch = skyStretch(textBottom = 300f, height = 640f)
        assertEquals(300f, 640f * stretch * SKY_TEXT_LIMIT, 0.01f)
        assertEquals(1f, skyStretch(textBottom = 0f, height = 0f))
    }
}
