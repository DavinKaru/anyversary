/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.celebration

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import io.github.davinkaru.anyversary.ui.factUnits
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.card.Celebrations
import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.perspective.PerspectiveFacts
import io.github.davinkaru.anyversary.core.perspective.RemembranceQuotes
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_close
import io.github.davinkaru.anyversary.resources.action_done
import io.github.davinkaru.anyversary.resources.celebration_next
import io.github.davinkaru.anyversary.resources.celebration_next_waiting
import io.github.davinkaru.anyversary.resources.celebration_send_to
import io.github.davinkaru.anyversary.resources.celebration_share
import io.github.davinkaru.anyversary.resources.celebration_today
import io.github.davinkaru.anyversary.resources.deck_link_failed
import io.github.davinkaru.anyversary.resources.moment_another_quote
import io.github.davinkaru.anyversary.resources.remembrance_thinking
import io.github.davinkaru.anyversary.ui.MomentsState
import io.github.davinkaru.anyversary.ui.components.ExternalLinkGlyph
import io.github.davinkaru.anyversary.ui.components.PerspectiveDeck
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.rememberLinkOpener
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.screens.moment.candleGlow
import io.github.davinkaru.anyversary.ui.screens.rememberToday
import io.github.davinkaru.anyversary.ui.theme.IllustrationPlayback
import io.github.davinkaru.anyversary.ui.theme.LocalIllustrationPlayback
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.numberStyle
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * A milestone being celebrated: for one moment (a tapped notification, today's card), or every
 * celebration waiting since the app was last opened, one after another. A remembrance gets the
 * quiet remembrance day instead. Seeing it marks the waiting celebrations as seen.
 */
@Composable
fun CelebrationScreen(screen: Screen.Celebration, onBack: () -> Unit, onShare: (MomentId, LocalDate) -> Unit) {
    val services = LocalAppServices.current
    val reminders = services.reminders
    val state by rememberMoments(services.moments)
    val waiting by reminders.waitingCelebrations.collectAsState()
    val today = rememberToday { reminders.today() }
    val engine = reminders.milestones
    val loaded = (state as? MomentsState.Loaded)?.moments ?: run {
        Box(Modifier.fillMaxSize().background(palette.background))
        return
    }

    // What to show, worked out once as the screen opens so marking them seen doesn't empty it.
    val shown = remember(loaded.isNotEmpty()) {
        if (screen.momentId != null) {
            listOfNotNull(loaded.firstOrNull { it.id == screen.momentId }?.let { Celebrations.milestoneFor(it, engine, today, waiting) })
        } else {
            waiting.mapNotNull { w -> loaded.firstOrNull { it.id == w.moment.id }?.let { Celebrations.milestoneFor(it, engine, w.date, listOf(w)) } }
        }
    }
    LaunchedEffect(Unit) { reminders.markCelebrationsSeen() }
    if (shown.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        Box(Modifier.fillMaxSize().background(palette.background))
        return
    }

    var index by rememberSaveable { mutableIntStateOf(0) }
    val milestone = shown[index.coerceIn(0, shown.lastIndex)]
    val moment = loaded.firstOrNull { it.id == milestone.moment.id } ?: milestone.moment
    val last = index >= shown.lastIndex
    val onDone: () -> Unit = { if (last) onBack() else index++ }

    if (moment.kind == MomentKind.REMEMBRANCE) {
        RemembranceDay(moment, milestone, today, onClose = onDone)
    } else {
        Celebration(moment, milestone, today, doneLabel = stringResource(if (last) Res.string.action_done else Res.string.celebration_next_waiting), onShare = {
            onShare(moment.id, milestone.date)
        }, onDone = onDone)
    }
}

/**
 * The celebration: "Today" and the title, a stage where the illustration performs (never over
 * the number), the number in the moment's colour with its words, read as one sentence, the
 * perspective deck, the next milestone, then "Share this moment" (or "Send to Sam") and "Done".
 */
@Composable
private fun Celebration(moment: Moment, milestone: Milestone, today: LocalDate, doneLabel: String, onShare: () -> Unit, onDone: () -> Unit) {
    val services = LocalAppServices.current
    val engine = services.reminders.milestones
    val colour = moment.colour.toColor()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(milestone) { haptics.performHapticFeedback(HapticFeedbackType.Confirm) }

    val words = remember(moment, milestone) { MomentWording.celebration(moment, milestone) }
    val since = remember(moment) { MomentWording.celebrationSince(moment) }
    val sentence = listOfNotNull(words.sentence, since).joinToString(", ")
    val next = remember(moment, milestone) { engine.nextMilestone(moment, milestone.date) }

    Column(Modifier.fillMaxSize().background(palette.tinted(colour)).safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column {
                Text(
                    if (milestone.date == today) stringResource(Res.string.celebration_today) else MomentWording.fullDate(milestone.date),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textOnTint,
                )
                Text(
                    moment.title,
                    style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 30.sp),
                    color = palette.text,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Stage(moment, colour)
            Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = sentence }) {
                val wordsStyle = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 30.sp)
                if (words.lead.isNotEmpty()) Text(words.lead, style = wordsStyle, color = palette.text)
                Text(words.number, style = numberStyle().copy(fontSize = 96.sp, lineHeight = 100.sp), color = colour)
                if (words.rest.isNotEmpty()) Text(words.rest, style = wordsStyle, color = palette.text)
                if (since != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(since, style = MaterialTheme.typography.bodyLarge, color = palette.textOnTint)
                }
            }
            factUnits()?.let { units ->
                val deck = remember(moment, today, units) { PerspectiveFacts().deck(moment, today, units) }
                PerspectiveDeck(deck, colour)
            }
            if (next != null) {
                val what = next.value?.let { MomentWording.count(next.unit, it) } ?: MomentWording.milestoneLine(moment, next)
                Text(
                    stringResource(Res.string.celebration_next, what, MomentWording.date(next.date)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textOnTint,
                )
            }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val share = when (val owner = moment.owner) {
                is Owner.Someone -> stringResource(Res.string.celebration_send_to, owner.name)
                is Owner.Ours -> stringResource(Res.string.celebration_send_to, owner.withName)
                Owner.Mine -> stringResource(Res.string.celebration_share)
            }
            PrimaryButton(share, onClick = onShare, colour = colour)
            SecondaryButton(doneLabel, onClick = onDone)
        }
    }
}

/**
 * The stage, the full width of the screen: the illustration performing boldly on its right,
 * bleeding off the edge, over a soft ground shadow in the moment's colour, with a few pieces of
 * confetti drifting down. A running shoe sprints with speed streaks sliding in from the left edge
 * behind it. Everything stays inside the stage, clear of the number. Confetti and streaks follow
 * the motion setting: move for a few seconds then rest (Gentle), keep moving (loop), or hold still.
 */
@Composable
private fun Stage(moment: Moment, colour: Color) {
    val playback = LocalIllustrationPlayback.current
    val fall = remember { Animatable(0f) }
    LaunchedEffect(playback) {
        when (playback) {
            IllustrationPlayback.STILL -> fall.snapTo(0.6f)
            IllustrationPlayback.GENTLE -> fall.animateTo(1f, tween(5_000, easing = LinearEasing))
            IllustrationPlayback.LOOP -> fall.animateTo(1f, infiniteRepeatable(tween(5_000, easing = LinearEasing), RepeatMode.Restart))
        }
    }
    val pieces = listOf(colour, palette.text, palette.candleLight)
    val streaks = moment.illustrationId == "shoe"
    Box(
        Modifier
            // Edge to edge: out past the page's side margins.
            .layout { measurable, constraints ->
                val margins = (StageMargin * 2).roundToPx()
                val width = constraints.maxWidth + margins
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(constraints.maxWidth, placeable.height) { placeable.place(-margins / 2, 0) }
            }
            .height(228.dp)
            .clipToBounds()
            .then(if (moment.illustrationId == "cake") Modifier.candleGlow(palette.candleLight) else Modifier)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // A soft ground shadow under the illustration, in the moment's colour.
            val shadowWidth = 210.dp.toPx()
            drawOval(
                colour.copy(alpha = 0.16f),
                topLeft = Offset(size.width - shadowWidth - 8.dp.toPx(), size.height - 28.dp.toPx()),
                size = Size(shadowWidth, 20.dp.toPx()),
            )
            // Speed streaks behind a running shoe, sliding in from the left edge.
            if (streaks) {
                val slide = when (playback) {
                    IllustrationPlayback.LOOP -> (fall.value * 3f) % 1f
                    else -> fall.value
                }
                val drift = -28.dp.toPx() * (1f - slide)
                STREAKS.forEach { (y, from, length, alpha) ->
                    val start = Offset(from * size.width + drift, y * size.height)
                    drawLine(
                        colour.copy(alpha = alpha),
                        start = start,
                        end = start + Offset(length * size.width, 0f),
                        strokeWidth = 7.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            // Confetti: each piece falls from above the stage to below it, wrapping round.
            CONFETTI.forEachIndexed { i, (x, start, turn) ->
                val y = ((start + fall.value) % 1f) * (size.height + 40f) - 20f
                rotate(turn * 360f * fall.value + i * 40f, pivot = Offset(x * size.width, y)) {
                    drawRect(pieces[i % pieces.size].copy(alpha = 0.85f), topLeft = Offset(x * size.width, y), size = Size(6.dp.toPx(), 10.dp.toPx()))
                }
            }
        }
        moment.illustrationId?.let { id ->
            Illustration(id, colour, Modifier.size(StageIllustration).offset(x = StageBleed, y = (-8).dp))
        }
    }
}

/** The page's side margin the stage reaches past, and its illustration's size and right bleed. */
private val StageMargin = 20.dp
private val StageIllustration = 230.dp
private val StageBleed = 36.dp

/** Speed streaks: how far down the stage (0–1), where they start and how long they are (0–1 of its width), and how strong. */
private data class Streak(val y: Float, val from: Float, val length: Float, val alpha: Float)

private val STREAKS = listOf(
    Streak(0.46f, -0.05f, 0.40f, 0.55f),
    Streak(0.57f, 0.08f, 0.30f, 0.75f),
    Streak(0.69f, -0.05f, 0.46f, 0.45f),
    Streak(0.80f, 0.03f, 0.35f, 0.65f),
    Streak(0.91f, -0.05f, 0.28f, 0.45f),
)

/** Confetti: across the stage (0–1), where in its fall it starts (0–1), and how far it turns. */
private val CONFETTI = listOf(
    Triple(0.12f, 0.1f, 1.0f), Triple(0.24f, 0.55f, -0.8f), Triple(0.38f, 0.3f, 0.6f),
    Triple(0.66f, 0.75f, -1.2f), Triple(0.78f, 0.2f, 0.9f), Triple(0.9f, 0.6f, -0.5f),
)

/**
 * The remembrance day: quiet and still. A large sprig at 20% resting in the bottom-left corner;
 * "Today", the name, the years (never in a bright colour) and the date, read as one sentence;
 * "Thinking of Nana today."; the quote if the person chose quotes; then "Another quote" and Close.
 * No confetti, no motion, no share.
 */
@Composable
private fun RemembranceDay(moment: Moment, milestone: Milestone, today: LocalDate, onClose: () -> Unit) {
    val name = MomentWording.rememberedName(moment)
    val years = milestone.value?.let { MomentWording.count(milestone.unit, it) }.orEmpty()
    val since = "since ${MomentWording.date(moment)}"
    var another by rememberSaveable { mutableIntStateOf(0) }
    val quotes = RemembranceQuotes.bundled
    val quote = remember(moment, today, another) { quotes.quote(moment, today, another) }
    val opener = rememberLinkOpener()
    var linkFailed by remember(quote) { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(palette.remembranceBackground)) {
        Illustration(
            id = moment.illustrationId ?: MomentKind.REMEMBRANCE.defaultIllustrationId,
            colour = moment.colour.toColor(),
            still = true,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-60).dp, y = 40.dp)
                .size(320.dp)
                .rotate(-8f)
                .alpha(0.2f)
                .clearAndSetSemantics { },
        )
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (milestone.date == today) stringResource(Res.string.celebration_today) else MomentWording.fullDate(milestone.date),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier.clearAndSetSemantics { contentDescription = "$name, $years $since"; heading() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(name, style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 34.sp), color = palette.text, textAlign = TextAlign.Center)
                    Text(years, style = numberStyle().copy(fontSize = 64.sp, lineHeight = 72.sp), color = palette.text, textAlign = TextAlign.Center)
                    Text(since, style = MaterialTheme.typography.bodyLarge, color = palette.textSecondary, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(20.dp))
                Text(stringResource(Res.string.remembrance_thinking, name), style = MaterialTheme.typography.bodyLarge, color = palette.text, textAlign = TextAlign.Center)
                if (quote != null) {
                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider(Modifier.size(width = 64.dp, height = 1.dp), color = palette.hairline)
                    Spacer(Modifier.height(24.dp))
                    Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
                        quote.lines.forEach { line ->
                            Text(line, style = TextStyle(fontFamily = frauncesText(), fontSize = 20.sp, lineHeight = 28.sp), color = palette.text, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (linkFailed) stringResource(Res.string.deck_link_failed) else quote.attribution,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    QuietButton(
                        quote.sourceLabel,
                        onClick = { linkFailed = !opener.open(quote.sourceUrl) },
                        trailing = { ExternalLinkGlyph(palette.text) },
                    )
                }
            }
            Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (quote != null && quotes.quotes.size > 1) {
                    QuietButton(stringResource(Res.string.moment_another_quote), onClick = { another++ }, colour = palette.textSecondary)
                }
                PrimaryButton(stringResource(Res.string.action_close), onClick = onClose)
            }
        }
    }
}
