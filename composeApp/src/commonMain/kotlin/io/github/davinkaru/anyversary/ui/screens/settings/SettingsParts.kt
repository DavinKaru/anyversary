/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import androidx.compose.ui.unit.TextUnit
import io.github.davinkaru.anyversary.ui.components.focusOnOpen
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import io.github.davinkaru.anyversary.ui.components.ExternalLinkGlyph
import io.github.davinkaru.anyversary.ui.components.ForwardGlyph
import io.github.davinkaru.anyversary.ui.components.MailGlyph
import io.github.davinkaru.anyversary.ui.components.IconButton
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import org.jetbrains.compose.resources.stringResource

/**
 * A settings page: a round back button and the title in Fraunces, then the page scrolling below.
 * With [fillHeight] the content is at least as tall as the page, so a `weight` spacer can push its
 * last part to the bottom.
 */
@Composable
internal fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    titleSize: TextUnit = SettingsTitleSize,
    fillHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    // The page runs to the bottom edge, behind the home indicator or gesture bar; only its content
    // keeps clear of them, so nothing ends in an empty band above them.
    Column(Modifier.fillMaxSize().background(palette.background).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
        SettingsHeader(title, onBack, titleSize)
        if (fillHeight) {
            // At least as tall as the page, so a weighted spacer can push the last part to the bottom;
            // it still scrolls when the text is large.
            BoxWithConstraints(Modifier.weight(1f)) {
                val pageHeight = maxHeight
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = pageHeight)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                        .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                ) {
                    content()
                }
            }
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                content()
                Spacer(Modifier.height(40.dp))
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
            }
        }
    }
}

/** A settings page's title size: 26 sp, or 24 for the longer Milestones pages. */
internal val SettingsTitleSize = 26.sp

/** The round back button, then the page's title in Fraunces Medium. */
@Composable
internal fun SettingsHeader(title: String, onBack: () -> Unit, titleSize: TextUnit = SettingsTitleSize) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 20.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(stringResource(Res.string.action_back), onBack, circle = true) { BackGlyph(palette.text, Modifier.size(20.dp)) }
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = titleSize, lineHeight = titleSize * 1.2f),
            color = palette.text,
            modifier = Modifier.weight(1f).focusOnOpen().semantics { heading() },
        )
    }
}

/** A group's name above its card: 13 sp, semibold, grey. */
@Composable
internal fun GroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
        color = palette.textSecondary,
        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp).semantics { heading() },
    )
}

/** A row's name, the line under it, and a value at the end, at the design's sizes. */
internal val RowTitle: TextStyle @Composable get() = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp)
internal val RowSubtitle: TextStyle @Composable get() = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp)
internal val RowValue: TextStyle @Composable get() = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp)

/** What sits at a row's end: a chevron for a page, an envelope for an email, a box and arrow for a link out. */
internal enum class RowEnd { CHEVRON, MAIL, EXTERNAL }

/**
 * A row that opens a page: its name (and a line under it), its value, a chevron; read as one button.
 * [description] replaces what's read out when the row's words don't say where it goes.
 */
@Composable
internal fun NavRow(
    title: String,
    value: String? = null,
    subtitle: String? = null,
    end: RowEnd = RowEnd.CHEVRON,
    description: String? = null,
    onClick: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        NavRowContent(title, value, subtitle, end, description, maxValueWidth = maxWidth * 0.4f, onClick = onClick)
    }
}

@Composable
private fun NavRowContent(
    title: String,
    value: String?,
    subtitle: String?,
    end: RowEnd,
    description: String?,
    maxValueWidth: Dp,
    onClick: () -> Unit,
) {
    // With a description, it's all that's read: the words under it are left out.
    val words = if (description != null) Modifier.clearAndSetSemantics { } else Modifier
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .focusRing(16.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { if (description != null) contentDescription = description }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 6.dp).then(words)) {
            Text(title, style = RowTitle, color = palette.text)
            if (subtitle != null) Text(subtitle, style = RowSubtitle, color = palette.textSecondary)
        }
        if (value != null) {
            Spacer(Modifier.width(12.dp))
            // At most 40% of the row, so a long value wraps rather than squeezing the name; no weight,
            // so the value and chevron always sit against the row's end like the other rows.
            Text(
                value,
                style = RowValue,
                color = palette.textSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = maxValueWidth).then(words),
            )
        }
        Spacer(Modifier.width(10.dp))
        val glyph = Modifier.size(16.dp).clearAndSetSemantics { }
        when (end) {
            RowEnd.CHEVRON -> ForwardGlyph(palette.textSecondary, glyph)
            RowEnd.MAIL -> MailGlyph(palette.textSecondary, Modifier.size(18.dp).clearAndSetSemantics { })
            RowEnd.EXTERNAL -> ExternalLinkGlyph(palette.textSecondary, glyph)
        }
    }
}

/** A row that only shows something: its name and value, read as one. */
@Composable
internal fun ValueRow(title: String, value: String, subtitle: String? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics(mergeDescendants = true) { }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(title, style = RowTitle, color = palette.text)
            if (subtitle != null) Text(subtitle, style = RowSubtitle, color = palette.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Text(value, style = RowValue, color = palette.textSecondary, textAlign = TextAlign.End)
    }
}
