/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.ui.launch.landingPill
import io.github.davinkaru.anyversary.ui.launch.LocalLaunch
import io.github.davinkaru.anyversary.ui.launch.LaunchSequence
import io.github.davinkaru.anyversary.ui.launch.LaunchKind
import io.github.davinkaru.anyversary.ui.launch.LaunchEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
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
 * The timeline before any moment has been added: the thread down the left, the "Today" marker on
 * it, an invitation, and quick-start chips that open setup with the kind already chosen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmptyTimeline(today: LocalDate, padding: PaddingValues, onAdd: (MomentKind) -> Unit, onTodayPlaced: ((Offset) -> Unit)? = null) {
    val launch = LocalLaunch.current
    val thread = palette.raised
    Column(
        Modifier
            .fillMaxSize()
            // The thread runs the full height, under the header and the fog too.
            .drawBehind { drawLine(thread, Offset(33.dp.toPx(), 0f), Offset(33.dp.toPx(), size.height), 2.dp.toPx()) }
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        // "Today · 6 Dec 2026" on the thread, with a line running to the right.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.empty_today, shortDate(today)),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
                color = palette.background,
                // As the app opens, today's moment lands where the thread crosses this pill.
                modifier = Modifier
                    .landingPill(onTodayPlaced, threadFromLeft = 9.dp)
                    .clip(CircleShape)
                    .background(palette.text)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f).height(1.dp).background(palette.controlEdge))
        }
        Spacer(Modifier.height(22.dp))
        Column(Modifier.padding(start = 28.dp)) {
            Text(
                stringResource(Res.string.empty_headline),
                style = TextStyle(fontFamily = frauncesText(), fontSize = 30.sp, lineHeight = 35.sp),
                color = palette.text,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(Res.string.empty_body),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp),
                color = palette.textOnTint,
            )
            Spacer(Modifier.height(22.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // As the app opens, the chips fade in after today's moment has landed, one by one.
                QuickStart(stringResource(Res.string.empty_chip_birthday), MomentColour.ROSE, Modifier.arrivesAfterLanding(launch, 0)) { onAdd(MomentKind.BIRTHDAY) }
                QuickStart(stringResource(Res.string.empty_chip_started), MomentColour.AMBER, Modifier.arrivesAfterLanding(launch, 1)) { onAdd(MomentKind.STARTED) }
                QuickStart(stringResource(Res.string.empty_chip_shared), MomentColour.LILAC, Modifier.arrivesAfterLanding(launch, 2)) { onAdd(MomentKind.ANNIVERSARY) }
            }
        }
    }
}

/**
 * A quick-start chip tinted in the kind's colour, with a dot of it (the colour belongs to the moment
 * it starts). Its edge stays the control edge, so the chip reads as a control at 3:1.
 */
@Composable
private fun QuickStart(text: String, colour: MomentColour, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tint = colour.toColor()
    Row(
        modifier
            .heightIn(min = MinTouchTarget)
            .focusRing()
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.12f))
            .border(1.5.dp, palette.controlEdge, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal), color = palette.text)
    }
}

/** A quick-start chip's fade as the app opens: from 0.7 s, each 80 ms after the last, over 0.35 s. */
private fun Modifier.arrivesAfterLanding(launch: LaunchSequence, order: Int): Modifier = graphicsLayer {
    alpha = launch.progress(LaunchKind.HOME, 700f + 80f * order, 350f, LaunchEasing.Ease)
}

private val ShortMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** "6 Dec 2026". */
internal fun shortDate(date: LocalDate): String = "${date.day} ${ShortMonths[date.month.ordinal]} ${date.year}"

/** Today's date, read once for the screen. */
@Composable
internal fun rememberToday(today: () -> LocalDate): LocalDate = remember { today() }
