/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.core.milestone.MilestoneCadence
import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import io.github.davinkaru.anyversary.core.milestone.MilestoneSize
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import io.github.davinkaru.anyversary.core.moment.MilestoneKind
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.milestones_always
import io.github.davinkaru.anyversary.resources.milestones_anniversaries
import io.github.davinkaru.anyversary.resources.milestones_count_in
import io.github.davinkaru.anyversary.resources.milestones_days
import io.github.davinkaru.anyversary.resources.milestones_extras
import io.github.davinkaru.anyversary.resources.milestones_extras_note
import io.github.davinkaru.anyversary.resources.milestones_full_moons
import io.github.davinkaru.anyversary.resources.milestones_full_moons_hint
import io.github.davinkaru.anyversary.resources.milestones_kinds
import io.github.davinkaru.anyversary.resources.milestones_months
import io.github.davinkaru.anyversary.resources.milestones_preview
import io.github.davinkaru.anyversary.resources.milestones_preview_note
import io.github.davinkaru.anyversary.resources.milestones_preview_notifies
import io.github.davinkaru.anyversary.resources.milestones_preview_quiet
import io.github.davinkaru.anyversary.resources.milestones_repeating
import io.github.davinkaru.anyversary.resources.milestones_repeating_hint
import io.github.davinkaru.anyversary.resources.milestones_round
import io.github.davinkaru.anyversary.resources.milestones_round_hint
import io.github.davinkaru.anyversary.resources.milestones_sequences
import io.github.davinkaru.anyversary.resources.milestones_sequences_hint
import io.github.davinkaru.anyversary.resources.milestones_weeks
import io.github.davinkaru.anyversary.resources.milestones_years_always
import io.github.davinkaru.anyversary.ui.theme.palette
import org.jetbrains.compose.resources.stringResource

/**
 * The three groups of milestone choices: Count in (days, weeks, months; years always), Kinds of
 * milestones (anniversaries always; round numbers) and Extras (full moons, repeating numbers,
 * sequences). Used for the app's defaults in Settings › Milestones, and (from Phase 6c) for one
 * moment's own choices.
 */
@Composable
fun MilestoneChoices(rules: MilestoneRules, onChange: (MilestoneRules) -> Unit, modifier: Modifier = Modifier) {
    fun withUnit(unit: CountingUnit, on: Boolean) = rules.copy(units = if (on) rules.units + unit else rules.units - unit)
    fun withKind(kind: MilestoneKind, on: Boolean) = rules.copy(kinds = if (on) rules.kinds + kind else rules.kinds - kind)
    fun withExtra(extra: MilestoneExtra, on: Boolean) = rules.copy(extras = if (on) rules.extras + extra else rules.extras - extra)

    Column(modifier) {
        GroupTitle(stringResource(Res.string.milestones_count_in))
        SwitchRow(stringResource(Res.string.milestones_days), null, CountingUnit.DAYS in rules.units) { onChange(withUnit(CountingUnit.DAYS, it)) }
        SwitchRow(stringResource(Res.string.milestones_weeks), null, CountingUnit.WEEKS in rules.units) { onChange(withUnit(CountingUnit.WEEKS, it)) }
        SwitchRow(stringResource(Res.string.milestones_months), null, CountingUnit.MONTHS in rules.units) { onChange(withUnit(CountingUnit.MONTHS, it)) }
        Note(stringResource(Res.string.milestones_years_always))

        GroupTitle(stringResource(Res.string.milestones_kinds))
        StaticRow(stringResource(Res.string.milestones_anniversaries), stringResource(Res.string.milestones_always))
        SwitchRow(stringResource(Res.string.milestones_round), stringResource(Res.string.milestones_round_hint), rules.roundNumbers) {
            onChange(withKind(MilestoneKind.ROUND, it))
        }

        GroupTitle(stringResource(Res.string.milestones_extras))
        Note(stringResource(Res.string.milestones_extras_note))
        SwitchRow(stringResource(Res.string.milestones_full_moons), stringResource(Res.string.milestones_full_moons_hint), rules.fullMoons) {
            onChange(withUnit(CountingUnit.FULL_MOONS, it))
        }
        SwitchRow(stringResource(Res.string.milestones_repeating), stringResource(Res.string.milestones_repeating_hint), rules.repeating) {
            onChange(withExtra(MilestoneExtra.REPEATING, it))
        }
        SwitchRow(stringResource(Res.string.milestones_sequences), stringResource(Res.string.milestones_sequences_hint), rules.sequences) {
            onChange(withExtra(MilestoneExtra.SEQUENCES, it))
        }
    }
}

/**
 * The day milestones from 5,000 to 10,000 under [rules]: filled ones notify, outlined ones show
 * quietly on the timeline. Each is announced with which it is, not only by its look.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MilestonePreview(rules: MilestoneRules, colour: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    val counts = remember(rules) {
        generateSequence(MilestoneCadence.nextAfter(CountingUnit.DAYS, 4_999, rules)) { MilestoneCadence.nextAfter(CountingUnit.DAYS, it, rules) }
            .takeWhile { it <= 10_000 }
            .toList()
    }
    Column(modifier) {
        GroupTitle(stringResource(Res.string.milestones_preview))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            counts.forEach { count ->
                val label = MomentWording.count(CountingUnit.DAYS, count)
                val notifies = MilestoneCadence.sizeOf(CountingUnit.DAYS, count) == MilestoneSize.BIG
                val spoken = stringResource(if (notifies) Res.string.milestones_preview_notifies else Res.string.milestones_preview_quiet, label)
                Box(
                    Modifier
                        .clip(CircleShape)
                        .then(if (notifies) Modifier.background(colour) else Modifier.border(1.5.dp, palette.controlEdge, CircleShape))
                        .semantics { contentDescription = spoken }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (notifies) palette.background else palette.text)
                }
            }
        }
        Note(stringResource(Res.string.milestones_preview_note))
    }
}

@Composable
private fun GroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = palette.text,
        modifier = Modifier.padding(top = 24.dp, bottom = 6.dp).semantics { heading() },
    )
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, modifier = Modifier.padding(vertical = 6.dp))
}

/** A row with a switch: the whole row is the touch target (at least 48 dp), read as a switch. */
@Composable
private fun SwitchRow(title: String, hint: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .focusRing(12.dp)
            .clip(RoundedCornerShape(12.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.text)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.clearAndSetSemantics { },
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.background,
                checkedTrackColor = palette.text,
                checkedBorderColor = palette.text,
                uncheckedThumbColor = palette.controlEdge,
                uncheckedTrackColor = palette.background,
                uncheckedBorderColor = palette.controlEdge,
            ),
        )
    }
}

/** A row that can't be changed: "Anniversaries · Always". */
@Composable
private fun StaticRow(title: String, value: String) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = MinTouchTarget).semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.text, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
}
