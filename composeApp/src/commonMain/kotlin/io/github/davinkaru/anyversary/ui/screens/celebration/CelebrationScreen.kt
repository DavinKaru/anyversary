/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.celebration

import io.github.davinkaru.anyversary.ui.haptics.HapticEvent
import io.github.davinkaru.anyversary.ui.haptics.LocalHaptics
import io.github.davinkaru.anyversary.ui.haptics.QuietHaptics
import io.github.davinkaru.anyversary.resources.remembrance_source_label
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.em
import io.github.davinkaru.anyversary.core.moment.MomentColour
import kotlin.math.sin
import kotlin.math.PI
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.zIndex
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
import androidx.compose.runtime.mutableFloatStateOf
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
        // Remembrance is quiet: no haptics on its day, whatever it holds.
        QuietHaptics { RemembranceDay(moment, milestone, today, onClose = onDone) }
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
    val haptics = LocalHaptics.current
    LaunchedEffect(milestone) { haptics.play(HapticEvent.SUCCESS) }

    val words = remember(moment, milestone) { MomentWording.celebration(moment, milestone) }
    val since = remember(moment) { MomentWording.celebrationSince(moment) }
    val sentence = listOfNotNull(words.sentence, since).joinToString(" ")
    val next = remember(moment, milestone) { engine.nextMilestone(moment, milestone.date) }

    // The candles' light lies behind the whole page, so it fades out all round; it follows the stage.
    val candles = moment.illustrationId == "cake"
    val stage = remember { StagePosition() }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.tinted(colour))
            .then(if (candles) Modifier.onPlaced { stage.page = it }.candleGlow(palette.candleLight, top = { stage.top }) else Modifier)
            .safeDrawingPadding(),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (milestone.date == today) stringResource(Res.string.celebration_today) else MomentWording.fullDate(milestone.date),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = palette.textSecondary,
                )
                Text(
                    moment.title,
                    style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp),
                    color = palette.text,
                    modifier = Modifier.semantics { heading() },
                )
            }
            // Behind the words: what rises off an illustration (a guitar's notes) never covers a long title.
            Stage(moment, colour, Modifier.zIndex(-1f).then(if (candles) Modifier.onGloballyPositioned(stage::moved) else Modifier))
            Column(
                Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = sentence },
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val wordsStyle = TextStyle(fontFamily = frauncesText(), fontSize = 26.sp, lineHeight = 32.sp)
                if (words.lead.isNotEmpty()) Text(words.lead, style = wordsStyle, color = palette.text)
                Text(words.number, style = numberStyle().copy(fontSize = 96.sp, lineHeight = 0.95.em, letterSpacing = (-3).sp), color = colour)
                if (words.rest.isNotEmpty()) Text(words.rest, style = wordsStyle, color = palette.text)
                if (since != null) {
                    Text(since, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp), color = palette.textSecondary)
                }
            }
            factUnits()?.let { units ->
                val deck = remember(moment, today, units) { PerspectiveFacts().deck(moment, today, units) }
                PerspectiveDeck(deck, colour)
            }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // "Next: 28th birthday on 2 August 2027", centred just above the buttons.
            if (next != null) {
                val what = MomentWording.milestoneName(moment, next) ?: MomentWording.milestoneLine(moment, next)
                Text(
                    stringResource(Res.string.celebration_next, what, MomentWording.date(next.date)),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            val share = when (val owner = moment.owner) {
                is Owner.Someone -> stringResource(Res.string.celebration_send_to, owner.name)
                is Owner.Ours -> stringResource(Res.string.celebration_send_to, owner.withName)
                Owner.Mine -> stringResource(Res.string.celebration_share)
            }
            PrimaryButton(share, onClick = onShare, colour = colour)
            // A quiet text button, as the design draws it.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                QuietButton(doneLabel, onClick = onDone, colour = palette.text)
            }
        }
    }
}

/**
 * The stage, the full width of the screen: the illustration performing boldly on its right, tilted
 * and bleeding off the edge, over a soft ground shadow in the moment's colour, with a few pieces of
 * confetti bobbing in place above it. A running shoe sprints with speed streaks rushing past it
 * from right to left, each fading in and out. Confetti and streaks follow the motion setting: move
 * for a few seconds then rest (Gentle), keep moving (loop), or hold still.
 *
 * Only the sides are cropped, at the screen's edges. A tall illustration (the cake's flames) reaches
 * a little above the stage, into the gap under the title; the page draws the stage behind its words.
 */
@Composable
private fun Stage(moment: Moment, colour: Color, modifier: Modifier = Modifier) {
    val playback = LocalIllustrationPlayback.current
    val clock = remember { Animatable(0f) }
    LaunchedEffect(playback) {
        when (playback) {
            IllustrationPlayback.STILL -> clock.snapTo(0f)
            // Gentle never runs past five seconds.
            IllustrationPlayback.GENTLE -> clock.animateTo(STAGE_SECONDS, tween((STAGE_SECONDS * 1000).toInt(), easing = LinearEasing))
            IllustrationPlayback.LOOP -> clock.animateTo(
                STAGE_SECONDS,
                infiniteRepeatable(tween((STAGE_SECONDS * 1000).toInt(), easing = LinearEasing), RepeatMode.Restart),
            )
        }
    }
    val moving = clock.isRunning
    val lighter = lerp(colour, palette.text, 0.45f)
    val pieces = listOf(colour, palette.text, MomentColour.ROSE.toColor(), MomentColour.SKY.toColor())
    val streaks = moment.illustrationId == "shoe"
    Box(
        modifier
            // Edge to edge: out past the page's side margins.
            .layout { measurable, constraints ->
                val margins = (StageMargin * 2).roundToPx()
                val width = constraints.maxWidth + margins
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(constraints.maxWidth, placeable.height) { placeable.place(-margins / 2, 0) }
            }
            .height(228.dp)
            // Nothing hangs over the next page as they slide past each other.
            .drawWithContent { clipRect(top = -size.height, bottom = size.height * 2) { this@drawWithContent.drawContent() } }
            .clearAndSetSemantics { },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock.value
            // A soft ground shadow on the stage's floor, under the illustration.
            val shadowWidth = 220.dp.toPx()
            drawOval(
                colour.copy(alpha = 0.16f),
                topLeft = Offset(size.width - shadowWidth - 10.dp.toPx(), size.height - 22.dp.toPx()),
                size = Size(shadowWidth, 22.dp.toPx()),
            )
            // Speed streaks behind a running shoe, rushing right to left and fading in and out.
            if (streaks) {
                STREAKS.forEachIndexed { i, streak ->
                    val phase = if (moving) (((t - streak.delay) / STREAK_SECONDS) % 1f + 1f) % 1f else 0.5f
                    val shown = if (moving && t < streak.delay) 0f else sin(phase * PI.toFloat())
                    val drift = (50f - 130f * phase).dp.toPx()
                    val start = Offset(streak.from * size.width + drift, streak.y * size.height)
                    drawLine(
                        (if (i % 2 == 0) colour else lighter).copy(alpha = 0.85f * shown),
                        start = start,
                        end = start + Offset(streak.length * size.width, 0f),
                        strokeWidth = streak.thickness.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            // Confetti bobbing in place, up and to the right, above the illustration.
            CONFETTI.forEachIndexed { i, piece ->
                val wave = sin((t / CONFETTI_SECONDS + piece.phase) * 2f * PI.toFloat())
                val x = piece.x * size.width + 2.dp.toPx() * wave
                val y = piece.y * size.height - 6.dp.toPx() * wave
                rotate(25f * wave + piece.turn, pivot = Offset(x, y)) {
                    drawRoundRect(
                        pieces[i % pieces.size].copy(alpha = 0.9f),
                        topLeft = Offset(x, y),
                        size = Size(piece.w.dp.toPx(), piece.h.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx()),
                    )
                }
            }
        }
        moment.illustrationId?.let { id ->
            Illustration(id, colour, Modifier.size(StageIllustration).offset(x = StageBleed, y = (-8).dp).rotate(-9f))
        }
    }
}

/**
 * Where the stage is on the page, for the light behind it: [top] in pixels, not a number until it's
 * placed. It changes as the page scrolls, so read it only while drawing.
 */
private class StagePosition {
    var page: LayoutCoordinates? = null
    var top by mutableFloatStateOf(Float.NaN)
        private set

    fun moved(stage: LayoutCoordinates) {
        page?.takeIf { it.isAttached }?.let { top = it.localPositionOf(stage, Offset.Zero).y }
    }
}

/** The page's side margin the stage reaches past, and its illustration's size and right bleed. */
private val StageMargin = 20.dp
private val StageIllustration = 230.dp
private val StageBleed = 36.dp

/** How long the stage moves under Gentle (no more than five seconds), a streak's pass, and a confetti bob. */
private const val STAGE_SECONDS = 5f
private const val STREAK_SECONDS = 2.6f
private const val CONFETTI_SECONDS = 4f

/**
 * Speed streaks: how far down the stage (0–1), where they start and how long they are (0–1 of its
 * width), how thick (dp), and how long after the others each sets off (s).
 */
private data class Streak(val y: Float, val from: Float, val length: Float, val thickness: Float, val delay: Float)

private val STREAKS = listOf(
    Streak(0.46f, -0.05f, 0.40f, 8f, 0f),
    Streak(0.57f, 0.08f, 0.30f, 6f, 0.35f),
    Streak(0.69f, -0.05f, 0.46f, 10f, 0.15f),
    Streak(0.80f, 0.03f, 0.35f, 6f, 0.7f),
    Streak(0.91f, -0.05f, 0.28f, 8f, 0.5f),
)

/** Confetti: where it rests (0–1 across and down the stage), its size (dp), tilt and where in its bob it starts. */
private data class Confetto(val x: Float, val y: Float, val w: Float, val h: Float, val turn: Float, val phase: Float)

private val CONFETTI = listOf(
    Confetto(0.52f, 0.10f, 10f, 5f, 12f, 0.0f),
    Confetto(0.62f, 0.28f, 7f, 7f, -20f, 0.3f),
    Confetto(0.70f, 0.06f, 6f, 6f, 30f, 0.55f),
    Confetto(0.80f, 0.22f, 10f, 5f, -8f, 0.2f),
    Confetto(0.88f, 0.12f, 6f, 6f, 18f, 0.75f),
    Confetto(0.58f, 0.36f, 7f, 7f, -32f, 0.45f),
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
                .offset(x = (-150).dp, y = 120.dp)
                .size(440.dp)
                .rotate(-8f)
                .alpha(0.2f)
                .clearAndSetSemantics { },
        )
        // "Today" at the top, the name, years and quote centred down the middle, the buttons at the foot.
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    if (milestone.date == today) stringResource(Res.string.celebration_today) else MomentWording.fullDate(milestone.date),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = palette.textSecondary,
                )
                Column(Modifier.padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(
                        Modifier.clearAndSetSemantics { contentDescription = "$name, $years $since"; heading() },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(name, style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 26.sp, lineHeight = 31.sp), color = palette.text, textAlign = TextAlign.Center)
                        Text(years, style = numberStyle().copy(fontSize = 64.sp, lineHeight = 1.em), color = palette.text, textAlign = TextAlign.Center)
                        Text(since, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp), color = palette.textSecondary, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        stringResource(Res.string.remembrance_thinking, name),
                        style = TextStyle(fontFamily = frauncesText(), fontSize = 19.sp, lineHeight = 27.5.sp),
                        color = palette.textOnTint,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 280.dp),
                    )
                    if (quote != null) {
                        HorizontalDivider(Modifier.padding(vertical = 24.dp).size(width = 40.dp, height = 1.dp), color = palette.controlEdge)
                        Column(
                            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // In quotation marks, as a quote.
                            quote.lines.forEachIndexed { i, line ->
                                val opened = if (i == 0) "“$line" else line
                                val closed = if (i == quote.lines.lastIndex) "$opened”" else opened
                                Text(closed, style = TextStyle(fontFamily = frauncesText(), fontSize = 20.sp, lineHeight = 29.sp), color = palette.text, textAlign = TextAlign.Center)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (linkFailed) stringResource(Res.string.deck_link_failed) else quote.attribution,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        QuietButton(
                            quote.sourceLabel,
                            onClick = { linkFailed = !opener.open(quote.sourceUrl) },
                            colour = palette.textOnTint,
                            size = 12.sp,
                            weight = FontWeight.SemiBold,
                            accessibleLabel = stringResource(Res.string.remembrance_source_label, quote.sourceSite),
                            leading = { ExternalLinkGlyph(palette.textOnTint, Modifier.size(12.dp)) },
                        )
                    }
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (quote != null && quotes.quotes.size > 1) {
                        QuietButton(
                            stringResource(Res.string.moment_another_quote),
                            onClick = { another++ },
                            colour = palette.textSecondary,
                            size = 14.sp,
                            weight = FontWeight.Normal,
                            underline = true,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    // Quiet, like the rest of the day: outlined, not filled.
                    SecondaryButton(stringResource(Res.string.action_close), onClick = onClose)
                }
            }
        }
    }
}
