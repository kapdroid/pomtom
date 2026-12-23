package com.kapdroid.pomtom.settings

import com.kapdroid.pomtom.designsystem.theme.palettes.RipePalette
import com.kapdroid.pomtom.designsystem.theme.palettes.SundownPalette
import com.kapdroid.pomtom.designsystem.theme.palettes.TomatoPalette
import com.kapdroid.pomtom.domain.entity.AppTheme
import com.kapdroid.pomtom.domain.entity.CompanionType
import com.kapdroid.pomtom.settings.presentation.palette
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemePaletteTest {
    @Test fun `a new install is Ripe by day and Sundown at night`() {
        assertEquals(RipePalette, AppTheme.Default.palette(systemDark = false))
        assertEquals(SundownPalette, AppTheme.Default.palette(systemDark = true))
    }

    @Test fun `a theme picked by hand ignores the phone's dark mode`() {
        AppTheme.entries.filter { it != AppTheme.AUTO }.forEach { assertEquals(it.palette(false), it.palette(true), it.name) }
    }

    @Test fun `every theme looks different`() {
        val picked = AppTheme.entries.filter { it != AppTheme.AUTO }
        assertEquals(picked.size, picked.map { it.palette(false) }.toSet().size)
    }

    @Test fun `someone who chose Tomato keeps it after the update`() {
        assertEquals(TomatoPalette, AppTheme.fromIdOrDefault("TOMATO").palette(systemDark = true))
        assertEquals(AppTheme.AUTO, AppTheme.fromIdOrDefault("a theme from the future"))
    }

    @Test fun `the tomato is the companion unless another was picked`() = assertEquals(CompanionType.TOMATO, CompanionType.Default)
}
