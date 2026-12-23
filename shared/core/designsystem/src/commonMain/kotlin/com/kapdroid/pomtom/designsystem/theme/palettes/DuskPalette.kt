package com.kapdroid.pomtom.designsystem.theme.palettes

import androidx.compose.ui.graphics.Color
import com.kapdroid.pomtom.designsystem.theme.PomtomColors

val DuskPalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFF0E0C14),
    bg1 = Color(0xFF16131F),
    bg2 = Color(0xFF1E1A2B),
    bg3 = Color(0xFF2A2538),
    surface = Color(0xFF1E1A2B),
    surface2 = Color(0xFF2A2538),
    cream = Color(0xFF1E1A2B),
    ink = Color(0xFFFAF7F0),
    ink2 = Color(0xFFC7C0B0),
    ink3 = Color(0xFF898495),
    amber = Color(0xFFF59E3A),
    ember = Color(0xFFE85D2C),
    rose = Color(0xFFF4B8A0),
    sage = Color(0xFF9FB89C),
    violet = Color(0xFFA48CF0),
    onAccent = Color(0xFF14111B),
    isDark = true,
)

val PaperPalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFFFAF7F0),
    bg1 = Color(0xFFF2EDE0),
    bg2 = Color(0xFFEDE4CF),
    bg3 = Color(0xFFE3D8BE),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFFAF7F0),
    cream = Color(0xFFEDE4CF),
    ink = Color(0xFF14111B),
    ink2 = Color(0xFF5A5466),
    ink3 = Color(0xFF676273),
    amber = Color(0xFFF59E3A),
    ember = Color(0xFFE85D2C),
    rose = Color(0xFFF4B8A0),
    sage = Color(0xFF9FB89C),
    violet = Color(0xFFA48CF0),
    onAccent = Color(0xFF14111B),
    isDark = false,
    accentText = Color(0xFF895A2B),
)

val ForestPalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFF0C1410),
    bg1 = Color(0xFF11201A),
    bg2 = Color(0xFF182C25),
    bg3 = Color(0xFF223A30),
    surface = Color(0xFF182C25),
    surface2 = Color(0xFF223A30),
    cream = Color(0xFF182C25),
    ink = Color(0xFFF3F0E4),
    ink2 = Color(0xFFC0C5B6),
    ink3 = Color(0xFF8B9388),
    amber = Color(0xFFF1B143),
    ember = Color(0xFFE07A3B),
    rose = Color(0xFFF4B8A0),
    sage = Color(0xFF9FB89C),
    violet = Color(0xFFA48CF0),
    onAccent = Color(0xFF11201A),
    isDark = true,
)

val RosePalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFF1B1117),
    bg1 = Color(0xFF24161E),
    bg2 = Color(0xFF301B27),
    bg3 = Color(0xFF402333),
    surface = Color(0xFF301B27),
    surface2 = Color(0xFF402333),
    cream = Color(0xFF301B27),
    ink = Color(0xFFF8EFEC),
    ink2 = Color(0xFFC6B6B5),
    ink3 = Color(0xFF9B858F),
    amber = Color(0xFFF49265),
    ember = Color(0xFFE85D2C),
    rose = Color(0xFFF4B8A0),
    sage = Color(0xFFB8A5C5),
    violet = Color(0xFFA48CF0),
    onAccent = Color(0xFF1B1117),
    isDark = true,
)

/**
 * Mocha — deep coffee dark theme. Warm espresso brown background with caramel-gold
 * brand accent (replacing the usual amber). Reads as a leather library or a corner
 * espresso bar — warm, contained, slightly indulgent. Distinct from Dusk (cool
 * purple), Forest (cool green), Rose (cool pink) because the entire palette is
 * unambiguously warm — the surfaces, the ink, even the secondaries lean ochre/olive.
 */
val MochaPalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFF1A0F08),
    bg1 = Color(0xFF241710),
    bg2 = Color(0xFF30201A),
    bg3 = Color(0xFF3F2E26),
    surface = Color(0xFF30201A),
    surface2 = Color(0xFF3F2E26),
    cream = Color(0xFF30201A),
    ink = Color(0xFFF8E9D6),
    ink2 = Color(0xFFC5B299),
    ink3 = Color(0xFF9D8A73),
    amber = Color(0xFFD4A05D),
    ember = Color(0xFFB67A38),
    rose = Color(0xFFE5A684),
    sage = Color(0xFFB0A074),
    violet = Color(0xFFB59E80),
    onAccent = Color(0xFF1A0F08),
    isDark = true,
)

/**
 * Carbon — pure monochrome. No color cast anywhere — every token is on the grayscale
 * axis. The "amber" brand accent is white, "ember" is silver — the gradient is a
 * white-to-silver fade. Brutalist tech-minimalism: think the New York Times reader,
 * or a high-contrast IDE. The visual departure that distinguishes it from every
 * other theme is the absence of any hue at all.
 */
val CarbonPalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFF0A0A0A),
    bg1 = Color(0xFF161616),
    bg2 = Color(0xFF1F1F1F),
    bg3 = Color(0xFF2D2D2D),
    surface = Color(0xFF1F1F1F),
    surface2 = Color(0xFF2D2D2D),
    cream = Color(0xFF1F1F1F),
    ink = Color(0xFFFAFAFA),
    ink2 = Color(0xFFB0B0B0),
    ink3 = Color(0xFF898989),
    amber = Color(0xFFFAFAFA),
    ember = Color(0xFFC0C0C0),
    rose = Color(0xFFB8B8B8),
    sage = Color(0xFFA0A0A0),
    violet = Color(0xFF888888),
    onAccent = Color(0xFF0A0A0A),
    isDark = true,
)

/**
 * Sakura — cherry blossom light theme. Pink-white background with cherry-pink brand
 * accent (replacing amber) and deep wine ink. The most visually distinct light
 * theme — Paper is neutral warm, Sakura is unambiguously pink. Spring/garden vibe.
 * Secondary accents stay light-warm (peach rose, soft moss sage) so they harmonize
 * rather than fight the pink dominant.
 */
val SakuraPalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFFFFF5F7),
    bg1 = Color(0xFFFCE9EC),
    bg2 = Color(0xFFF5D5DC),
    bg3 = Color(0xFFECC0C9),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFFFF5F7),
    cream = Color(0xFFF5D5DC),
    ink = Color(0xFF4A1F2C),
    ink2 = Color(0xFF724955),
    ink3 = Color(0xFF7A5661),
    amber = Color(0xFFE89B9F),
    ember = Color(0xFFDE8496),
    rose = Color(0xFFF4B8A0),
    sage = Color(0xFFB5C5A0),
    violet = Color(0xFFC4A0CF),
    onAccent = Color(0xFF4A1F2C),
    isDark = false,
    accentText = Color(0xFF864E58),
)

/**
 * Tomato: warm cream, one tomato red, and dark cherry ink.
 * The accent gradient is nearly flat on purpose, so buttons read as one solid colour.
 */
val TomatoPalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFFFFF4EC),
    bg1 = Color(0xFFFFEADD),
    bg2 = Color(0xFFFFE3D4),
    bg3 = Color(0xFFF9CFBA),
    surface = Color(0xFFFFFBF7),
    surface2 = Color(0xFFFFE3D4),
    cream = Color(0xFFFFE3D4),
    ink = Color(0xFF3A120B),
    ink2 = Color(0xFF6B3A2F),
    ink3 = Color(0xFF85574C),
    amber = Color(0xFFCF3620),
    ember = Color(0xFFBF2F1B),
    rose = Color(0xFFB8406A),
    sage = Color(0xFF4B7347),
    violet = Color(0xFF7650A8),
    onAccent = Color(0xFFFFF8F2),
    isDark = false,
    accentText = Color(0xFFB92C18),
)

/** Night: plum black with a single peach glow. */
val NightPalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFF15111C),
    bg1 = Color(0xFF1D1727),
    bg2 = Color(0xFF231C2E),
    bg3 = Color(0xFF372C47),
    surface = Color(0xFF231C2E),
    surface2 = Color(0xFF372C47),
    cream = Color(0xFF231C2E),
    ink = Color(0xFFF6EEF8),
    ink2 = Color(0xFFCFC4D8),
    ink3 = Color(0xFFAFA3BA),
    amber = Color(0xFFFF9A62),
    ember = Color(0xFFFF8148),
    rose = Color(0xFFF4A3B5),
    sage = Color(0xFF9CC7A0),
    violet = Color(0xFFB59CF2),
    onAccent = Color(0xFF33150A),
    isDark = true,
)

/** Ripe, the default in light mode: periwinkle air, indigo ink and one tomato red. */
val RipePalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFFE3E7FF),
    bg1 = Color(0xFFD9DEFF),
    bg2 = Color(0xFFD3D9FF),
    bg3 = Color(0xFFC3CCFF),
    surface = Color(0xFFFAFAFF),
    surface2 = Color(0xFFE6E8FC),
    cream = Color(0xFFFAFAFF),
    ink = Color(0xFF26215E),
    ink2 = Color(0xFF474380),
    ink3 = Color(0xFF4F4A85),
    amber = Color(0xFFD9304A),
    ember = Color(0xFFC4233F),
    rose = Color(0xFFB8406A),
    sage = Color(0xFF2F7A4E),
    violet = Color(0xFF6A50B8),
    onAccent = Color(0xFFFFFFFF),
    isDark = false,
    accentText = Color(0xFFA61C36),
    backdrop = listOf(Color(0xFFF4F1FF), Color(0xFFD9DEFF), Color(0xFFC3CCFF)),
    focusBackdrop = listOf(Color(0xFFFFF1EC), Color(0xFFFFD9DA), Color(0xFFD3CBFF)),
)

/** Sundown, the default when the phone is in dark mode: the sky just after sunset, with peach light. */
val SundownPalette: PomtomColors = PomtomColors(
    bg0 = Color(0xFF2B2C73),
    bg1 = Color(0xFF3A3278),
    bg2 = Color(0xFF433B88),
    bg3 = Color(0xFF5C4590),
    surface = Color(0xFF3F3880),
    surface2 = Color(0xFF4B4390),
    cream = Color(0xFF3F3880),
    ink = Color(0xFFFFF9F4),
    ink2 = Color(0xFFE4DDF8),
    ink3 = Color(0xFFCFC6EC),
    amber = Color(0xFFFFD0AC),
    ember = Color(0xFFFFAE8C),
    rose = Color(0xFFF4A3C0),
    sage = Color(0xFF9ED8B4),
    violet = Color(0xFFC7ADF5),
    onAccent = Color(0xFF3B1C4E),
    isDark = true,
    accentText = Color(0xFFFFC3A0),
    backdrop = listOf(Color(0xFF1F2060), Color(0xFF3C347F), Color(0xFF5C4590)),
    sky = true,
)
