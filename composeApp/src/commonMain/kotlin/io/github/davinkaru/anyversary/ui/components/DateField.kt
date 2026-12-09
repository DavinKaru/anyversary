/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import io.github.davinkaru.anyversary.ui.haptics.LocalHaptics
import io.github.davinkaru.anyversary.ui.haptics.HapticEvent
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.setup_date_day
import io.github.davinkaru.anyversary.resources.setup_date_day_hint
import io.github.davinkaru.anyversary.resources.setup_date_field
import io.github.davinkaru.anyversary.resources.setup_date_month
import io.github.davinkaru.anyversary.resources.setup_date_no_month
import io.github.davinkaru.anyversary.resources.setup_date_optional
import io.github.davinkaru.anyversary.resources.setup_date_year
import io.github.davinkaru.anyversary.resources.setup_date_year_hint
import io.github.davinkaru.anyversary.ui.theme.palette
import org.jetbrains.compose.resources.stringResource

/** The months, as the date field names them. English only for now, like the rest of the copy. */
private val MonthNames = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

/** Every part of the date is this tall at the usual text size, so the three line up. */
private val FieldHeight = 56.dp

/**
 * A date in three parts: day, month and year, each with a short label above it and the same
 * height. The [question] ("When did you start it?") is the accessible label of every part. The
 * year is always needed; [dayOptional] lets the day be left out (we count from the 1st).
 */
@Composable
fun DateField(
    question: String,
    day: Int?,
    month: Int?,
    year: Int?,
    onChange: (day: Int?, month: Int?, year: Int?) -> Unit,
    dayOptional: Boolean,
    modifier: Modifier = Modifier,
) {
    val dayName = stringResource(Res.string.setup_date_day)
    val dayAccessible = stringResource(Res.string.setup_date_field, question, if (dayOptional) stringResource(Res.string.setup_date_optional, dayName) else dayName)
    val yearName = stringResource(Res.string.setup_date_year)
    val yearAccessible = stringResource(Res.string.setup_date_field, question, yearName)
    val dayHint = stringResource(Res.string.setup_date_day_hint)
    val yearHint = stringResource(Res.string.setup_date_year_hint)
    val monthName = stringResource(Res.string.setup_date_month)
    // Side by side normally; one under another when the text is large, so nothing is squeezed.
    val stacked = LocalDensity.current.fontScale > 1.3f
    val layout: @Composable (dayModifier: Modifier, monthModifier: Modifier, yearModifier: Modifier) -> Unit = { dm, mm, ym ->
        LabelledPart(dayName, dm) { NumberField(day, dayHint, 2, dayAccessible) { onChange(it, month, year) } }
        LabelledPart(monthName, mm) { MonthField(question, month) { onChange(day, it, year) } }
        LabelledPart(yearName, ym) { NumberField(year, yearHint, 4, yearAccessible) { onChange(day, month, it) } }
    }
    if (stacked) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            layout(Modifier.fillMaxWidth(), Modifier.fillMaxWidth(), Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            layout(Modifier.weight(0.25f), Modifier.weight(0.45f), Modifier.weight(0.30f))
        }
    }
}

/** A part's short label above it. The label is visual only: each part carries the full question. */
@Composable
private fun LabelledPart(label: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = palette.textSecondary,
            maxLines = 1,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp).clearAndSetSemantics { },
        )
        content()
    }
}

@Composable
private fun NumberField(value: Int?, hint: String, maxDigits: Int, accessible: String, onValue: (Int?) -> Unit) {
    var text by remember(value == null) { mutableStateOf(value?.toString() ?: "") }
    OutlinedTextField(
        value = text,
        onValueChange = { typed ->
            val digits = typed.filter { it.isDigit() }.take(maxDigits)
            text = digits
            onValue(digits.toIntOrNull())
        },
        placeholder = { Text(hint, color = palette.textSecondary, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.text),
        colors = fieldColours(),
        shape = FieldShape,
        modifier = Modifier.fillMaxWidth().heightIn(min = FieldHeight).semantics { contentDescription = accessible },
    )
}

@Composable
private fun MonthField(question: String, month: Int?, onMonth: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val haptics = LocalHaptics.current
    val shown = month?.let { MonthNames[it - 1] } ?: stringResource(Res.string.setup_date_no_month)
    val accessible = stringResource(Res.string.setup_date_field, question, stringResource(Res.string.setup_date_month)) +
        (month?.let { ": ${MonthNames[it - 1]}" } ?: "")
    Box {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = FieldHeight)
                .focusRing(16.dp)
                .clip(FieldShape)
                .background(palette.raised)
                .border(1.dp, palette.controlEdge, FieldShape)
                .clickable(role = Role.Button) { open = true }
                .semantics { contentDescription = accessible }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                shown,
                style = MaterialTheme.typography.bodyLarge,
                color = if (month == null) palette.textSecondary else palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MonthNames.forEachIndexed { index, name ->
                DropdownMenuItem(text = { Text(name) }, onClick = {
                    if (index + 1 != month) haptics.play(HapticEvent.TICK)
                    onMonth(index + 1)
                    open = false
                })
            }
        }
    }
}

/** Every text field's shape: 16 dp corners, as designed. */
internal val FieldShape = RoundedCornerShape(16.dp)

/**
 * Text field colours from the palette: filled with the raised surface, a 3:1 edge ([edge], or the
 * control edge), the text colour when focused.
 */
@Composable
fun fieldColours(edge: Color = palette.controlEdge) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = palette.text,
    unfocusedTextColor = palette.text,
    focusedContainerColor = palette.raised,
    unfocusedContainerColor = palette.raised,
    focusedBorderColor = palette.text,
    unfocusedBorderColor = edge,
    focusedLabelColor = palette.text,
    unfocusedLabelColor = palette.textSecondary,
    cursorColor = palette.text,
    errorBorderColor = palette.text,
)
