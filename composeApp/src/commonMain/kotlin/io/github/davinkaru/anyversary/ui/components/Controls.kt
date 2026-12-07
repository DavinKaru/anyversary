/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.ui.theme.palette

/** The smallest touch target for any control: 48 dp (Android), which also meets iOS's 44 pt. */
val MinTouchTarget: Dp = 48.dp

/**
 * The visible focus outline for keyboard, switch access and D-pad users: 2 dp in the text colour
 * with a 3 dp gap around the control. Put it before the modifier that makes the control focusable
 * (`clickable`, `selectable`, `toggleable`). [cornerRadius] follows the control's own shape.
 */
fun Modifier.focusRing(cornerRadius: Dp = 999.dp): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val colour = palette.text
    this
        .onFocusChanged { focused = it.isFocused || it.hasFocus }
        .drawWithContent {
            drawContent()
            if (focused) {
                val gap = 3.dp.toPx()
                val stroke = 2.dp.toPx()
                val inset = gap + stroke / 2
                val radius = (cornerRadius.toPx() + inset).coerceAtMost((size.minDimension / 2) + inset)
                drawRoundRect(
                    color = colour,
                    topLeft = Offset(-inset, -inset),
                    size = Size(size.width + inset * 2, size.height + inset * 2),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(stroke),
                )
            }
        }
}

/**
 * The full-width primary button: a pill in [colour] (cream by default, or a moment's colour on its
 * own screens) with dark text, after an optional [leading] glyph. At least 52 dp tall, and taller when the text size grows.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colour: Color = palette.text,
    contentColour: Color = palette.background,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .focusRing()
            .clip(CircleShape)
            .background(colour)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        leading?.invoke()
        Text(text, style = MaterialTheme.typography.titleMedium, color = contentColour, textAlign = TextAlign.Center)
    }
}

/** A full-width outlined pill, as important as the primary button but quieter. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    edge: Color = palette.controlEdge,
    contentColour: Color = palette.text,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .focusRing()
            .clip(CircleShape)
            .border(1.5.dp, edge, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = contentColour, textAlign = TextAlign.Center)
    }
}

/** A text button with a full 48 dp target, however small its words look. */
@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colour: Color = palette.text,
    accessibleLabel: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .defaultMinSize(minWidth = MinTouchTarget, minHeight = MinTouchTarget)
            .focusRing(12.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (accessibleLabel != null) Modifier.semantics { contentDescription = accessibleLabel } else Modifier)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = colour)
        trailing?.invoke()
    }
}

/** A round 48 dp button holding a glyph, named for screen readers by [label]. */
@Composable
fun IconButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, glyph: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .size(MinTouchTarget)
            .focusRing()
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { glyph() }
}

/**
 * One answer among several (an owner, an occasion): a pill with a 3:1 edge, filled in [colour]
 * when chosen. Use inside a `selectableGroup()`.
 */
@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colour: Color = palette.text,
) {
    Row(
        modifier = modifier
            .heightIn(min = MinTouchTarget)
            .focusRing()
            .clip(CircleShape)
            .then(if (selected) Modifier.background(colour) else Modifier.border(1.5.dp, palette.controlEdge, CircleShape))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            CheckGlyph(palette.background, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
            color = if (selected) palette.background else palette.text,
        )
    }
}

/**
 * Short segments showing where the person is in a set of steps, announced as "Step 2 of 5". It
 * shows steps, not progress towards a milestone (there are no progress bars for milestones).
 */
@Composable
fun StepSegments(current: Int, total: Int, colour: Color, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics { contentDescription = label; stateDescription = label },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(total) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (index <= current) colour else palette.controlEdge.copy(alpha = 0.5f)),
            )
        }
    }
}

/** Page dots, the current one long, announced by [label] ("Page 1 of 4"). Edges meet 3:1. */
@Composable
fun PageDots(current: Int, total: Int, colour: Color, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            Box(
                Modifier
                    .height(6.dp)
                    .width(if (index == current) 20.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (index == current) colour else palette.controlEdge),
            )
        }
    }
}

/** A card shape used across the setup flow. */
fun cardShape(radius: Dp = 20.dp): Shape = RoundedCornerShape(radius)
