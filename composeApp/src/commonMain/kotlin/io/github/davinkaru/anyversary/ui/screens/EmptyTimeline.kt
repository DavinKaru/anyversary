/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.empty_body
import io.github.davinkaru.anyversary.resources.empty_chip_birthday
import io.github.davinkaru.anyversary.resources.empty_chip_shared
import io.github.davinkaru.anyversary.resources.empty_chip_started
import io.github.davinkaru.anyversary.resources.empty_headline
import io.github.davinkaru.anyversary.resources.empty_today
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * The timeline before any moment has been added: the "Today" marker, an invitation, and quick-start
 * chips that open setup with the kind already chosen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmptyTimeline(today: LocalDate, padding: PaddingValues, onAdd: (MomentKind) -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // "Today · 6 Dec 2026" on a horizontal line.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(1.dp).background(palette.hairline))
            Box(
                Modifier.clip(CircleShape).border(1.dp, palette.controlEdge, CircleShape).padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(stringResource(Res.string.empty_today, shortDate(today)), style = MaterialTheme.typography.labelLarge, color = palette.text)
            }
            Box(Modifier.weight(1f).height(1.dp).background(palette.hairline))
        }
        Spacer(Modifier.height(32.dp))
        Text(
            stringResource(Res.string.empty_headline),
            style = TextStyle(fontFamily = frauncesText(), fontSize = 30.sp, lineHeight = 38.sp),
            color = palette.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(Res.string.empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickStart(stringResource(Res.string.empty_chip_birthday), MomentColour.ROSE) { onAdd(MomentKind.BIRTHDAY) }
            QuickStart(stringResource(Res.string.empty_chip_started), MomentColour.AMBER) { onAdd(MomentKind.STARTED) }
            QuickStart(stringResource(Res.string.empty_chip_shared), MomentColour.LILAC) { onAdd(MomentKind.ANNIVERSARY) }
        }
    }
}

/** A quick-start chip with a dot in the kind's colour (the colour belongs to the moment it starts). */
@Composable
private fun QuickStart(text: String, colour: MomentColour, onClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = MinTouchTarget)
            .focusRing()
            .clip(CircleShape)
            .border(1.5.dp, palette.controlEdge, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(colour.toColor()))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = palette.text)
    }
}

private val ShortMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** "6 Dec 2026". */
internal fun shortDate(date: LocalDate): String = "${date.day} ${ShortMonths[date.month.ordinal]} ${date.year}"

/** Today's date, read once for the screen. */
@Composable
internal fun rememberToday(today: () -> LocalDate): LocalDate = remember { today() }
