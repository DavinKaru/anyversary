/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.offset
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlin.math.abs
import androidx.compose.ui.layout.onGloballyPositioned
import io.github.davinkaru.anyversary.ui.components.CardClip
import io.github.davinkaru.anyversary.resources.moment_next_remembrance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import io.github.davinkaru.anyversary.ui.components.sharedMomentPart
import io.github.davinkaru.anyversary.ui.components.sharedMomentCard
import io.github.davinkaru.anyversary.ui.components.MomentPart
import io.github.davinkaru.anyversary.ui.factUnits
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import io.github.davinkaru.anyversary.ui.components.PlusGlyph
import io.github.davinkaru.anyversary.ui.components.focusRing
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
import io.github.davinkaru.anyversary.resources.moment_every_year_lead
import io.github.davinkaru.anyversary.resources.moment_every_year_next
import io.github.davinkaru.anyversary.resources.moment_know_year
import io.github.davinkaru.anyversary.resources.moment_know_year_body
import io.github.davinkaru.anyversary.resources.moment_add_year
import io.github.davinkaru.anyversary.resources.kicker_every_year
import io.github.davinkaru.anyversary.resources.moment_share
import io.github.davinkaru.anyversary.resources.moment_years
import io.github.davinkaru.anyversary.ui.components.ChoiceChip
import io.github.davinkaru.anyversary.ui.components.ExternalLinkGlyph
import io.github.davinkaru.anyversary.ui.components.PerspectiveDeck
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.illustration.CardArtBox
import io.github.davinkaru.anyversary.ui.illustration.CardIllustration
import io.github.davinkaru.anyversary.ui.illustration.cardArtBox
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
 * The card's art box, in its top-right corner: each illustration is placed in it as chosen for it
 * (art/motifs.json), bleeding off the card's top and right edges at most, and the words keep clear
 * of it. Read from the illustration data, which the app preloads at launch; these are its values,
 * for the moment before it has loaded.
 */
private val FallbackArtBox = CardArtBox(width = 142f, height = 230f, corner = 32f)

/** A remembrance's sprig shows faintly. */
private const val REMEMBRANCE_ART_ALPHA = 0.4f

/** Where the cake's card placement puts its candle flames, from the card's top-right corner. */
private val CandlesFromRight = 52.dp
private val CandlesFromTop = 18.dp

/** The gap between the words and the art box. */
private val ArtGap = 8.dp
private val CardPaddingX = 20.dp
private val CardPaddingY = 22.dp

/** The smallest the card's big number gets to stay on one line. */
private val MIN_NUMBER_SIZE = 48.sp

/**
 * One page of the moment deck: the card, holding everything about the moment (illustration bleeding
 * off its top-right corner, kicker, title, the sentence with its big number, the next milestone,
 * the ways of counting, the perspective deck and what's coming up). The page scrolls when the card
 * is taller than the screen.
 *
 * The deck's header is glass over the page: [headerRoom] gives its height in pixels, and the page
 * starts below it, so the card scrolls up under it. [onUnderHeader] (on the page showing) hears
 * whether anything has scrolled under the header, so its edge shows only then.
 *
 * "Share moment" and "Remind me" usually sit in the deck's bar, fixed at the bottom of the screen:
 * then [barRoom] gives the bar's height in pixels, and the page ends with that much room so the
 * card's last row scrolls fully clear of it. With no bar (null), they sit side by side below the
 * card and scroll with it. A remembrance is quieter: no buttons, no ways of counting and no
 * perspective facts, a quote if the person chose quotes, and the days we'll mark.
 *
 * A birthday without a year is a day that comes round, not a count: its card leads with the date
 * ("31 December") where the number goes and when it next falls, with no ways of counting and no
 * perspective facts (no span to compare). In their place, "Know the year?" offers [onAddYear].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MomentCardPage(
    moment: Moment,
    today: LocalDate,
    engine: MilestoneEngine,
    defaults: MilestoneRules,
    onRemindMe: () -> Unit,
    onShare: () -> Unit,
    onAddYear: () -> Unit = {},
    shared: Boolean = false,
    headerRoom: () -> Int = { 0 },
    barRoom: (() -> Int)? = null,
    onUnderHeader: ((Boolean) -> Unit)? = null,
) {
    var unitName by rememberSaveable(moment.id.value) { mutableStateOf<String?>(null) }
    val unit = unitName?.let { name -> CountingUnit.entries.firstOrNull { it.name == name } }
    val card = remember(moment, today, unit, defaults) { MomentCards.build(moment, engine, today, unit) }
    val remembrance = moment.kind == MomentKind.REMEMBRANCE
    val colour = moment.colour.toColor()
    // Focus moving through the card (keyboard, switch access, D-pad) scrolls each control clear of
    // the header and the bar, not just inside the screen, where they would hide it and its outline.
    val clearOfBars = remember(headerRoom, barRoom) { ClearOfBars(headerRoom, barRoom ?: { 0 }) }
    val scroll = rememberScrollState()
    val underHeader by rememberUpdatedState(onUnderHeader)
    LaunchedEffect(scroll, onUnderHeader != null) {
        if (onUnderHeader != null) snapshotFlow { scroll.value > 0 }.collect { underHeader?.invoke(it) }
    }

    CompositionLocalProvider(LocalBringIntoViewSpec provides clearOfBars) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .topRoom(headerRoom)
                .then(
                    if (barRoom == null) {
                        // The page runs behind the home indicator; its end keeps clear of it.
                        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp)
                    } else {
                        // The bar carries the home indicator's room itself.
                        Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp)
                    },
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MomentCardView(card, colour, today, shared, onUnit = { unitName = it.name }, onAddYear = onAddYear)
            if (barRoom != null) {
                // Room under the card for the bar. Its height is read as the page is laid out, so the
                // bar settling its size re-lays out this spacer, never the card.
                Spacer(
                    Modifier.layout { measurable, _ ->
                        val room = barRoom().coerceAtLeast(0)
                        val placeable = measurable.measure(Constraints.fixed(0, room))
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    },
                )
            } else if (!remembrance) {
                // A remembrance card has no buttons: nothing to share, and its heads-up is in its settings.
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PrimaryButton(stringResource(Res.string.moment_share), onClick = onShare, colour = colour, modifier = Modifier.weight(1f))
                    SecondaryButton(stringResource(Res.string.moment_remind_me), onClick = onRemindMe, modifier = Modifier.width(IntrinsicSize.Max))
                }
            }
        }
    }
}

/**
 * Room at the top of the page, [room] pixels, read as the page is laid out: the header settling
 * its size moves the page down without composing the card again.
 */
private fun Modifier.topRoom(room: () -> Int): Modifier = layout { measurable, constraints ->
    val top = room().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.offset(vertical = -top))
    layout(placeable.width, placeable.height + top) { placeable.place(0, top) }
}

/**
 * Brings a focused control into view between the header and the bar: the scroll area runs under
 * both, so its top [header] and bottom [bar] pixels count as off screen. Otherwise as the platform
 * does it: no scroll when the control is already in view or taller than the room for it, else the
 * least scroll that shows it.
 */
private class ClearOfBars(private val header: () -> Int, private val bar: () -> Int) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val top = header().toFloat().coerceIn(0f, containerSize)
        val bottom = (containerSize - bar()).coerceAtLeast(top)
        val end = offset + size
        return when {
            offset >= top && end <= bottom -> 0f
            offset < top && end > bottom -> 0f
            abs(offset - top) < abs(end - bottom) -> offset - top
            else -> end - bottom
        }
    }
}

/**
 * The card: illustration bleeding boldly off the top-right corner (a birthday cake's candlelight
 * warming the card), the kicker, title and sentence beside it, read as one, its number large and
 * cream; below, the next milestone, the ways of counting, the perspective deck (or a remembrance's
 * quote) and what's coming up. No progress bar: the next line says it.
 */
@Composable
private fun MomentCardView(card: MomentCard, colour: Color, today: LocalDate, shared: Boolean, onUnit: (CountingUnit) -> Unit, onAddYear: () -> Unit) {
    val moment = card.moment
    val remembrance = moment.kind == MomentKind.REMEMBRANCE
    // The card's corner is the art box's: the placements are checked against that curve.
    val box = cardArtBox() ?: FallbackArtBox
    val artWidth = box.width.dp
    val artHeight = box.height.dp
    val corner = box.corner.dp
    val shape = RoundedCornerShape(corner)
    val illustration = moment.illustrationId
    val candles = illustration == "cake" && !remembrance
    // The card crops its illustration while it travels in from home, as it does at rest.
    val cardClip = remember(corner) { CardClip(corner) }

    // A remembrance's card is quiet: neutral grey with a hairline edge, and a faint, still sprig.
    Box(
        Modifier
            .fillMaxWidth()
            // Grows out of the moment's tile when opened from Tiles, and shrinks back into it.
            .sharedMomentCard(moment.id, cornerRadius = corner, enabled = shared)
            .onGloballyPositioned { cardClip.bounds = it.boundsInRoot() }
            .clip(shape)
            .then(
                if (remembrance) {
                    Modifier.background(palette.raised).border(1.dp, palette.hairline, shape)
                } else {
                    // The moment's colour at 10% over the page, with a 25% edge.
                    Modifier.background(colour.copy(alpha = 0.10f).compositeOver(palette.background)).border(1.dp, colour.copy(alpha = 0.25f), shape)
                },
            )
            .then(if (candles) Modifier.candleGlow(palette.candleLight, fromRight = CandlesFromRight, fromTop = CandlesFromTop) else Modifier),
    ) {
        if (illustration != null) {
            // Placed in the art box as chosen for this illustration: its size, offset and tilt are
            // part of the drawing data, so nothing is worked out here as the card draws. It travels
            // from its tile as the square it is drawn in, the shape the tile draws it in too.
            CardIllustration(
                id = illustration,
                colour = colour,
                still = remembrance,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(artWidth, artHeight)
                    .clearAndSetSemantics { },
                square = Modifier
                    .sharedMomentPart(moment.id, MomentPart.ILLUSTRATION, shared, clipTo = cardClip)
                    .then(if (remembrance) Modifier.alpha(REMEMBRANCE_ART_ALPHA) else Modifier),
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = CardPaddingX, vertical = CardPaddingY),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Kicker, title and the sentence run beside the illustration, clear of its art box;
            // everything after starts below it. When they don't fit beside it (a word would break,
            // or the number wouldn't fit on its line), they start below it, at full width.
            val kickerText = stringResource(if (card.everyYear) Res.string.kicker_every_year else kicker(moment))
            val kickerStyle = MaterialTheme.typography.labelLarge
            val titleStyle = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 26.sp, lineHeight = 32.sp)
            val leadStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp)
            val restStyle = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 28.sp)
            val smallestNumber = numberStyle().copy(fontSize = MIN_NUMBER_SIZE, lineHeight = 1.em)
            val measurer = rememberTextMeasurer(cacheSize = 8)
            // A birthday without a year: its date is the hero, "31" with "December" beside it.
            // Each line as tall as its own words: a month that wraps under the day isn't spaced as the day.
            val heroStyle = numberStyle().copy(fontSize = 76.sp, lineHeight = TextUnit.Unspecified, color = palette.text)
            val monthStyle = SpanStyle(fontFamily = frauncesText(), fontSize = 26.sp, letterSpacing = 0.sp)
            val hero = remember(moment, monthStyle) {
                MomentWording.everyYearDate(moment)?.let { date ->
                    buildAnnotatedString {
                        append(date.day)
                        withStyle(monthStyle) { append(" ${date.month}") }
                    }
                }
            }
            val everyYearLead = stringResource(Res.string.moment_every_year_lead)
            Column(
                if (illustration != null) {
                    Modifier.besideOrBelowArt(
                        besideEnd = artWidth - CardPaddingX + ArtGap,
                        artBottom = artHeight - CardPaddingY,
                        gapBelow = ArtGap,
                    ) { width ->
                        val sentence = card.sentence
                        measurer.fitsInWords(kickerText, kickerStyle, width) &&
                            measurer.fitsInWords(moment.title, titleStyle, width) &&
                            if (hero != null) {
                                measurer.fitsInWords(everyYearLead, leadStyle, width) &&
                                    measurer.fitsInWords(hero, heroStyle, width)
                            } else {
                                measurer.fitsInWords(sentence.lead, leadStyle, width) &&
                                    measurer.fitsInWords(sentence.rest, restStyle, width) &&
                                    measurer.fitsOnOneLine(sentence.number, smallestNumber, width)
                            }
                    }
                } else {
                    Modifier
                },
            ) {
                Text(kickerText, style = kickerStyle, color = palette.textOnTint)
                Spacer(Modifier.height(6.dp))
                Text(
                    moment.title,
                    style = titleStyle,
                    color = palette.text,
                    modifier = Modifier.sharedMomentPart(moment.id, MomentPart.TITLE, shared).semantics { heading() },
                )
                Spacer(Modifier.height(16.dp))
                val sentence = card.sentence
                if (hero != null) {
                    // Read as one: "Mum’s birthday, every year on 31 December, next in 12 days."
                    val spoken = MomentWording.everyYearSpoken(moment, card.daysUntilNext ?: 0L)
                    Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken }) {
                        Text(everyYearLead, style = leadStyle, color = palette.text)
                        Spacer(Modifier.height(8.dp))
                        // The day and month wrap between them, never inside either.
                        Text(hero, style = heroStyle, modifier = Modifier.sharedMomentPart(moment.id, MomentPart.NUMBER, shared))
                    }
                } else {
                    // Read as one sentence: "Sam is 9,988 days old."
                    Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = sentence.sentence }) {
                        if (sentence.lead.isNotEmpty()) {
                            Text(sentence.lead, style = leadStyle, color = palette.text)
                        }
                        // One line always: a long number ("10,000") shrinks to fit beside the illustration.
                        BasicText(
                            sentence.number,
                            style = numberStyle().copy(fontSize = 76.sp, lineHeight = 1.em, color = palette.text),
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = MIN_NUMBER_SIZE, maxFontSize = 76.sp, stepSize = 2.sp),
                            modifier = Modifier.sharedMomentPart(moment.id, MomentPart.NUMBER, shared),
                        )
                        if (sentence.rest.isNotEmpty()) {
                            Text(sentence.rest, style = restStyle, color = palette.text)
                        }
                    }
                }
            }
            if (remembrance) {
                // "Next remembrance day: 6 December 2027".
                card.next?.let { next ->
                    Text(
                        stringResource(Res.string.moment_next_remembrance, MomentWording.date(next.date)),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                        color = palette.textSecondary,
                    )
                }
            } else if (card.everyYear) {
                NextOn(card)
            } else {
                nextLine(card)?.let { line ->
                    Text(line, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = palette.textOnTint)
                }
            }
            if (card.units.isNotEmpty()) UnitChips(card.units, card.unit, colour, onUnit)
            if (card.everyYear) {
                // No span to compare yet: the year would give one.
                KnowTheYear(colour, onAddYear)
            } else if (!remembrance) {
                // Perspective facts can be switched off in settings.
                factUnits()?.let { units ->
                    val deck = remember(moment, today, units) { PerspectiveFacts().deck(moment, today, units) }
                    PerspectiveDeck(deck, colour, onMomentCard = true)
                }
            } else {
                QuotePanel(moment, today)
            }
            ComingUp(card, colour)
        }
    }
}

/**
 * Lays the card's top words out beside the art box, [besideEnd] clear of the card's right side and
 * at least down to [artBottom], when [fitsBeside] says they fit in the width left; otherwise below
 * the art box ([gapBelow] under it) at full width, so they never sit under an illustration.
 * Decided as the words are laid out, from their measured widths, and measured once either way.
 */
private fun Modifier.besideOrBelowArt(besideEnd: Dp, artBottom: Dp, gapBelow: Dp, fitsBeside: (width: Int) -> Boolean): Modifier =
    layout { measurable, constraints ->
        val beside = (constraints.maxWidth - besideEnd.roundToPx()).coerceAtLeast(0)
        if (fitsBeside(beside)) {
            val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = beside))
            val height = maxOf(placeable.height, artBottom.roundToPx()).coerceIn(constraints.minHeight, constraints.maxHeight)
            layout(constraints.maxWidth, height) { placeable.place(0, 0) }
        } else {
            val top = (artBottom + gapBelow).roundToPx()
            val placeable = measurable.measure(constraints.offset(vertical = -top))
            layout(constraints.maxWidth, placeable.height + top) { placeable.place(0, top) }
        }
    }

/** Whether [text] wraps in [width] px without breaking inside a word. */
private fun TextMeasurer.fitsInWords(text: String, style: TextStyle, width: Int): Boolean = fitsInWords(AnnotatedString(text), style, width)

/** Whether [text], in its own sizes ("31" large, "December" smaller), wraps in [width] px without breaking inside a word. */
private fun TextMeasurer.fitsInWords(styled: AnnotatedString, style: TextStyle, width: Int): Boolean {
    val text = styled.text
    if (text.isEmpty()) return true
    val laid = measure(styled, style, constraints = Constraints(maxWidth = width))
    for (line in 0 until laid.lineCount - 1) {
        val end = laid.getLineEnd(line)
        if (end in 1 until text.length && !text[end - 1].isWhitespace() && text[end - 1] != '-' && !text[end].isWhitespace()) return false
    }
    return true
}

/** Whether [text] fits on one line in [width] px at [style] (the number at its smallest size). */
private fun TextMeasurer.fitsOnOneLine(text: String, style: TextStyle, width: Int): Boolean =
    measure(text, style, softWrap = false, maxLines = 1).size.width <= width

/** "10,000 days in 12 days · 18 December 2026"; "Sam’s birthday in 8 months · 2 August 2027" without a count. */
private fun nextLine(card: MomentCard): String? {
    val next = card.next ?: return null
    val days = card.daysUntilNext ?: return null
    val what = next.value?.let { MomentWording.count(next.unit, it) } ?: MomentWording.milestoneLine(card.moment, next)
    return "$what ${MomentWording.inTime(days)} · ${MomentWording.date(next.date)}"
}

/**
 * When a birthday without a year next falls: "Next on **Thursday, 31 December** · in 12 days", or
 * "· tomorrow", "· today". Its card's hero already says it to a screen reader, so it's silent here.
 */
@Composable
private fun NextOn(card: MomentCard) {
    val next = card.next ?: return
    val days = card.daysUntilNext ?: return
    val day = MomentWording.nextOn(next.date)
    val line = stringResource(Res.string.moment_every_year_next, day, MomentWording.inTime(days))
    val strong = palette.text
    val text = remember(line, day, strong) {
        buildAnnotatedString {
            append(line)
            val at = line.indexOf(day)
            if (at >= 0) addStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = strong), at, at + day.length)
        }
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
        color = palette.textOnTint,
        modifier = Modifier.clearAndSetSemantics { },
    )
}

/**
 * "Know the year?": a birthday saved without a year has no span to count, so in place of the
 * perspective facts its card offers to add the year. "Add the year" opens the moment's settings
 * at the year.
 */
@Composable
private fun KnowTheYear(colour: Color, onAddYear: () -> Unit) {
    val panel = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(panel)
            .background(palette.background.copy(alpha = 0.7f))
            .border(1.dp, palette.hairline, panel)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(Res.string.moment_know_year),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = colour,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(Res.string.moment_know_year_body),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
            color = palette.text,
        )
        Row(
            Modifier
                .heightIn(min = MinTouchTarget)
                .focusRing()
                .clip(CircleShape)
                .background(palette.raised)
                .border(1.dp, palette.controlEdge, CircleShape)
                .clickable(role = Role.Button, onClick = onAddYear)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlusGlyph(palette.text)
            Text(stringResource(Res.string.moment_add_year), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = palette.text)
        }
    }
}

/**
 * The candles' warm light, spreading from the flames: [fromRight] and [fromTop] of the top-right
 * corner, where the cake sits. It breathes
 * only when illustrations loop (Follow my phone, with motion on); otherwise it holds still.
 */
@Composable
internal fun Modifier.candleGlow(light: Color, fromRight: Dp = 70.dp, fromTop: Dp = 70.dp): Modifier {
    val breathing = LocalIllustrationPlayback.current == IllustrationPlayback.LOOP
    val strength = if (breathing) breathe() else remember { mutableStateOf(1f) }
    return drawBehind {
        val centre = Offset(size.width - fromRight.toPx(), fromTop.toPx())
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

/**
 * "Coming up for Sam" (or "Days we'll mark" for a remembrance): short rows, the milestone on the
 * left ("10,000 days", "28th birthday") and when on the right ("in 12 days"; a remembrance's date),
 * each read as one.
 */
@Composable
private fun ComingUp(card: MomentCard, colour: Color) {
    if (card.comingUp.isEmpty()) return
    val moment = card.moment
    val remembrance = moment.kind == MomentKind.REMEMBRANCE
    val title = when {
        remembrance -> stringResource(Res.string.moment_days_we_mark)
        // A birthday without a year lists its days, not milestones of anyone's.
        card.everyYear -> stringResource(Res.string.moment_coming_up)
        moment.owner is Owner.Someone -> stringResource(Res.string.moment_coming_up_for, (moment.owner as Owner.Someone).name)
        else -> stringResource(Res.string.moment_coming_up)
    }
    Column {
        Text(
            title,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
            color = palette.textOnTint,
            modifier = Modifier.padding(bottom = 6.dp).semantics { heading() },
        )
        card.comingUp.forEach { entry -> ComingUpRow(entry, colour, remembrance, card.everyYear) }
    }
}

@Composable
private fun ComingUpRow(entry: TimelineEntry, colour: Color, remembrance: Boolean, everyYear: Boolean) {
    val milestone = entry.milestone
    // A birthday without a year: the day with its weekday and year ("Thursday, 31 Dec 2026"), so
    // two rows of the same birthday never read the same.
    val name = if (everyYear) MomentWording.weekdayDate(milestone.date) else MomentWording.milestoneName(entry.moment, milestone) ?: entry.sentence.text
    val whenText = if (remembrance) MomentWording.date(milestone.date) else MomentWording.inTime(entry.daysFromToday)
    val rule = colour.copy(alpha = 0.15f)
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawLine(rule, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), 1.dp.toPx()) }
            .semantics(mergeDescendants = true) { }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = TextStyle(fontFamily = frauncesText(), fontSize = 17.sp, lineHeight = 22.sp), color = palette.text, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(whenText, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = palette.textOnTint, textAlign = TextAlign.End)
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
            .clip(RoundedCornerShape(18.dp))
            .background(palette.background.copy(alpha = 0.7f))
            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
    ) {
        Text(
            stringResource(Res.string.moment_quote_title),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = palette.textSecondary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Column(Modifier.padding(end = 10.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            quote.lines.forEach { line ->
                Text(line, style = TextStyle(fontFamily = frauncesText(), fontSize = 17.sp, lineHeight = 24.5.sp), color = palette.text)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (linkFailed) stringResource(Res.string.deck_link_failed) else shortAttribution(quote.attribution),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = palette.textSecondary,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (quotes.quotes.size > 1) {
                QuietButton(
                    stringResource(Res.string.moment_another_quote),
                    onClick = { another++ },
                    colour = palette.textSecondary,
                    size = 14.sp,
                    weight = FontWeight.Normal,
                    underline = true,
                )
            } else {
                Spacer(Modifier.size(1.dp))
            }
            QuietButton(
                quote.sourceLabel,
                onClick = { linkFailed = !opener.open(currentQuote.sourceUrl) },
                colour = palette.textOnTint,
                size = 12.sp,
                weight = FontWeight.SemiBold,
                leading = { ExternalLinkGlyph(palette.textOnTint, Modifier.size(12.dp)) },
            )
        }
    }
}

/** "Thomas Campbell, 1825": the author and year, without the work's title. */
private fun shortAttribution(attribution: String): String = attribution.replace(Regex(",\\s*“[^”]*”"), "")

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
