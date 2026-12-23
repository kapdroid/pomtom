package com.kapdroid.pomtom.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kapdroid.pomtom.designsystem.resources.Res
import com.kapdroid.pomtom.designsystem.resources.figtree
import com.kapdroid.pomtom.designsystem.resources.gabarito
import org.jetbrains.compose.resources.Font

@Immutable
data class PomtomTypography(
    val display: TextStyle,
    val title: TextStyle,
    val titleSans: TextStyle,
    val body: TextStyle,
    val bodyEmphasis: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val timer: TextStyle,
)

val LocalPomtomTypography = staticCompositionLocalOf<PomtomTypography> {
    error("PomtomTypography not provided. Wrap your composable in PomtomTheme.")
}

/** Gabarito is round and bold; Figtree is lighter, for text on the sky. Both are variable fonts. */
@Composable
internal fun pomtomTypography(sky: Boolean): PomtomTypography {
    val file = if (sky) Res.font.figtree else Res.font.gabarito
    val family = FontFamily(
        Font(file, FontWeight.Medium),
        Font(file, FontWeight.SemiBold),
        Font(file, FontWeight.Bold),
    )
    return PomtomTypography(
        display = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 38.sp,
            lineHeight = 42.sp,
            letterSpacing = (-0.8).sp,
        ),
        title = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 25.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.3).sp,
        ),
        titleSans = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
        ),
        body = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        ),
        bodyEmphasis = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        ),
        label = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 18.sp,
        ),
        caption = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 17.sp,
        ),
        timer = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            // Equal-width digits, so the time doesn't wobble as it counts.
            fontFeatureSettings = "tnum",
            fontSize = 76.sp,
            lineHeight = 80.sp,
            letterSpacing = (-1.5).sp,
        ),
    )
}

internal fun PomtomTypography.toMaterialTypography(): Typography = Typography(
    displayLarge = display,
    displayMedium = display.copy(fontSize = 40.sp, lineHeight = 46.sp),
    displaySmall = title.copy(fontSize = 32.sp, lineHeight = 38.sp),
    headlineLarge = title,
    headlineMedium = title.copy(fontSize = 24.sp, lineHeight = 30.sp),
    headlineSmall = titleSans.copy(fontSize = 20.sp, lineHeight = 26.sp),
    titleLarge = titleSans.copy(fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = titleSans,
    titleSmall = label.copy(fontSize = 14.sp),
    bodyLarge = body.copy(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = body,
    bodySmall = body.copy(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = label.copy(fontSize = 14.sp),
    labelMedium = label,
    labelSmall = caption,
)
