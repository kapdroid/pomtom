package com.kapdroid.pomtom.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.kapdroid.pomtom.designsystem.components.AURORA_ALPHA
import com.kapdroid.pomtom.designsystem.components.soundColors
import com.kapdroid.pomtom.designsystem.theme.PomtomColors
import com.kapdroid.pomtom.designsystem.theme.palettes.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** WCAG AA for body text is 4.5:1. Every theme has to meet it on every surface text sits on. */
class PaletteContrastTest {
    private val palettes = mapOf(
        "Dusk" to DuskPalette, "Paper" to PaperPalette, "Forest" to ForestPalette, "Rose" to RosePalette,
        "Mocha" to MochaPalette, "Carbon" to CarbonPalette, "Sakura" to SakuraPalette,
        "Tomato" to TomatoPalette, "Night" to NightPalette, "Ripe" to RipePalette, "Sundown" to SundownPalette,
    )

    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun check(pairs: (PomtomColors) -> List<Triple<String, Color, Color>>) {
        val bad = palettes.flatMap { (name, p) ->
            pairs(p).filter { (_, fg, bg) -> contrast(fg, bg) < 4.5f }.map { (what, fg, bg) -> "$name $what ${contrast(fg, bg)}" }
        }
        assertTrue(bad.isEmpty(), bad.joinToString("\n"))
    }

    private fun PomtomColors.backgrounds() = mapOf("bg0" to bg0, "bg1" to bg1, "bg2" to bg2, "surface" to surface, "cream" to cream)

    @Test fun `text is readable on every background`() = check { p ->
        listOf("ink" to p.ink, "ink2" to p.ink2, "ink3" to p.ink3, "accentText" to p.accentText)
            .flatMap { (t, c) -> p.backgrounds().map { (b, bg) -> Triple("$t on $b", c, bg) } }
    }

    /** Text sits straight on the background's coloured glow, so the brightest point counts. */
    @Test fun `text is readable on the glow`() = check { p ->
        listOf("ink2" to p.ink2, "ink3" to p.ink3, "accentText" to p.accentText).flatMap { (t, c) ->
            listOf("amber" to p.amber, "ember" to p.ember, "violet" to p.violet)
                .map { (g, glow) -> Triple("$t on $g glow", c, glow.copy(alpha = AURORA_ALPHA).compositeOver(p.bg0)) }
        }
    }

    @Test fun `labels on accent buttons are readable`() = check { p ->
        listOf("amber" to p.amber, "ember" to p.ember, "rose" to p.rose, "sage" to p.sage, "violet" to p.violet)
            .map { (name, bg) -> Triple("onAccent on $name", p.onAccent, bg) }
    }

    /** Selected pills, switches and the profile card draw the card colour on ink. */
    @Test fun `inverted labels are readable`() = check { p -> listOf(Triple("surface on ink", p.surface, p.ink)) }

    /** Ripe and Sundown paint a gradient behind the whole screen, and text sits anywhere on it. */
    @Test fun `text is readable all the way down the backdrop`() = check { p ->
        listOf("ink" to p.ink, "ink2" to p.ink2, "ink3" to p.ink3, "accentText" to p.accentText).flatMap { (t, c) ->
            (p.backdrop + p.focusBackdrop).mapIndexed { i, bg -> Triple("$t on backdrop $i", c, bg) }
        }
    }

    @Test fun `sound tiles carry a readable white name`() {
        val ids = listOf("lofi", "storm", "forest", "ocean", "cafe", "fire", "piano", "vinyl").map { "bundled_$it" } + "my file" + null
        val bad = ids.filter { contrast(Color.White, soundColors(it).second) < 4.5f }
        assertTrue(bad.isEmpty(), "unreadable: $bad")
        assertEquals(ids.size, ids.map(::soundColors).toSet().size, "every sound needs its own colour")
    }

    @Test fun `every colour is opaque`() {
        val bad = palettes.filterValues { p ->
            (p.backgrounds().values + listOf(p.surface, p.ink, p.ink2, p.ink3, p.amber, p.ember)).any { it.alpha != 1f }
        }
        assertTrue(bad.isEmpty(), "see-through colours in ${bad.keys}")
    }
}
