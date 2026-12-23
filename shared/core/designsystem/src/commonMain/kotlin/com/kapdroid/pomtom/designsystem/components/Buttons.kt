package com.kapdroid.pomtom.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme

private val LIP = 5.dp

/** The main action on a screen: it stands proud of the page and sinks when pressed. */
@Composable
fun ChunkyButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    inkFill: Boolean = false,
) {
    val colors = PomtomTheme.colors
    val content = if (inkFill) colors.surface else colors.onAccent
    Raised(
        fill = if (inkFill) listOf(colors.ink, colors.ink) else listOf(colors.amber, colors.ember),
        shape = PomtomTheme.shapes.button,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = content)
            Text(label, style = PomtomTheme.typography.titleSans, color = content, textAlign = TextAlign.Center)
        }
    }
}

/** A round control. The [primary] one is raised; the others are flat. */
@Composable
fun RoundButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    fill: Color,
    content: Color,
    size: Dp = 56.dp,
    primary: Boolean = false,
) {
    val named = Modifier.semantics { contentDescription = label }
    if (primary) {
        Raised(listOf(fill, fill), CircleShape, onClick, enabled = true, modifier = named) {
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.42f))
            }
        }
    } else {
        Box(
            named.size(size).clip(CircleShape).background(fill).clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.45f)) }
    }
}

@Composable
private fun Raised(
    fill: List<Color>,
    shape: Shape,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val sink by animateDpAsState(if (pressed) LIP - 1.dp else 0.dp, label = "sink")
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(touch, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            // The lip: the same shape, darker, peeking out below.
            .padding(top = LIP)
            .background(lerp(fill.last(), Color.Black, 0.28f), shape),
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier.offset(y = sink - LIP).clip(shape).background(Brush.verticalGradient(fill)),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}
