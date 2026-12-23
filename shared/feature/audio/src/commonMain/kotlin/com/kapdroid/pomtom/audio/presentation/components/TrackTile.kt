package com.kapdroid.pomtom.audio.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kapdroid.pomtom.audio.presentation.TrackRow
import com.kapdroid.pomtom.designsystem.components.SoundBadge
import com.kapdroid.pomtom.designsystem.components.soundColors
import com.kapdroid.pomtom.designsystem.components.soundIcon
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.softCard

/**
 * Tapping the tile picks the sound for focus sessions; the play button only previews it.
 * A coloured tile by day, a row with a coloured icon in the night theme.
 */
@Composable
fun TrackTile(row: TrackRow, onToggle: () -> Unit, onSelect: () -> Unit, onDelete: (() -> Unit)?) {
    val name = row.track.displayName
    val problem = row.state.errorMessage
    val actions: @Composable (Color, Color) -> Unit = { tint, plate ->
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove $name", tint = tint)
            }
        }
        IconButton(onClick = onToggle) {
            Box(Modifier.size(36.dp).background(plate, CircleShape), contentAlignment = Alignment.Center) {
                Icon(
                    if (row.state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (row.state.isPlaying) "Stop preview of $name" else "Preview $name",
                    tint = tint,
                )
            }
        }
    }
    if (PomtomTheme.colors.sky) {
        SoundRow(row.track.id, name, row.isFocusAudio, onSelect, problem, actions)
        return
    }
    val (light, deep) = soundColors(row.track.id)
    val shape = PomtomTheme.shapes.card
    Column(
        Modifier
            // The outline stands off the tile, so it reads on any of the colours.
            .then(if (row.isFocusAudio) Modifier.border(3.dp, PomtomTheme.colors.ink, RoundedCornerShape(28.dp)) else Modifier)
            .padding(5.dp)
            .clip(shape)
            // Fully deep where the name starts, which is what keeps the white text readable.
            .background(Brush.verticalGradient(0f to light, 0.5f to deep, 1f to deep))
            .selectable(selected = row.isFocusAudio, role = Role.RadioButton, onClick = onSelect)
            .fillMaxWidth()
            .heightIn(min = 116.dp)
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(soundIcon(row.track.id), contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            Spacer(Modifier.weight(1f))
            actions(Color.White, Color.Black.copy(alpha = 0.22f))
        }
        Text(
            problem ?: name,
            Modifier.padding(end = 10.dp),
            style = if (problem == null) PomtomTheme.typography.bodyEmphasis else PomtomTheme.typography.caption,
            color = Color.White,
            // Large text wraps some names; reserving the line keeps neighbours the same height.
            minLines = if (LocalDensity.current.fontScale > 1.15f) 2 else 1,
            maxLines = if (problem == null) 2 else 4,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SilenceTile(picked: Boolean, onSelect: () -> Unit) = SoundRow(null, "Silence", picked, onSelect)

@Composable
private fun SoundRow(
    trackId: String?,
    name: String,
    picked: Boolean,
    onSelect: () -> Unit,
    error: String? = null,
    actions: @Composable (tint: Color, plate: Color) -> Unit = { _, _ -> },
) {
    val colors = PomtomTheme.colors
    val text = if (picked) colors.surface else colors.ink
    Row(
        Modifier
            .fillMaxWidth()
            .softCard()
            .then(if (picked) Modifier.background(colors.ink) else Modifier)
            .selectable(selected = picked, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 64.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SoundBadge(trackId)
        Column(Modifier.weight(1f)) {
            Text(name, style = PomtomTheme.typography.bodyEmphasis, color = text)
            if (error != null) Text(error, style = PomtomTheme.typography.caption, color = text)
        }
        Row { actions(text, text.copy(alpha = 0.14f)) }
    }
}
