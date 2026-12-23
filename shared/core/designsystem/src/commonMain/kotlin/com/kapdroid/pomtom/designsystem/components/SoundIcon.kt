package com.kapdroid.pomtom.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** One picture per bundled sound; the user's own files share a note, and no sound is a muted speaker. */
fun soundIcon(trackId: String?): ImageVector = when (trackId) {
    null -> Icons.AutoMirrored.Outlined.VolumeOff
    "bundled_lofi" -> Icons.Outlined.Headphones
    "bundled_storm" -> Icons.Outlined.Thunderstorm
    "bundled_forest" -> Icons.Outlined.Forest
    "bundled_ocean" -> Icons.Outlined.Waves
    "bundled_cafe" -> Icons.Outlined.LocalCafe
    "bundled_fire" -> Icons.Outlined.LocalFireDepartment
    "bundled_piano" -> Icons.Outlined.Piano
    "bundled_vinyl" -> Icons.Outlined.Album
    else -> Icons.Outlined.MusicNote
}

/** Each sound's own gradient, light to deep. White text is readable on the deep end. */
fun soundColors(trackId: String?): Pair<Color, Color> = when (trackId) {
    null -> Color(0xFF9A98B8) to Color(0xFF5B5980)
    "bundled_lofi" -> Color(0xFFC99BFF) to Color(0xFF7546C9)
    "bundled_storm" -> Color(0xFF8FA6FF) to Color(0xFF4655D6)
    "bundled_forest" -> Color(0xFF8FCF7A) to Color(0xFF2C7A50)
    "bundled_ocean" -> Color(0xFF6FD3DE) to Color(0xFF1F74A3)
    "bundled_cafe" -> Color(0xFFE3B184) to Color(0xFF8F5636)
    "bundled_fire" -> Color(0xFFFFA55C) to Color(0xFFC7402B)
    "bundled_piano" -> Color(0xFFAAB2DC) to Color(0xFF555D99)
    "bundled_vinyl" -> Color(0xFFFF9DBE) to Color(0xFFBF3F73)
    else -> Color(0xFFB7BDF0) to Color(0xFF4E4A9C)
}

/** A sound's icon on its own colours. */
@Composable
fun SoundBadge(trackId: String?, size: Dp = 44.dp) {
    val (light, deep) = soundColors(trackId)
    Box(
        Modifier.size(size).background(Brush.linearGradient(listOf(light, deep)), RoundedCornerShape(size * 0.36f)),
        contentAlignment = Alignment.Center,
    ) { Icon(soundIcon(trackId), contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.52f)) }
}

/** Dancing bars next to a sound that is playing. */
@Composable
fun PlayingBars(color: Color, modifier: Modifier = Modifier) {
    val beat by rememberInfiniteTransition(label = "bars").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1_600, easing = LinearEasing)), label = "beat",
    )
    Canvas(modifier.size(width = 34.dp, height = 20.dp)) {
        val bar = size.width / 11
        repeat(6) { i ->
            val h = size.height * (0.55f + 0.4f * sin((beat + i * 0.29f) * 2 * PI.toFloat()))
            drawRoundRect(color, Offset(i * bar * 2, (size.height - h) / 2), Size(bar, h), CornerRadius(bar / 2))
        }
    }
}
