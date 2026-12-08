/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import io.github.davinkaru.anyversary.ui.components.focusOnOpen
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_back
import io.github.davinkaru.anyversary.ui.components.BackGlyph
import io.github.davinkaru.anyversary.ui.components.ForwardGlyph
import io.github.davinkaru.anyversary.ui.components.IconButton
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import org.jetbrains.compose.resources.stringResource

/** A settings page: a round back button and the title in Fraunces, then the page scrolling below. */
@Composable
internal fun SettingsPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(palette.background).safeDrawingPadding()) {
        SettingsHeader(title, onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            content()
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
internal fun SettingsHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.clip(CircleShape).background(palette.raised).border(1.dp, palette.hairline, CircleShape)) {
            IconButton(stringResource(Res.string.action_back), onBack) { BackGlyph(palette.text, Modifier.size(22.dp)) }
        }
        Spacer(Modifier.width(16.dp))
        Text(
            title,
            style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
            color = palette.text,
            modifier = Modifier.weight(1f).focusOnOpen().semantics { heading() },
        )
    }
}

/** A group's name above its card. */
@Composable
internal fun GroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = palette.textSecondary,
        modifier = Modifier.padding(start = 8.dp, top = 20.dp, bottom = 8.dp).semantics { heading() },
    )
}

/** A row that opens a page: its name (and a line under it), its value, a chevron; read as one button. */
@Composable
internal fun NavRow(title: String, value: String? = null, subtitle: String? = null, onClick: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        NavRowContent(title, value, subtitle, maxValueWidth = maxWidth * 0.4f, onClick = onClick)
    }
}

@Composable
private fun NavRowContent(title: String, value: String?, subtitle: String?, maxValueWidth: Dp, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .focusRing(16.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.text)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
        if (value != null) {
            Spacer(Modifier.width(12.dp))
            // At most 40% of the row, so a long value wraps rather than squeezing the name; no weight,
            // so the value and chevron always sit against the row's end like the other rows.
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = maxValueWidth),
            )
        }
        Spacer(Modifier.width(12.dp))
        ForwardGlyph(palette.textSecondary, Modifier.size(18.dp).clearAndSetSemantics { })
    }
}

/** A row that only shows something: its name and value, read as one. */
@Composable
internal fun ValueRow(title: String, value: String, subtitle: String? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics(mergeDescendants = true) { }.padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.text)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = palette.textSecondary, textAlign = TextAlign.End)
    }
}
