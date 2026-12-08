/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import androidx.compose.ui.unit.em
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import io.github.davinkaru.anyversary.ui.components.sharedMomentPart
import io.github.davinkaru.anyversary.ui.components.MomentPart
import io.github.davinkaru.anyversary.ui.factUnits
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.card.MomentCard
import io.github.davinkaru.anyversary.core.card.MomentCards
import io.github.davinkaru.anyversary.core.home.TimelineEntry
import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.perspective.PerspectiveFacts
import io.github.davinkaru.anyversary.core.perspective.RemembranceQuotes
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.deck_link_failed
import io.github.davinkaru.anyversary.resources.kicker_achieved_mine
import io.github.davinkaru.anyversary.resources.kicker_achieved_ours
import io.github.davinkaru.anyversary.resources.kicker_achieved_someone
import io.github.davinkaru.anyversary.resources.kicker_anniversary_ours
import io.github.davinkaru.anyversary.resources.kicker_anniversary_someone
import io.github.davinkaru.anyversary.resources.kicker_birthday_mine
import io.github.davinkaru.anyversary.resources.kicker_birthday_someone
import io.github.davinkaru.anyversary.resources.kicker_other_mine
import io.github.davinkaru.anyversary.resources.kicker_other_ours
import io.github.davinkaru.anyversary.resources.kicker_other_someone
import io.github.davinkaru.anyversary.resources.kicker_remembrance
import io.github.davinkaru.anyversary.resources.kicker_started_mine
import io.github.davinkaru.anyversary.resources.kicker_started_ours
import io.github.davinkaru.anyversary.resources.kicker_started_someone
import io.github.davinkaru.anyversary.resources.milestones_days
import io.github.davinkaru.anyversary.resources.milestones_full_moons
import io.github.davinkaru.anyversary.resources.milestones_months
import io.github.davinkaru.anyversary.resources.milestones_weeks
import io.github.davinkaru.anyversary.resources.moment_another_quote
import io.github.davinkaru.anyversary.resources.moment_coming_up
import io.github.davinkaru.anyversary.resources.moment_coming_up_for
import io.github.davinkaru.anyversary.resources.moment_days_we_mark
import io.github.davinkaru.anyversary.resources.moment_quote_title
import io.github.davinkaru.anyversary.resources.moment_remind_me
import io.github.davinkaru.anyversary.resources.moment_share
import io.github.davinkaru.anyversary.resources.moment_years
import io.github.davinkaru.anyversary.ui.components.ChoiceChip
import io.github.davinkaru.anyversary.ui.components.ExternalLinkGlyph
import io.github.davinkaru.anyversary.ui.components.PerspectiveDeck
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.rememberLinkOpener
import io.github.davinkaru.anyversary.ui.theme.IllustrationPlayback
import io.github.davinkaru.anyversary.ui.theme.LocalIllustrationPlayback
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.numberStyle
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The card's illustration: how far it bleeds past the card's right edge (it sits just inside the
 * top, so a cake's candles show whole), how far down it starts, and its tilt.
 */
private val CardIllustration = 196.dp
private val BleedRight = 96.dp
private val TopInset = 8.dp
private const val Tilt = 8f

/** The strip the illustration shows in, down the card's right side, which the words keep clear of. */
private val IllustrationShowsWide = CardIllustration - BleedRight
private val IllustrationShowsTall = TopInset + CardIllustration
private val CardPadding = 22.dp

/** The smallest the card's big number gets to stay on one line. */
private val MIN_NUMBER_SIZE = 48.sp

/**
 * One page of the moment deck: the card (illustration bleeding off its top-right corner, kicker,
 * title, the sentence with its big number, the next milestone), the ways of counting to switch the
 * number, the perspective deck, what's coming up and "Remind me". A remembrance is quieter: no
 * ways of counting and no perspective facts, a quote if the person chose quotes, and the days
 * we'll mark, and nothing to share.
 */
@Composable
internal fun MomentCardPage(
    moment: Moment,
    today: LocalDate,
    engine: MilestoneEngine,
    defaults: MilestoneRules,
    onRemindMe: () -> Unit,
    onShare: () -> Unit,
    shared: Boolean = false,
) {
    var unitName by rememberSaveable(moment.id.value) { mutableStateOf<String?>(null) }
    val unit = unitName?.let { name -> CountingUnit.entries.firstOrNull { it.name == name } }
    val card = remember(moment, today, unit, defaults) { MomentCards.build(moment, engine, today, unit) }
    val remembrance = moment.kind == MomentKind.REMEMBRANCE
    val colour = moment.colour.toColor()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        CardFace(card, colour, shared)
        if (card.units.isNotEmpty()) UnitChips(card.units, card.unit, colour) { unitName = it.name }
        if (!remembrance) {
            // Perspective facts can be switched off in settings.
            factUnits()?.let { units ->
                val deck = remember(moment, today, units) { PerspectiveFacts().deck(moment, today, units) }
                PerspectiveDeck(deck, colour)
            }
        } else {
            QuotePanel(moment, today)
        }
        ComingUp(card, colour)
        // A remembrance has nothing to share.
        if (!remembrance) PrimaryButton(stringResource(Res.string.moment_share), onClick = onShare, colour = colour)
        SecondaryButton(
            stringResource(Res.string.moment_remind_me),
            onClick = onRemindMe,
            edge = if (remembrance) palette.controlEdge else colour,
        )
        Spacer(Modifier.height(16.dp))
    }
}

/**
 * The card: illustration bleeding boldly off the top-right corner (a birthday cake's candlelight
 * warming the card), the kicker and title clear of it, then the sentence read as one, its number
 * large and cream, and the next milestone. No progress bar: the next line says it.
 */
@Composable
private fun CardFace(card: MomentCard, colour: Color, shared: Boolean) {
    val moment = card.moment
    val remembrance = moment.kind == MomentKind.REMEMBRANCE
    val shape = RoundedCornerShape(32.dp)
    val illustration = moment.illustrationId
    val candles = illustration == "cake" && !remembrance

    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.tintedSurface(colour, if (remembrance) 0.06f else 0.18f))
            .then(if (candles) Modifier.candleGlow(palette.candleLight) else Modifier),
    ) {
        if (illustration != null) {
            Illustration(
                id = illustration,
                colour = colour,
                still = remembrance,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = BleedRight, y = TopInset)
                    .size(CardIllustration)
                    .sharedMomentPart(moment.id, MomentPart.ILLUSTRATION, shared)
                    .rotate(Tilt)
                    .clearAndSetSemantics { },
            )
        }
        Column(Modifier.fillMaxWidth().padding(CardPadding)) {
            // Kicker, title and the sentence run beside the illustration, clear of its strip; the
            // next-milestone line starts below it.
            Column(
                if (illustration != null) {
                    Modifier.padding(end = IllustrationShowsWide - CardPadding + 8.dp).heightIn(min = IllustrationShowsTall - CardPadding)
                } else {
                    Modifier
                },
            ) {
                Text(stringResource(kicker(moment)), style = MaterialTheme.typography.labelLarge, color = palette.textOnTint)
                Spacer(Modifier.height(6.dp))
                Text(
                    moment.title,
                    style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 26.sp, lineHeight = 32.sp),
                    color = palette.text,
                    modifier = Modifier.sharedMomentPart(moment.id, MomentPart.TITLE, shared).semantics { heading() },
                )
                Spacer(Modifier.height(16.dp))
                val sentence = card.sentence
                val words = TextStyle(fontFamily = frauncesText(), fontSize = 20.sp, lineHeight = 28.sp)
                // Read as one sentence: "Sam is 9,988 days old."
                Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = sentence.sentence }) {
                    if (sentence.lead.isNotEmpty()) Text(sentence.lead, style = words, color = palette.text)
                    // One line always: a long number ("10,000") shrinks to fit beside the illustration.
                    BasicText(
                        sentence.number,
                        style = numberStyle().copy(fontSize = 76.sp, lineHeight = 1.1.em, color = palette.text),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = MIN_NUMBER_SIZE, maxFontSize = 76.sp, stepSize = 2.sp),
                        modifier = Modifier.sharedMomentPart(moment.id, MomentPart.NUMBER, shared),
                    )
                    if (sentence.rest.isNotEmpty()) Text(sentence.rest, style = words, color = palette.text)
                }
            }
            nextLine(card)?.let { line ->
                Spacer(Modifier.height(14.dp))
                Text(line, style = MaterialTheme.typography.bodyLarge, color = palette.textOnTint)
            }
        }
    }
}

/** "10,000 days in 12 days · 18 December 2026"; "Sam’s birthday in 8 months · 2 August 2027" without a count. */
private fun nextLine(card: MomentCard): String? {
    val next = card.next ?: return null
    val days = card.daysUntilNext ?: return null
    val what = next.value?.let { MomentWording.count(next.unit, it) } ?: MomentWording.milestoneLine(card.moment, next)
    return "$what ${MomentWording.inTime(days)} · ${MomentWording.date(next.date)}"
}

/**
 * The candles' warm light, spreading from the top-right corner where the cake sits. It breathes
 * only when illustrations loop (Follow my phone, with motion on); otherwise it holds still.
 */
@Composable
internal fun Modifier.candleGlow(light: Color): Modifier {
    val breathing = LocalIllustrationPlayback.current == IllustrationPlayback.LOOP
    val strength = if (breathing) breathe() else remember { mutableStateOf(1f) }
    return drawBehind {
        val centre = Offset(size.width - 70.dp.toPx(), 70.dp.toPx())
        drawRect(
            Brush.radialGradient(
                listOf(light.copy(alpha = 0.4f * strength.value), light.copy(alpha = 0f)),
                center = centre,
                radius = 220.dp.toPx(),
            ),
        )
    }
}

@Composable
private fun breathe(): State<Float> {
    val transition = rememberInfiniteTransition(label = "candles")
    return transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow",
    )
}

/** The ways of counting: tapping one changes the number and the next milestone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitChips(units: List<CountingUnit>, selected: CountingUnit?, colour: Color, onSelect: (CountingUnit) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        units.forEach { unit ->
            ChoiceChip(stringResource(unitLabel(unit)), selected = unit == selected, onClick = { onSelect(unit) }, colour = colour)
        }
    }
}

private fun unitLabel(unit: CountingUnit): StringResource = when (unit) {
    CountingUnit.DAYS -> Res.string.milestones_days
    CountingUnit.WEEKS -> Res.string.milestones_weeks
    CountingUnit.MONTHS -> Res.string.milestones_months
    CountingUnit.YEARS -> Res.string.moment_years
    CountingUnit.FULL_MOONS -> Res.string.milestones_full_moons
}

/** "Coming up for Sam" (or "Days we'll mark" for a remembrance), each row read as one. */
@Composable
private fun ComingUp(card: MomentCard, colour: Color) {
    if (card.comingUp.isEmpty()) return
    val moment = card.moment
    val remembrance = moment.kind == MomentKind.REMEMBRANCE
    val title = when {
        remembrance -> stringResource(Res.string.moment_days_we_mark)
        moment.owner is Owner.Someone -> stringResource(Res.string.moment_coming_up_for, (moment.owner as Owner.Someone).name)
        else -> stringResource(Res.string.moment_coming_up)
    }
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.text, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(4.dp))
        card.comingUp.forEach { entry ->
            // A remembrance's number is never in a bright colour.
            ComingUpRow(entry, if (remembrance) palette.text else colour, remembrance)
        }
    }
}

@Composable
private fun ComingUpRow(entry: TimelineEntry, numberColour: Color, remembrance: Boolean) {
    val milestone = entry.milestone
    val headline = if (remembrance) {
        milestone.value?.let { MomentWording.count(milestone.unit, it) } ?: entry.sentence.text
    } else {
        null
    }
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { }
            .padding(vertical = 10.dp),
    ) {
        if (headline != null) {
            Text(headline, style = MaterialTheme.typography.bodyLarge, color = palette.text)
        } else {
            val sentence = entry.sentence
            Text(
                buildAnnotatedString {
                    append(sentence.before)
                    withStyle(SpanStyle(color = numberColour, fontWeight = FontWeight.SemiBold)) { append(sentence.number) }
                    append(sentence.after)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = palette.text,
            )
        }
        Text(
            "${MomentWording.inTime(entry.daysFromToday).replaceFirstChar { it.uppercaseChar() }} · ${MomentWording.fullDate(milestone.date)}",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
        )
    }
}

/**
 * "A quote for today", if the person chose quotes for this remembrance: one at a time, with its
 * source to check and "Another quote" kept apart from the link. No deck, no animation.
 */
@Composable
private fun QuotePanel(moment: Moment, today: LocalDate) {
    val quotes = RemembranceQuotes.bundled
    var another by rememberSaveable(moment.id.value) { mutableIntStateOf(0) }
    val quote = remember(moment, today, another) { quotes.quote(moment, today, another) } ?: return
    val opener = rememberLinkOpener()
    var linkFailed by remember(quote) { mutableStateOf(false) }
    val currentQuote by rememberUpdatedState(quote)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.raised)
            .padding(start = 18.dp, end = 8.dp, top = 18.dp, bottom = 4.dp),
    ) {
        Text(
            stringResource(Res.string.moment_quote_title),
            style = MaterialTheme.typography.labelLarge,
            color = palette.textOnTint,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        Column(Modifier.padding(end = 10.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            quote.lines.forEach { line ->
                Text(line, style = TextStyle(fontFamily = frauncesText(), fontSize = 18.sp, lineHeight = 26.sp), color = palette.text)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (linkFailed) stringResource(Res.string.deck_link_failed) else quote.attribution,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (quotes.quotes.size > 1) {
                QuietButton(stringResource(Res.string.moment_another_quote), onClick = { another++ })
            } else {
                Spacer(Modifier.size(1.dp))
            }
            QuietButton(
                quote.sourceLabel,
                onClick = { linkFailed = !opener.open(currentQuote.sourceUrl) },
                trailing = { ExternalLinkGlyph(palette.text) },
            )
        }
    }
}

/** "Someone else's birthday", "Something you started", "Remembrance". */
private fun kicker(moment: Moment): StringResource {
    val owner = moment.owner
    return when (moment.kind) {
        MomentKind.BIRTHDAY -> if (owner is Owner.Someone) Res.string.kicker_birthday_someone else Res.string.kicker_birthday_mine
        MomentKind.ANNIVERSARY -> if (owner is Owner.Someone) Res.string.kicker_anniversary_someone else Res.string.kicker_anniversary_ours
        MomentKind.STARTED -> when (owner) {
            Owner.Mine -> Res.string.kicker_started_mine
            is Owner.Someone -> Res.string.kicker_started_someone
            is Owner.Ours -> Res.string.kicker_started_ours
        }
        MomentKind.ACHIEVED -> when (owner) {
            Owner.Mine -> Res.string.kicker_achieved_mine
            is Owner.Someone -> Res.string.kicker_achieved_someone
            is Owner.Ours -> Res.string.kicker_achieved_ours
        }
        MomentKind.OTHER -> when (owner) {
            Owner.Mine -> Res.string.kicker_other_mine
            is Owner.Someone -> Res.string.kicker_other_someone
            is Owner.Ours -> Res.string.kicker_other_ours
        }
        MomentKind.REMEMBRANCE -> Res.string.kicker_remembrance
    }
}
