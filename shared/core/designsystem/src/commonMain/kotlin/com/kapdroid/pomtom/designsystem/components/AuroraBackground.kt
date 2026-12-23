package com.kapdroid.pomtom.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.kapdroid.pomtom.designsystem.resources.Res
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import org.jetbrains.compose.resources.ExperimentalResourceApi
import kotlin.math.cos
import kotlin.math.sin

/** Strength of the glow. Text is drawn on it, so PaletteContrastTest checks every theme against this. */
internal const val AURORA_ALPHA = 0.10f

@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    focus: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = PomtomTheme.colors
    val wallpaperPath = LocalWallpaperPath.current
    val backdrop = if (focus) colors.focusBackdrop else colors.backdrop
    // One call to content() for every look, so changing the theme keeps the screen's scroll position.
    val plain = backdrop.isNotEmpty() && wallpaperPath == null
    Box(modifier.fillMaxSize().background(if (plain) Brush.verticalGradient(backdrop) else SolidColor(colors.bg0))) {
        if (!plain) Aurora(wallpaperPath)
        content()
    }
}

@Composable
private fun Aurora(wallpaperPath: String?) {
    val colors = PomtomTheme.colors
    val motion = PomtomTheme.motion
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = motion.auroraDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aurora-phase",
    )
    Box(Modifier.fillMaxSize()) {
        if (wallpaperPath != null) {
            AsyncImage(
                model = wallpaperPath.asWallpaperModel(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = if (colors.isDark) 0.55f else 0.30f,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bg0.copy(alpha = if (colors.isDark) 0.75f else 0.70f)),
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val twoPi = (2.0 * kotlin.math.PI).toFloat()

            val c1 = Offset(
                x = w * (0.30f + 0.10f * cos(phase * twoPi)),
                y = h * (0.20f + 0.06f * sin(phase * twoPi)),
            )
            val c2 = Offset(
                x = w * (0.75f + 0.08f * sin(phase * twoPi + 1f)),
                y = h * (0.65f + 0.10f * cos(phase * twoPi + 1f)),
            )
            val c3 = Offset(
                x = w * (0.20f + 0.10f * cos(phase * twoPi + 2.4f)),
                y = h * (0.85f + 0.05f * sin(phase * twoPi + 2.4f)),
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.amber.copy(alpha = AURORA_ALPHA), Color.Transparent),
                    center = c1,
                    radius = w * 0.55f,
                ),
                radius = w * 0.55f,
                center = c1,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.ember.copy(alpha = AURORA_ALPHA), Color.Transparent),
                    center = c2,
                    radius = w * 0.60f,
                ),
                radius = w * 0.60f,
                center = c2,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.violet.copy(alpha = AURORA_ALPHA), Color.Transparent),
                    center = c3,
                    radius = w * 0.50f,
                ),
                radius = w * 0.50f,
                center = c3,
            )
        }
    }
}

/**
 * Resolve a wallpaper [Wallpaper.localPath] string into a URL Coil can load. Three shapes:
 *  - Already a fully-qualified URI (`file:`, `content:`, `http`) → return as-is. This
 *    covers user-imported wallpapers that came back from the file picker as content URIs
 *    or absolute file paths with the scheme already attached.
 *  - A relative compose-resource path (`files/...`) → run through [Res.getUri] to get
 *    the platform-specific URL (Android: `jar:file:.../base.apk!/composeResources/...`,
 *    iOS: a bundle file:// URL). This covers BUNDLED wallpapers shipped in the binary.
 *  - A bare absolute filesystem path → prepend `file://`. Belt-and-braces for any
 *    legacy entries that were stored without a scheme.
 */
@OptIn(ExperimentalResourceApi::class)
private fun String.asWallpaperModel(): String = when {
    startsWith("file:") || startsWith("content:") || startsWith("http") -> this
    startsWith("files/") -> Res.getUri(this)
    else -> "file://$this"
}
