package com.kapdroid.pomtom.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.util.softCard

/** The top of a screen: an optional way back, its name, and at most one action. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Text(title, Modifier.weight(1f).semantics { heading() }, style = PomtomTheme.typography.title, color = PomtomTheme.colors.ink)
        trailing()
    }
}

/** A round button with just an icon, for going back or closing. */
@Composable
fun IconPill(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick, Modifier.softCard(CircleShape).size(48.dp)) {
        Icon(icon, contentDescription = label, tint = PomtomTheme.colors.ink)
    }
}

/** A small action next to a title. [solid] is for the one that finishes the screen. */
@Composable
fun PillButton(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    busy: Boolean = false,
    solid: Boolean = false,
) {
    val colors = PomtomTheme.colors
    val content = (if (solid) colors.surface else colors.ink).copy(alpha = if (enabled || solid) 1f else 0.6f)
    Row(
        Modifier
            .then(if (solid) Modifier.clip(CircleShape).background(colors.ink.copy(alpha = if (enabled) 1f else 0.55f)) else Modifier.softCard(CircleShape))
            .clickable(enabled = enabled && !busy, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = content, strokeWidth = 2.dp)
        else if (icon != null) Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
        Text(label, style = PomtomTheme.typography.label, color = content)
    }
}

/** A few choices in one pill, one of them on. */
@Composable
fun <T> ChoicePills(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val colors = PomtomTheme.colors
    Row(modifier.fillMaxWidth().softCard(CircleShape).padding(4.dp)) {
        options.forEach { option ->
            val on = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .then(if (on) Modifier.background(colors.ink) else Modifier)
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(option) }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Side by side there is room for 1.3x; beyond that words would break in half.
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.3f))) {
                    Text(label(option), maxLines = 1, softWrap = false, style = PomtomTheme.typography.label, color = if (on) colors.surface else colors.ink2, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Something went wrong, in words, until dismissed. */
@Composable
fun ErrorStrip(message: String?, onDismiss: () -> Unit) {
    if (message.isNullOrBlank()) return
    Row(
        Modifier.fillMaxWidth().softCard(PomtomTheme.shapes.chip).padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(message, Modifier.weight(1f).padding(vertical = 10.dp), style = PomtomTheme.typography.label, color = PomtomTheme.colors.accentText)
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = PomtomTheme.colors.accentText)
        }
    }
}

/** Asks before something that can't be undone. */
@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, cancel: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    MessageDialog(title, text, confirm, onConfirm, onCancel) {
        TextButton(onCancel) { Text(cancel, style = PomtomTheme.typography.bodyEmphasis, color = PomtomTheme.colors.ink2) }
    }
}

@Composable
fun MessageDialog(title: String, text: String, button: String, onButton: () -> Unit, onDismiss: () -> Unit = onButton, other: (@Composable () -> Unit)? = null) {
    val colors = PomtomTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onButton) { Text(button, style = PomtomTheme.typography.bodyEmphasis, color = colors.accentText) } },
        dismissButton = other,
        title = { Text(title, style = PomtomTheme.typography.title, color = colors.ink) },
        text = { Text(text, style = PomtomTheme.typography.body, color = colors.ink2) },
        shape = PomtomTheme.shapes.card,
        containerColor = colors.surface,
    )
}

/** The picture of a switch. The row around it is what gets tapped and read out. */
@Composable
fun Toggle(checked: Boolean) {
    val colors = PomtomTheme.colors
    val slide by animateDpAsState(if (checked) 22.dp else 0.dp, label = "toggle")
    Box(
        Modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(CircleShape)
            .background(if (checked) colors.amber else colors.ink3.copy(alpha = 0.35f))
            .padding(4.dp),
    ) { Box(Modifier.offset(x = slide).size(22.dp).background(if (checked) colors.onAccent else colors.surface, CircleShape)) }
}
