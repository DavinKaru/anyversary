/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.search_clear
import io.github.davinkaru.anyversary.ui.theme.palette
import org.jetbrains.compose.resources.stringResource

/**
 * The one search field the app uses, as the design draws it: a 48 dp pill on the raised surface
 * with a 3:1 edge, a magnifying glass, 15 sp text with the placeholder as its hint, and a "Clear
 * search" button while there's something to clear. [label] names it for screen readers. Every
 * search bar goes through this, so they all look alike.
 */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp, color = palette.text)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(palette.text),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .focusRing()
            .clip(CircleShape)
            .background(palette.raised)
            .border(1.dp, palette.controlEdge, CircleShape)
            .semantics { contentDescription = label },
        decorationBox = { field ->
            Row(Modifier.padding(start = 16.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                SearchGlyph(palette.textSecondary, Modifier.size(18.dp).clearAndSetSemantics { })
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
                    if (value.isEmpty()) Text(placeholder, style = textStyle, color = palette.textSecondary, maxLines = 1)
                    field()
                }
                if (value.isNotEmpty()) {
                    IconButton(stringResource(Res.string.search_clear), onClick = { onValueChange("") }) {
                        CloseGlyph(palette.textSecondary, Modifier.size(16.dp))
                    }
                } else {
                    Spacer(Modifier.width(14.dp))
                }
            }
        },
    )
}
