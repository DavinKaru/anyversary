/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import io.github.davinkaru.anyversary.ui.haptics.tickingSelectable
import io.github.davinkaru.anyversary.ui.haptics.tickingSwitch
import androidx.compose.ui.unit.Dp
import io.github.davinkaru.anyversary.resources.milestones_just_added
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.sp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.milestone.MilestoneCadence
import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import io.github.davinkaru.anyversary.core.milestone.MonthsBy
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.milestones_count_in
import io.github.davinkaru.anyversary.resources.milestones_days
import io.github.davinkaru.anyversary.resources.milestones_extras
import io.github.davinkaru.anyversary.resources.milestones_extras_note
import io.github.davinkaru.anyversary.resources.milestones_full_moons
import io.github.davinkaru.anyversary.resources.milestones_months
import io.github.davinkaru.anyversary.resources.milestones_months_by
import io.github.davinkaru.anyversary.resources.milestones_months_calendar
import io.github.davinkaru.anyversary.resources.milestones_months_calendar_note
import io.github.davinkaru.anyversary.resources.milestones_months_moons_note
import io.github.davinkaru.anyversary.resources.milestones_notify_link
import io.github.davinkaru.anyversary.resources.milestones_notify_note
import io.github.davinkaru.anyversary.resources.milestones_repeating
import io.github.davinkaru.anyversary.resources.milestones_repeating_hint
import io.github.davinkaru.anyversary.resources.milestones_sequences
import io.github.davinkaru.anyversary.resources.milestones_sequences_hint
import io.github.davinkaru.anyversary.resources.milestones_weeks
import io.github.davinkaru.anyversary.resources.milestones_years_always
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * The milestone choices: Count in (days, weeks, months, with "Count months by: The calendar ·
 * Full moons" while months are on; years, anniversaries and round numbers always), then Extras
 * (repeating numbers, sequences). Used for the app's defaults (Settings › Milestones) and for one
 * moment's own choices. [hint] gives each unit's next milestone ("10,000 days in 12 days");
 * switches take [accent] (the moment's colour on a moment's own screen).
 */
@Composable
fun MilestoneChoices(
    rules: MilestoneRules,
    onChange: (MilestoneRules) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = palette.text,
    hint: (CountingUnit) -> String? = { null },
) {
    Column(modifier) {
        GroupTitle(stringResource(Res.string.milestones_count_in))
        Note(stringResource(Res.string.milestones_years_always))
        Spacer(Modifier.height(8.dp))
        ChoicesCard {
            SwitchRow(stringResource(Res.string.milestones_days), hint(CountingUnit.DAYS), CountingUnit.DAYS in rules.units, accent) {
                onChange(rules.withUnit(CountingUnit.DAYS, it))
            }
            RowDivider()
            SwitchRow(stringResource(Res.string.milestones_weeks), hint(CountingUnit.WEEKS), CountingUnit.WEEKS in rules.units, accent) {
                onChange(rules.withUnit(CountingUnit.WEEKS, it))
            }
            RowDivider()
            val monthsUnit = if (rules.monthsBy == MonthsBy.FULL_MOONS) CountingUnit.FULL_MOONS else CountingUnit.MONTHS
            SwitchRow(stringResource(Res.string.milestones_months), hint(monthsUnit), rules.months, accent) {
                onChange(rules.withMonths(it))
            }
            if (rules.months) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                    val monthsBy = stringResource(Res.string.milestones_months_by)
                    // Read through the choices, which carry the question.
                    Text(
                        monthsBy,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = palette.textSecondary,
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                    Spacer(Modifier.height(6.dp))
                    Segmented(
                        options = listOf(
                            MonthsBy.CALENDAR to stringResource(Res.string.milestones_months_calendar),
                            MonthsBy.FULL_MOONS to stringResource(Res.string.milestones_full_moons),
                        ),
                        selected = rules.monthsBy,
                        accent = accent,
                        label = monthsBy,
                        gap = 6.dp,
                        onSelect = { onChange(rules.withMonths(true, it)) },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(
                            if (rules.monthsBy == MonthsBy.FULL_MOONS) Res.string.milestones_months_moons_note else Res.string.milestones_months_calendar_note,
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = palette.textSecondary,
                    )
                }
            }
        }

        GroupTitle(stringResource(Res.string.milestones_extras))
        Note(stringResource(Res.string.milestones_extras_note))
        Spacer(Modifier.height(8.dp))
        ChoicesCard {
            SwitchRow(stringResource(Res.string.milestones_repeating), stringResource(Res.string.milestones_repeating_hint), rules.repeating, accent) {
                onChange(rules.withExtra(MilestoneExtra.REPEATING, it))
            }
            RowDivider()
            SwitchRow(stringResource(Res.string.milestones_sequences), stringResource(Res.string.milestones_sequences_hint), rules.sequences, accent) {
                onChange(rules.withExtra(MilestoneExtra.SEQUENCES, it))
            }
        }
    }
}

/**
 * The next milestone in [unit] for [moment] counted under [rules], as a hint: "10,000 days in 12
 * days", "1,500 weeks in 2028". Null for a unit that's off (years are always on).
 */
fun milestoneHint(moment: Moment, rules: MilestoneRules, engine: MilestoneEngine, today: LocalDate, unit: CountingUnit): String? {
    if (unit != CountingUnit.YEARS && unit !in rules.units) return null
    val counted = moment.copy(countingIn = rules.countingIn, milestoneExtras = rules.extras)
    val next = engine.nextMilestone(counted, today, unit) ?: return null
    val what = next.value?.let { MomentWording.count(next.unit, it) } ?: MomentWording.milestoneLine(moment, next)
    return "$what ${MomentWording.soonOrYear(today, next.date)}"
}

/** How many rows the coming-up card shows. */
const val COMING_UP_ROWS = 5

/**
 * The sticky "Coming up for Sam" card: the next [COMING_UP_ROWS] milestones of [moment] under
 * [rules], in date order. A unit or extra just switched on is guaranteed a row (its first
 * milestone, in place of the last one if need be), briefly tinted so the change is easy to see.
 * Under the list: which of these notify is set in Notifications ([onOpenNotifications]).
 */
@Composable
fun MilestonesComingUp(
    title: String,
    moment: Moment,
    rules: MilestoneRules,
    engine: MilestoneEngine,
    today: LocalDate,
    accent: Color,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var previous by remember { mutableStateOf(rules) }
    var fresh by remember { mutableStateOf<List<Milestone>>(emptyList()) }
    val counted = remember(moment, rules) { moment.copy(countingIn = rules.countingIn, milestoneExtras = rules.extras) }
    LaunchedEffect(rules) {
        if (rules == previous) return@LaunchedEffect
        val turnedOn = buildList {
            (rules.units - previous.units).forEach { unit -> engine.nextMilestone(counted, today, unit)?.let(::add) }
            (rules.extras - previous.extras).forEach { extra -> firstWith(counted, engine, today, extra)?.let(::add) }
        }
        previous = rules
        fresh = turnedOn
        if (turnedOn.isNotEmpty()) {
            delay(2_500)
            fresh = emptyList()
        }
    }
    val rows = remember(counted, fresh) {
        var next = today
        val base = buildList {
            repeat(COMING_UP_ROWS) {
                val milestone = engine.nextMilestone(counted, next) ?: return@buildList
                add(milestone)
                next = milestone.date
            }
        }
        val guaranteed = fresh.filter { f -> base.none { it.date == f.date } }
        (base.dropLast(guaranteed.size.coerceAtMost(base.size)) + guaranteed).sortedBy { it.date }
    }

    val shape = RoundedCornerShape(20.dp)
    val justAdded = stringResource(Res.string.milestones_just_added)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(10.dp, shape)
            .clip(shape)
            // A shade lighter than the cards around it, leaning to the accent.
            .background(accent.copy(alpha = 0.06f).compositeOver(palette.raised))
            .border(1.dp, accent.copy(alpha = 0.25f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = accent,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(4.dp))
        // Announced as it changes; a row just switched on says so.
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            rows.forEach { milestone ->
                val tinted = fresh.any { it.date == milestone.date }
                val background by animateColorAsState(
                    if (tinted) accent.copy(alpha = 0.12f) else Color.Transparent,
                    animationSpec = io.github.davinkaru.anyversary.ui.theme.motionSpec(tween(400)),
                    label = "fresh",
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(background)
                        .semantics(mergeDescendants = true) { if (tinted) stateDescription = justAdded }
                        .padding(vertical = 5.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(accent).clearAndSetSemantics { })
                    Spacer(Modifier.width(10.dp))
                    Text(
                        milestone.value?.let { MomentWording.count(milestone.unit, it) } ?: MomentWording.milestoneLine(moment, milestone),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                        color = palette.text,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        MomentWording.monthYear(milestone.date),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                        color = palette.textSecondary,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val link = stringResource(Res.string.milestones_notify_link)
        val note = stringResource(Res.string.milestones_notify_note, link)
        val at = note.indexOf(link)
        Text(
            buildAnnotatedString {
                if (at < 0) {
                    append(note)
                } else {
                    append(note.substring(0, at))
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = "notifications",
                            styles = TextLinkStyles(SpanStyle(color = palette.text, textDecoration = TextDecoration.Underline)),
                        ) { onOpenNotifications() },
                    ) { append(link) }
                    append(note.substring(at + link.length))
                }
            },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
            color = palette.textSecondary,
        )
    }
}

/** The first milestone after [today] that's a repeating number or a sequence, as [extra] says. */
private fun firstWith(moment: Moment, engine: MilestoneEngine, today: LocalDate, extra: MilestoneExtra): Milestone? {
    var after = today
    repeat(400) {
        val next = engine.nextMilestone(moment, after) ?: return null
        val matches = next.counts.any { count ->
            val value = count.value ?: return@any false
            if (extra == MilestoneExtra.REPEATING) MilestoneCadence.isRepeating(value) else MilestoneCadence.isSequence(value)
        }
        if (matches) return next
        after = next.date
    }
    return null
}

@Composable
private fun GroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
        color = palette.textSecondary,
        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 2.dp).semantics { heading() },
    )
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
        color = palette.textSecondary,
        modifier = Modifier.padding(start = 4.dp),
    )
}

/**
 * A group of settings rows on one rounded card ([CardCorner] corners), with hairlines between them.
 * The card clips its rows, so each row draws its focus outline inside itself (`focusRing(inside =
 * CardCorner)`).
 */
@Composable
fun ChoicesCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCorner))
            .background(palette.raised)
            .border(1.dp, palette.hairline, RoundedCornerShape(CardCorner)),
    ) { content() }
}

/** The corners of a [ChoicesCard]. */
val CardCorner: Dp = 20.dp

@Composable
fun RowDivider() {
    HorizontalDivider(thickness = 1.dp, color = palette.hairline)
}

/**
 * A row with a switch: the whole row is the touch target (at least 48 dp), read as a switch. [inCard]
 * is false for a row on its own, outside a [ChoicesCard].
 */
@Composable
fun SwitchRow(title: String, hint: String?, checked: Boolean, accent: Color = palette.text, inCard: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            // In a card, which clips, its outline is drawn inside it.
            .focusRing(16.dp, inside = if (inCard) CardCorner else null)
            .tickingSwitch(value = checked, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp), color = palette.text)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp), color = palette.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        AppSwitch(checked, accent, Modifier.clearAndSetSemantics { })
    }
}

/**
 * The app's switch, as the design draws it: a 52 × 32 dp track with a 2 dp edge and a 24 dp knob
 * in both states (Material's off knob is smaller, so it's given empty thumb content to keep it full
 * size). Off: a clear track showing the card through, edge and knob in the 3:1 control edge. On:
 * the track in [accent], the knob in the page's dark ink. The row around it is what's tapped.
 */
@Composable
fun AppSwitch(checked: Boolean, accent: Color, modifier: Modifier = Modifier) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        modifier = modifier,
        thumbContent = { Spacer(Modifier.size(SwitchDefaults.IconSize)) },
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.background,
            checkedTrackColor = accent,
            checkedBorderColor = accent,
            uncheckedThumbColor = palette.controlEdge,
            uncheckedTrackColor = Color.Transparent,
            uncheckedBorderColor = palette.controlEdge,
        ),
    )
}

/**
 * What a choice is read as, when it isn't just its visible label: with its group's name ("Distances
 * in: Kilometres"), or its full name in place of a short label.
 */
private fun choiceDescription(group: String?, spoken: String?, visible: String): String? = when {
    group != null -> "$group: ${spoken ?: visible}"
    spoken != null -> spoken
    else -> null
}

/**
 * Two or three choices side by side in a pill, the chosen one filled; read as radio buttons. With a
 * [label] (the row's or question's name), each choice is read with it: "Distances in: Kilometres".
 * [spoken] gives each choice's full name when its visible label is short ("km").
 */
@Composable
fun <T> Segmented(
    options: List<Pair<T, String>>,
    selected: T,
    accent: Color,
    modifier: Modifier = Modifier.fillMaxWidth(),
    label: String? = null,
    spoken: Map<T, String> = emptyMap(),
    gap: Dp = 3.dp,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.background)
            // A 3:1 edge, as every control's is (the design's hairline edge is too faint).
            .border(1.dp, palette.controlEdge, RoundedCornerShape(14.dp))
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        // The pill clips, and a chosen neighbour would draw over an outline around a choice: so
        // each choice's outline is drawn inside it.
        options.forEach { (value, optionLabel) ->
            val on = value == selected
            val description = choiceDescription(label, spoken[value], optionLabel)
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = MinTouchTarget)
                    .focusRing(11.dp, inside = 11.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (on) accent else Color.Transparent)
                    .tickingSelectable(selected = on, onClick = { onSelect(value) })
                    .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    optionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = if (on) palette.background else palette.text,
                    textAlign = TextAlign.Center,
                    // Read once, through the choice's description, when it has one.
                    modifier = if (description != null) Modifier.clearAndSetSemantics { } else Modifier,
                )
            }
        }
    }
}
