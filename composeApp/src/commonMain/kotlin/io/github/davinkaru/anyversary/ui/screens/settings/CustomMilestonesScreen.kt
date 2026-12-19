/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import io.github.davinkaru.anyversary.resources.custom_reset_label
import io.github.davinkaru.anyversary.resources.custom_none_sub
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.resources.custom_intro
import io.github.davinkaru.anyversary.ui.theme.toColor
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.milestone.MilestoneDifference
import io.github.davinkaru.anyversary.core.milestone.MilestoneDifferences
import io.github.davinkaru.anyversary.core.milestone.MonthsBy
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.custom_none
import io.github.davinkaru.anyversary.resources.custom_reset
import io.github.davinkaru.anyversary.resources.custom_reset_all
import io.github.davinkaru.anyversary.resources.custom_same
import io.github.davinkaru.anyversary.resources.custom_title
import io.github.davinkaru.anyversary.resources.custom_undo
import io.github.davinkaru.anyversary.resources.custom_view
import io.github.davinkaru.anyversary.resources.diff_months_calendar
import io.github.davinkaru.anyversary.resources.diff_months_moons
import io.github.davinkaru.anyversary.resources.diff_off
import io.github.davinkaru.anyversary.resources.diff_on
import io.github.davinkaru.anyversary.resources.milestones_days
import io.github.davinkaru.anyversary.resources.milestones_months
import io.github.davinkaru.anyversary.resources.milestones_repeating
import io.github.davinkaru.anyversary.resources.milestones_sequences
import io.github.davinkaru.anyversary.resources.milestones_weeks
import io.github.davinkaru.anyversary.ui.MomentsState
import io.github.davinkaru.anyversary.ui.components.ChoicesCard
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import io.github.davinkaru.anyversary.data.trySaveAll

/**
 * The moments with milestone choices of their own: a line saying so beside a "Reset all" pill, then
 * one card per moment with its illustration, what differs ("Months by full moons"), and View (its
 * settings) and Reset at the end. Once every one is reset: "Every moment uses your defaults", with
 * Undo.
 */
@Composable
fun CustomMilestonesScreen(onBack: () -> Unit, onView: (MomentId) -> Unit) {
    val services = LocalAppServices.current
    val scope = rememberCoroutineScope()
    val settings by services.preferences.settings.collectAsState()
    val state by rememberMoments(services.moments)
    val custom = (state as? MomentsState.Loaded)?.moments?.filter { MilestoneDifferences.hasOwnChoices(it) }.orEmpty()
    // The moments as they were before the last reset, for Undo.
    var resetFrom by remember { mutableStateOf<List<Moment>>(emptyList()) }

    fun reset(moments: List<Moment>) {
        resetFrom = moments
        scope.launch {
            // When it can't be saved (a full disk), the moments keep their settings and there's nothing to undo.
            if (!services.moments.trySaveAll(moments.map { it.copy(countingIn = null, milestoneExtras = null) })) resetFrom = emptyList()
        }
    }

    SettingsPage(stringResource(Res.string.custom_title), onBack, titleSize = 24.sp) {
        if (custom.isEmpty()) {
            // Everything reset: said in a card, with a way back. Announced when it appears.
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.raised)
                    .padding(20.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(
                    stringResource(Res.string.custom_none),
                    style = TextStyle(fontFamily = frauncesText(), fontSize = 20.sp, lineHeight = 26.sp),
                    color = palette.text,
                )
                Spacer(Modifier.height(6.dp))
                Text(stringResource(Res.string.custom_none_sub), style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                if (resetFrom.isNotEmpty()) {
                    QuietButton(
                        stringResource(Res.string.custom_undo),
                        onClick = {
                            val back = resetFrom
                            resetFrom = emptyList()
                            scope.launch { if (!services.moments.trySaveAll(back)) resetFrom = back }
                        },
                        size = 14.sp,
                        underline = true,
                    )
                }
            }
            return@SettingsPage
        }
        Row(verticalAlignment = Alignment.Top) {
            Text(
                stringResource(Res.string.custom_intro),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp),
                color = palette.textOnTint,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            Spacer(Modifier.width(12.dp))
            Pill(stringResource(Res.string.custom_reset_all), filled = true, onClick = { reset(custom) })
        }
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            custom.forEach { moment ->
                val differences = MilestoneDifferences.of(moment, settings.milestones)
                ChoicesCard {
                    Column(Modifier.padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // The moment's illustration on a dark disc, as on the timeline.
                            Box(Modifier.size(36.dp).clip(CircleShape).background(palette.background), contentAlignment = Alignment.Center) {
                                moment.illustrationId?.let { id ->
                                    Illustration(id, moment.colour.toColor(), Modifier.size(30.dp).clearAndSetSemantics { }, still = true)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    moment.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.text,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Text(
                                    if (differences.isEmpty()) stringResource(Res.string.custom_same) else differences.map { describe(it) }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                    color = palette.textSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            QuietButton(stringResource(Res.string.custom_view), onClick = { onView(moment.id) }, size = 14.sp)
                            Pill(
                                stringResource(Res.string.custom_reset),
                                filled = false,
                                accessibleLabel = stringResource(Res.string.custom_reset_label, moment.title),
                                onClick = { reset(listOf(moment)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A small pill button (48 dp target, 14 sp): filled cream with ink words, or outlined with a 2 dp
 * edge. [accessibleLabel] names it more fully where the words alone would be ambiguous.
 */
@Composable
private fun Pill(text: String, filled: Boolean, onClick: () -> Unit, accessibleLabel: String? = null) {
    Box(
        Modifier
            .heightIn(min = MinTouchTarget)
            .focusRing()
            .clip(CircleShape)
            .then(if (filled) Modifier.background(palette.text) else Modifier.border(2.dp, palette.controlEdge, CircleShape))
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (accessibleLabel != null) Modifier.semantics { contentDescription = accessibleLabel } else Modifier)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Medium),
            color = if (filled) palette.background else palette.text,
            modifier = if (accessibleLabel != null) Modifier.clearAndSetSemantics { } else Modifier,
        )
    }
}

/** "Months by full moons", "Weeks on", "Days off", "Repeating numbers on". */
@Composable
private fun describe(difference: MilestoneDifference): String = when (difference) {
    is MilestoneDifference.Unit -> onOff(stringResource(if (difference.unit == CountingUnit.DAYS) Res.string.milestones_days else Res.string.milestones_weeks), difference.on)
    is MilestoneDifference.Months -> when {
        !difference.on -> onOff(stringResource(Res.string.milestones_months), false)
        difference.by == MonthsBy.FULL_MOONS -> stringResource(Res.string.diff_months_moons)
        else -> onOff(stringResource(Res.string.milestones_months), true)
    }
    is MilestoneDifference.MonthsCountedBy ->
        stringResource(if (difference.by == MonthsBy.FULL_MOONS) Res.string.diff_months_moons else Res.string.diff_months_calendar)
    is MilestoneDifference.Extra ->
        onOff(stringResource(if (difference.extra == MilestoneExtra.REPEATING) Res.string.milestones_repeating else Res.string.milestones_sequences), difference.on)
}

@Composable
private fun onOff(name: String, on: Boolean): String = stringResource(if (on) Res.string.diff_on else Res.string.diff_off, name)
