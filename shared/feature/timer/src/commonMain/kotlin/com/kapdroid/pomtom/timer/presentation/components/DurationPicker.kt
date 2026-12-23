package com.kapdroid.pomtom.timer.presentation.components

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import kotlin.time.Duration

@Composable
fun DurationPicker(
    options: List<Duration>,
    selected: Duration,
    onSelected: (Duration) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PomtomTheme.colors
    val pillShape = RoundedCornerShape(percent = 50)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(pillShape)
            .background(colors.surface)
            .border(width = 1.dp, color = colors.ink3.copy(alpha = 0.30f), shape = pillShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { duration ->
            val isSelected = duration == selected
            Box(
                modifier = Modifier
                    .weight(if (isSelected) 1.5f else 1f)
                    .height(48.dp)
                    .clip(pillShape)
                    .background(
                        if (isSelected) Brush.horizontalGradient(listOf(colors.amber, colors.ember))
                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)),
                    )
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelected(duration) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    // Only the chosen one spells out the unit, so five lengths fit with large text too.
                    text = if (isSelected) "${duration.inWholeMinutes} min" else "${duration.inWholeMinutes}",
                    modifier = Modifier.semantics { contentDescription = "${duration.inWholeMinutes} minutes" },
                    maxLines = 1,
                    softWrap = false,
                    style = PomtomTheme.typography.label,
                    color = if (isSelected) colors.onAccent else colors.ink2,
                )
            }
        }
    }
}
