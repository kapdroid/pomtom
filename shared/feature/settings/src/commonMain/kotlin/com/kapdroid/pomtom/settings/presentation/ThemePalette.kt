package com.kapdroid.pomtom.settings.presentation

import com.kapdroid.pomtom.designsystem.theme.PomtomColors
import com.kapdroid.pomtom.designsystem.theme.palettes.CarbonPalette
import com.kapdroid.pomtom.designsystem.theme.palettes.DuskPalette
import com.kapdroid.pomtom.designsystem.theme.palettes.ForestPalette
import com.kapdroid.pomtom.designsystem.theme.palettes.MochaPalette
import com.kapdroid.pomtom.designsystem.theme.palettes.NightPalette
import com.kapdroid.pomtom.designsystem.theme.palettes.PaperPalette
import com.kapdroid.pomtom.designsystem.theme.palettes.RipePalette
import com.kapdroid.pomtom.designsystem.theme.palettes.RosePalette
import com.kapdroid.pomtom.designsystem.theme.palettes.SakuraPalette
import com.kapdroid.pomtom.designsystem.theme.palettes.SundownPalette
import com.kapdroid.pomtom.designsystem.theme.palettes.TomatoPalette
import com.kapdroid.pomtom.domain.entity.AppTheme

fun AppTheme.palette(systemDark: Boolean): PomtomColors = when (this) {
    AppTheme.AUTO -> if (systemDark) SundownPalette else RipePalette
    AppTheme.RIPE -> RipePalette
    AppTheme.SUNDOWN -> SundownPalette
    AppTheme.TOMATO -> TomatoPalette
    AppTheme.NIGHT -> NightPalette
    AppTheme.DUSK -> DuskPalette
    AppTheme.PAPER -> PaperPalette
    AppTheme.FOREST -> ForestPalette
    AppTheme.ROSE -> RosePalette
    AppTheme.MOCHA -> MochaPalette
    AppTheme.CARBON -> CarbonPalette
    AppTheme.SAKURA -> SakuraPalette
}

internal val AppTheme.label: String get() = name.lowercase().replaceFirstChar(Char::uppercase)
