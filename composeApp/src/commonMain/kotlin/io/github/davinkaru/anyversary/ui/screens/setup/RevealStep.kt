/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.setup

import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import io.github.davinkaru.anyversary.ui.components.RowDivider
import io.github.davinkaru.anyversary.ui.factUnits
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import io.github.davinkaru.anyversary.resources.reveal_extras_dismiss
import io.github.davinkaru.anyversary.resources.reveal_extras_link
import io.github.davinkaru.anyversary.resources.reveal_extras_tip
import io.github.davinkaru.anyversary.ui.components.CloseGlyph
import io.github.davinkaru.anyversary.ui.components.IconButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import io.github.davinkaru.anyversary.resources.reveal_show_earlier
import io.github.davinkaru.anyversary.ui.components.QuietButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.card.MomentCards
import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.perspective.PerspectiveFacts
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.reveal_first_remembrance
import io.github.davinkaru.anyversary.resources.reveal_next_remembrance
import io.github.davinkaru.anyversary.resources.reveal_next_up
import io.github.davinkaru.anyversary.resources.reveal_passed
import io.github.davinkaru.anyversary.resources.reveal_remembrance_note
import io.github.davinkaru.anyversary.resources.reveal_see_timeline
import io.github.davinkaru.anyversary.ui.components.CheckGlyph
import io.github.davinkaru.anyversary.ui.components.PerspectiveDeck
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.numberStyle
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.stringResource

/**
 * The reveal after adding a moment: its sentence with the number in the middle, read as one; then,
 * for most moments, the perspective deck, the milestones already passed (oldest first) and the
 * next one. A remembrance gets a quiet note and its next remembrance day instead.
 */
@Composable
internal fun RevealStep(momentId: MomentId, onSeeTimeline: () -> Unit, onOpenMilestones: () -> Unit) {
    val services = LocalAppServices.current
    val moment by produceState<Moment?>(null, momentId) { value = services.moments.get(momentId) }
    val shown = moment ?: return
    val today = remember { services.reminders.today() }
    val engine = services.reminders.milestones
    val colour = shown.colour.toColor()
    val remembrance = shown.kind == MomentKind.REMEMBRANCE

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            val days = remember(shown) { engine.countAt(shown, CountingUnit.DAYS, today) ?: 0L }
            // A remembrance before its first remembrance day: "We’ll remember Nana on 6 October each year."
            val firstYear = remember(shown) { MomentCards.firstYear(shown, engine, today) }
            val sentence = remember(shown, days) { MomentWording.reveal(shown, days, firstYear) }
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = sentence.sentence; heading() }) {
                if (sentence.lead.isNotEmpty()) {
                    Text(sentence.lead, style = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 28.sp), color = palette.text)
                }
                Text(
                    sentence.number,
                    style = numberStyle().copy(fontSize = 68.sp, lineHeight = 72.sp),
                    // A remembrance's number is never in a bright colour.
                    color = if (remembrance) palette.text else colour,
                )
                Text(sentence.rest, style = TextStyle(fontFamily = frauncesText(), fontSize = 24.sp, lineHeight = 30.sp), color = palette.text)
            }

            if (remembrance) {
                Text(stringResource(Res.string.reveal_remembrance_note), style = MaterialTheme.typography.bodyLarge, color = palette.textOnTint)
                engine.nextMilestone(shown, today, CountingUnit.YEARS)?.let { next ->
                    NextCard(
                        stringResource(if (firstYear) Res.string.reveal_first_remembrance else Res.string.reveal_next_remembrance),
                        next,
                        today,
                        accent = null,
                    )
                }
            } else {
                factUnits()?.let { units ->
                    val deck = remember(shown, units) { PerspectiveFacts().deck(shown, today, units) }
                    PerspectiveDeck(deck, colour)
                }
                // Newest first: the three most recent, then the rest on request.
                val passed = remember(shown) { engine.passedMilestones(shown, today).sortedByDescending { it.date } }
                // The tip sits 10 dp under the passed milestones, closer than the page's other parts.
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (passed.isNotEmpty()) {
                        var showAll by remember(shown) { mutableStateOf(false) }
                        Column {
                            Text(
                                stringResource(Res.string.reveal_passed),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                color = palette.textOnTint,
                                modifier = Modifier.semantics { heading() }.padding(bottom = 6.dp),
                            )
                            val visible = if (showAll) passed else passed.take(RECENT_PASSED)
                            // A fine line above each row and below the last.
                            visible.forEach { milestone ->
                                RowDivider()
                                PassedRow(shown, milestone, colour)
                            }
                            RowDivider()
                            if (!showAll && passed.size > RECENT_PASSED) {
                                QuietButton(
                                    stringResource(Res.string.reveal_show_earlier),
                                    onClick = { showAll = true },
                                    colour = palette.textOnTint,
                                    size = 14.sp,
                                    underline = true,
                                    modifier = Modifier.offset(x = (-8).dp),
                                )
                            }
                        }
                    }
                    ExtrasTip(onOpenMilestones)
                }
                engine.nextMilestone(shown, today)?.let { next ->
                    NextCard(stringResource(Res.string.reveal_next_up), next, today, accent = colour)
                }
            }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
            PrimaryButton(
                stringResource(Res.string.reveal_see_timeline),
                onClick = onSeeTimeline,
                colour = if (remembrance) palette.text else colour,
            )
        }
    }
}

/**
 * A tip under the passed milestones, once only: after the first moment is added. Its last words,
 * "Choose in Milestones settings", are a link to Settings › Milestones; the tip can be dismissed.
 */
@Composable
private fun ExtrasTip(onOpenMilestones: () -> Unit) {
    val services = LocalAppServices.current
    val preferences = services.preferences
    // Decided once as the reveal opens, and marked shown straight away, so it never comes back.
    val show by produceState<Boolean?>(null) {
        value = !preferences.settings.value.extrasTipDone && runCatching { services.moments.list().size }.getOrDefault(0) == 1
    }
    var dismissed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(show) { if (show == true) preferences.update { it.copy(extrasTipDone = true) } }
    if (show != true || dismissed) return
    val link = stringResource(Res.string.reveal_extras_link)
    val whole = stringResource(Res.string.reveal_extras_tip, link)
    val linkStyle = TextLinkStyles(SpanStyle(color = palette.text, fontWeight = FontWeight.Medium, textDecoration = TextDecoration.Underline))
    val text = buildAnnotatedString {
        val at = whole.indexOf(link)
        if (at < 0) {
            append(whole)
        } else {
            append(whole.substring(0, at))
            withLink(LinkAnnotation.Clickable("milestones", linkStyle) { onOpenMilestones() }) { append(link) }
            append(whole.substring(at + link.length))
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.raised)
            .border(1.dp, palette.hairline, shape)
            .padding(start = 14.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
            color = palette.textOnTint,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        )
        IconButton(stringResource(Res.string.reveal_extras_dismiss), onClick = { dismissed = true }) {
            CloseGlyph(palette.textSecondary, Modifier.size(16.dp))
        }
    }
}

/** How many passed milestones the reveal shows before "Show earlier milestones". */
private const val RECENT_PASSED = 3

/** A passed milestone: a tick, its name in Fraunces ("28th birthday", "1,000 days") and its short date. */
@Composable
private fun PassedRow(moment: Moment, milestone: Milestone, colour: Color) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp).semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckGlyph(colour, Modifier.size(18.dp).clearAndSetSemantics { })
        Spacer(Modifier.width(12.dp))
        Text(
            MomentWording.milestoneName(moment, milestone) ?: MomentWording.count(milestone.unit, milestone.value ?: 0L),
            style = TextStyle(fontFamily = frauncesText(), fontSize = 19.sp, lineHeight = 25.sp),
            color = palette.text,
            modifier = Modifier.weight(1f),
        )
        Text(
            MomentWording.shortDate(milestone.date),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = palette.textOnTint,
        )
    }
}

/**
 * "Next up" over "500 days, in 7 weeks" in Fraunces, then "Wednesday 27 January 2027" on its own
 * line, in a card washed with the moment's [accent]. A remembrance ([accent] null) is quiet: a
 * neutral card that names the count ("12 years") and the day, never a countdown.
 */
@Composable
private fun NextCard(title: String, next: Milestone, today: LocalDate, accent: Color?) {
    // A birthday without a year has no count: its milestone is just "Sam’s birthday".
    val what = MomentWording.milestoneName(next.moment, next) ?: MomentWording.milestoneLine(next.moment, next)
    val line = if (accent == null) what else "$what, ${MomentWording.inTime(today.daysUntil(next.date).toLong())}"
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent?.copy(alpha = 0.15f) ?: palette.raised)
            .border(1.dp, accent?.copy(alpha = 0.4f) ?: palette.hairline, shape)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
            color = accent ?: palette.textSecondary,
        )
        Text(line, style = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 28.sp), color = palette.text)
        Text(
            MomentWording.fullDate(next.date),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = if (accent == null) palette.textSecondary else palette.textOnTint,
        )
    }
}
