/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.components.ArrowGlyph
import io.github.davinkaru.anyversary.resources.home_back_to_today
import io.github.davinkaru.anyversary.core.moment.MomentColour
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.layout.onGloballyPositioned
import io.github.davinkaru.anyversary.ui.components.FrostedPane
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.lazy.LazyListState
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.snapshotFlow
import io.github.davinkaru.anyversary.ui.haptics.LocalHaptics
import io.github.davinkaru.anyversary.ui.haptics.HapticEvent
import io.github.davinkaru.anyversary.ui.launch.landingPill
import androidx.compose.foundation.layout.Arrangement
import io.github.davinkaru.anyversary.core.milestone.MilestoneSize
import io.github.davinkaru.anyversary.ui.components.sharedMomentPart
import io.github.davinkaru.anyversary.ui.components.MomentPart
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.home.TimelineEntry
import io.github.davinkaru.anyversary.core.home.TimelineSections
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.empty_today
import io.github.davinkaru.anyversary.resources.home_celebrate
import io.github.davinkaru.anyversary.resources.home_open_moment
import io.github.davinkaru.anyversary.resources.home_tap_to_celebrate
import io.github.davinkaru.anyversary.resources.milestones_waiting
import io.github.davinkaru.anyversary.ui.components.FrostedBars
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.ThreadDot
import io.github.davinkaru.anyversary.ui.components.edgeFade
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.illustration.IllustrationMode
import io.github.davinkaru.anyversary.ui.theme.frauncesDisplay
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Today's card illustration and how far it bleeds past the card's right edge. */
private val TodayIllustration = 112.dp
private val TodayBleed = 24.dp

/** How close to the top of the upcoming milestones (in rows) the timeline reaches further ahead. */
private const val NEAR_TOP = 4

/** The width of the thread's gutter, and the illustration in place of each dot. */
private val Gutter = 34.dp
private val RowIllustration = 30.dp

/**
 * The timeline: one vertical thread with "Today" in the middle of the screen, upcoming milestones
 * above (the furthest at the top) and past ones below. Today's milestones are cards just under the
 * Today line. The page fades toward the header and the fog and fully beneath them.
 */
@Composable
internal fun TimelineTab(
    timeline: TimelineSections,
    today: LocalDate,
    bars: FrostedBars,
    reach: Int,
    onNearTop: () -> Unit,
    waiting: Int,
    onOpenMoment: (MomentId) -> Unit,
    onCelebrate: (MomentId) -> Unit,
    onOpenWaiting: () -> Unit,
    shared: Boolean = false,
    onTodayPlaced: ((Offset) -> Unit)? = null,
    backToToday: Int = 0,
    onTodayAway: (TodayAway?) -> Unit = {},
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Half a screen of room at each end, so Today can sit mid-screen however few milestones
        // lie on either side of it.
        val half = maxHeight / 2
        val list = rememberLazyListState()
        val todayIndex = timeline.upcoming.size
        var placed by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (placed) return@LaunchedEffect
            list.scrollToItem(todayIndex)
            // The Today line's middle, not its top, in the middle of the screen.
            val line = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == todayIndex }
            if (line != null) list.scrollBy(line.size / 2f)
            placed = true
        }
        // Near the top of what's upcoming, ask for further ahead; the new milestones arrive above,
        // and the list keeps its place, so scrolling up carries on.
        val nearTop by remember { derivedStateOf { list.firstVisibleItemIndex <= NEAR_TOP } }
        LaunchedEffect(nearTop, placed, reach) {
            if (nearTop && placed) onNearTop()
        }
        // Ticks as the timeline moves: one when Today crosses the middle of the screen, either way,
        // and a fainter one when the first row of a new year reaches it. Nothing per row, and
        // nothing while gliding back to today, which lands with its own thud.
        val haptics = LocalHaptics.current
        var gliding by remember { mutableStateOf(false) }
        LaunchedEffect(list, timeline, waiting, placed) {
            if (!placed) return@LaunchedEffect
            val pastStart = todayIndex + 1 + timeline.today.size + (if (waiting > 0) 1 else 0)
            var side: Boolean? = null
            var year: Int? = null
            snapshotFlow { list.middleOfTimeline(todayIndex, pastStart, timeline, today) }
                .distinctUntilChanged()
                .collect { middle ->
                    when {
                        gliding -> Unit
                        side != null && middle.todayAbove != side -> haptics.play(HapticEvent.TICK)
                        // Remembrance stays quiet, even when its row starts a year.
                        year != null && middle.year != null && middle.year != year && !middle.remembrance ->
                            haptics.play(HapticEvent.FAINT_TICK)
                    }
                    side = middle.todayAbove
                    if (middle.year != null) year = middle.year
                }
        }
        // Back to today: home shows a pill while the Today line is fully out of view (above the
        // header or below the fog), pointing towards it. Tapping it, or the Timeline tab while on
        // the timeline, glides back so Today rests mid-screen again, landing with a soft thud.
        // Keyed by where Today is in the list: it moves down as further milestones arrive above.
        val onAway by rememberUpdatedState(onTodayAway)
        LaunchedEffect(list, todayIndex, bars) {
            snapshotFlow { list.todayAway(todayIndex, bars) }.collect { onAway(it) }
        }
        DisposableEffect(Unit) { onDispose { onAway(null) } }
        var todaySize by remember { mutableIntStateOf(0) }
        LaunchedEffect(list, todayIndex) {
            snapshotFlow { list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == todayIndex }?.size }
                .collect { size -> if (size != null) todaySize = size }
        }
        val reduced = LocalReducedMotion.current
        suspend fun returnToToday() {
            if (gliding) return
            gliding = true
            try {
                val line = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == todayIndex }
                if (reduced) {
                    // Nothing may move: straight there.
                    list.scrollToItem(todayIndex)
                    list.scrollBy(todaySize / 2f)
                } else if (line != null) {
                    list.animateScrollBy(line.offset + line.size / 2f, BackToTodayGlide)
                } else {
                    // Far away: start a screen short of Today on its side, then glide the rest.
                    val screen = list.layoutInfo.viewportSize.height.toFloat()
                    val start = if (list.firstVisibleItemIndex > todayIndex) screen else -screen
                    list.scrollToItem(todayIndex)
                    list.scrollBy(start)
                    list.animateScrollBy(-start + todaySize / 2f, BackToTodayGlide)
                }
                haptics.play(HapticEvent.THUD)
            } finally {
                gliding = false
            }
        }
        // A tap on the Timeline tab while on the timeline (a count, so each tap asks once).
        var handledRequest by rememberSaveable { mutableIntStateOf(backToToday) }
        LaunchedEffect(backToToday, placed) {
            if (!placed || backToToday == handledRequest) return@LaunchedEffect
            handledRequest = backToToday
            returnToToday()
        }

        // A moment has many rows; only the one tapped carries its parts into the moment's card (and back).
        var openedRow by rememberSaveable { mutableStateOf<String?>(null) }
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(top = half, bottom = half),
            modifier = Modifier.fillMaxSize().edgeFade(bars),
        ) {
            // A remembrance never moves: opening one, nothing travels from its row into the card.
            items(timeline.upcoming, key = { "up-${it.moment.id.value}-${it.milestone.date}" }) { entry ->
                val row = "up-${entry.moment.id.value}-${entry.milestone.date}"
                TimelineRow(entry, shared = shared && openedRow == row && entry.moment.kind != MomentKind.REMEMBRANCE, onOpen = {
                    openedRow = row
                    onOpenMoment(entry.moment.id)
                })
            }
            item(key = "today") { TodayLine(today, onTodayPlaced) }
            items(timeline.today, key = { "today-${it.moment.id.value}" }) { entry ->
                TodayCard(entry, onCelebrate = { onCelebrate(entry.moment.id) })
            }
            if (waiting > 0) {
                item(key = "waiting") {
                    ThreadSlot {
                        QuietButton(pluralStringResource(Res.plurals.milestones_waiting, waiting, waiting), onOpenWaiting)
                    }
                }
            }
            items(timeline.past, key = { "past-${it.moment.id.value}-${it.milestone.date}" }) { entry ->
                val row = "past-${entry.moment.id.value}-${entry.milestone.date}"
                TimelineRow(entry, shared = shared && openedRow == row && entry.moment.kind != MomentKind.REMEMBRANCE, onOpen = {
                    openedRow = row
                    onOpenMoment(entry.moment.id)
                })
            }
        }
    }
}

/** Where the Today line is, when it's fully out of view. */
internal enum class TodayAway { ABOVE, BELOW }

/**
 * Whether the Today line is out of view: above the header, below where the fog begins, or off the
 * list altogether. Null while any of it shows between them.
 */
private fun LazyListState.todayAway(todayIndex: Int, bars: FrostedBars): TodayAway? {
    val info = layoutInfo
    val line = info.visibleItemsInfo.firstOrNull { it.index == todayIndex }
        ?: return if (firstVisibleItemIndex > todayIndex) TodayAway.ABOVE else TodayAway.BELOW
    // The list's own coordinates start at its top edge, under the header, as the bars' do.
    val top = (line.offset - info.viewportStartOffset).toFloat()
    val bottom = top + line.size
    return when {
        bottom <= bars.headerBottom -> TodayAway.ABOVE
        bars.fogTop > 0f && top >= bars.fogTop -> TodayAway.BELOW
        else -> null
    }
}

/** A decelerating glide, like a flick settling: about 0.75 s. */
private val BackToTodayGlide = tween<Float>(durationMillis = 750, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f))

/**
 * "Back to today" over home: above every bar, so neither the header nor the fog ever fades or covers
 * it. Today above: centred 12 dp under the header, pointing up. Today below: centred 16 dp above the
 * top of what the fog holds ("Add a moment", or the Undo message above it), pointing down.
 */
@Composable
internal fun BoxScope.BackToToday(away: TodayAway?, bars: FrostedBars, onClick: () -> Unit) {
    val reduced = LocalReducedMotion.current
    val density = LocalDensity.current
    val underHeader = with(density) { bars.headerBottom.toDp() } + 12.dp
    val aboveFog = with(density) { (bars.pageHeight - bars.fogTop).coerceAtLeast(0f).toDp() } - FogClearTop + 16.dp
    PillSlot(away == TodayAway.ABOVE, reduced, bars, Modifier.align(Alignment.TopCenter).padding(top = underHeader)) { glass ->
        BackToTodayPill(up = true, glass = glass, bars = bars, onClick = onClick)
    }
    PillSlot(away == TodayAway.BELOW, reduced, bars, Modifier.align(Alignment.BottomCenter).padding(bottom = aboveFog.coerceAtLeast(0.dp))) { glass ->
        BackToTodayPill(up = false, glass = glass, bars = bars, onClick = onClick)
    }
}

/**
 * Fades and rises the pill in over 0.25 s, and fades it out; with reduced motion it just appears.
 * Its glass (the page blurred beneath it) fades with it.
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun PillSlot(
    visible: Boolean,
    reduced: Boolean,
    bars: FrostedBars,
    modifier: Modifier,
    content: @Composable (FrostedPane) -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = if (reduced) EnterTransition.None else fadeIn(tween(PILL_FADE)) + slideInVertically(tween(PILL_FADE)) { it / 4 },
        exit = if (reduced) ExitTransition.None else fadeOut(tween(PILL_FADE)),
        modifier = modifier,
    ) {
        val glass = remember { FrostedPane(PillCorner) }
        val shown by transition.animateFloat(
            transitionSpec = { if (reduced) snap() else tween(PILL_FADE) },
            label = "glass",
        ) { if (it == EnterExitState.Visible) 1f else 0f }
        SideEffect { glass.alpha = shown }
        DisposableEffect(glass) {
            bars.panes.add(glass)
            onDispose { bars.panes.remove(glass) }
        }
        content(glass)
    }
}

private const val PILL_FADE = 250
private val PillCorner = 22.dp

/**
 * "Back to today": an amber dot like today's on the thread, the words in cream, and an arrow
 * towards today, on dark glass (the page blurred beneath, under 92% of the header's tint) with a
 * faint cream edge and a soft shadow. At least 48 dp tall. Read as its words.
 */
@Composable
private fun BackToTodayPill(up: Boolean, glass: FrostedPane, bars: FrostedBars, onClick: () -> Unit) {
    val shape = RoundedCornerShape(PillCorner)
    val amber = MomentColour.AMBER.toColor()
    Row(
        Modifier
            .onGloballyPositioned { glass.place(bars, it) }
            .shadow(12.dp, shape)
            .focusRing(PillCorner)
            .clip(shape)
            .background(palette.headerGlass.copy(alpha = 0.92f))
            .border(1.dp, palette.text.copy(alpha = 0.22f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // A 10 dp dot with a faint halo.
        Canvas(Modifier.size(18.dp).clearAndSetSemantics { }) {
            drawCircle(amber.copy(alpha = 0.2f), radius = size.minDimension / 2)
            drawCircle(amber, radius = 5.dp.toPx())
        }
        Text(
            stringResource(Res.string.home_back_to_today),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
            color = palette.text,
        )
        ArrowGlyph(up, palette.text, Modifier.size(16.dp).clearAndSetSemantics { })
    }
}

/**
 * What sits at the middle of the screen: whether Today is above it, and the year of the row there
 * (today's year around the Today line and its cards; null in the empty room at either end).
 */
private data class TimelineMiddle(val todayAbove: Boolean, val year: Int?, val remembrance: Boolean)

private fun LazyListState.middleOfTimeline(todayIndex: Int, pastStart: Int, timeline: TimelineSections, today: LocalDate): TimelineMiddle {
    val info = layoutInfo
    val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
    val line = info.visibleItemsInfo.firstOrNull { it.index == todayIndex }
    val todayAbove = if (line != null) line.offset + line.size / 2 < middle else firstVisibleItemIndex > todayIndex
    val index = info.visibleItemsInfo.firstOrNull { it.offset <= middle && it.offset + it.size > middle }?.index
    val entry = when {
        index == null -> null
        index < todayIndex -> timeline.upcoming.getOrNull(index)
        index >= pastStart -> timeline.past.getOrNull(index - pastStart)
        else -> return TimelineMiddle(todayAbove, today.year, remembrance = false)
    }
    return TimelineMiddle(todayAbove, entry?.milestone?.date?.year, entry?.moment?.kind == MomentKind.REMEMBRANCE)
}

/** The thread's line through a gutter-wide strip on the left of whatever sits beside it. */
private fun Modifier.thread(colour: Color): Modifier = drawBehind {
    val x = (20.dp + Gutter / 2).toPx()
    drawLine(colour, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
}

/** Something on the thread that isn't a milestone: the line runs past it in the gutter. */
@Composable
private fun ThreadSlot(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().thread(palette.hairline).padding(start = 20.dp + Gutter + 12.dp, end = 20.dp)) { content() }
}

/**
 * One milestone on the thread: the moment's still illustration on a dark circle (masking the line),
 * the sentence with its number in the moment's colour, and when it is on the right. Past ones dim.
 */
@Composable
private fun TimelineRow(entry: TimelineEntry, shared: Boolean, onOpen: () -> Unit) {
    val moment = entry.moment
    val colour = moment.colour.toColor()
    val past = entry.daysFromToday < 0
    val sentence = entry.sentence
    val relative = if (past) MomentWording.ago(-entry.daysFromToday) else MomentWording.inTime(entry.daysFromToday)
    val date = MomentWording.shortDate(entry.milestone.date)
    val openLabel = stringResource(Res.string.home_open_moment)
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = 56.dp)
            .thread(palette.hairline)
            .focusRing(14.dp)
            // Read as one: the sentence, then when ("in 12 days, 18 Dec 2026").
            .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onOpen)
            .padding(start = 20.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The illustration sits at the top of the row, on the thread.
        Box(Modifier.width(Gutter).fillMaxHeight().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.size(Gutter).clip(CircleShape).background(palette.background), contentAlignment = Alignment.Center) {
                val id = moment.illustrationId
                val dim = if (past) 0.5f else 1f
                if (id != null) {
                    Illustration(
                        id,
                        colour,
                        Modifier.size(RowIllustration).sharedMomentPart(moment.id, MomentPart.ILLUSTRATION, shared).alpha(dim).clearAndSetSemantics { },
                        still = true,
                    )
                } else {
                    ThreadDot(colour, glow = false, modifier = Modifier.size(14.dp).alpha(dim))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        // The words and when, over a hairline that separates the rows.
        val rule = palette.raised
        Row(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .drawBehind { drawLine(rule, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx()) }
                .padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Big milestones (powers of ten from 100, every anniversary) read a size up.
            val big = entry.milestone.size == MilestoneSize.BIG
            Text(
                buildAnnotatedString {
                    append(sentence.before)
                    withStyle(SpanStyle(color = colour, fontWeight = FontWeight.SemiBold)) { append(sentence.number) }
                    append(sentence.after)
                },
                style = TextStyle(fontFamily = frauncesText(), fontSize = if (big) 20.sp else 17.sp, lineHeight = if (big) 25.sp else 21.sp),
                color = if (past) palette.textSecondary else palette.text,
                // The row's number is the next milestone, not the card's count, so it stays put; only
                // the illustration travels to the card.
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    relative,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = if (past) palette.textOnTint else palette.text,
                    textAlign = TextAlign.End,
                )
                Text(date, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = palette.textSecondary, textAlign = TextAlign.End)
            }
        }
    }
}

/**
 * "Today · 6 Dec 2026" on the thread, with a hairline across. [onPlaced] hears where the thread
 * crosses the pill, where today's moment lands as the app opens; the pill pops in as it does.
 */
@Composable
private fun TodayLine(today: LocalDate, onPlaced: ((Offset) -> Unit)?) {
    // A cream pill on the left, the line running on to the right.
    Row(
        Modifier.fillMaxWidth().thread(palette.hairline).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .landingPill(onPlaced, threadFromLeft = Gutter / 2)
                .clip(CircleShape)
                .background(palette.text)
                .padding(horizontal = 11.dp, vertical = 5.dp),
        ) {
            Text(
                stringResource(Res.string.empty_today, MomentWording.shortDate(today)),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = palette.background,
            )
        }
        Box(Modifier.weight(1f).height(1.dp).background(palette.controlEdge))
    }
}

/**
 * A milestone landing today, as a card filled with the moment's colour: the lead ("Sam turns"),
 * the big number, the rest ("of running") and "Tap to celebrate", with the illustration peeking in
 * from the top-right corner, playing Gentle motion in poster tones. A remembrance is dark and
 * quiet instead: the sentence alone, beside a still sprig.
 */
@Composable
private fun TodayCard(entry: TimelineEntry, onCelebrate: () -> Unit) {
    val moment = entry.moment
    val remembrance = moment.kind == MomentKind.REMEMBRANCE
    val colour = moment.colour.toColor()
    val celebrate = stringResource(Res.string.home_celebrate)
    val shape = RoundedCornerShape(18.dp)
    val sentence = entry.sentence
    val ink = if (remembrance) palette.text else palette.background
    // Beside the thread, which runs on past it, not across it.
    Box(Modifier.fillMaxWidth().thread(palette.hairline).padding(start = 20.dp + Gutter + 12.dp, end = 20.dp, top = 4.dp, bottom = 10.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 86.dp)
                .focusRing(18.dp)
                .clip(shape)
                .then(
                    if (remembrance) {
                        Modifier.background(palette.raised).border(1.dp, palette.controlEdge, shape)
                    } else {
                        Modifier.background(colour)
                    },
                )
                .clickable(role = Role.Button, onClickLabel = celebrate, onClick = onCelebrate)
                // The split lines are read as one sentence; "Celebrate" is the action's name.
                .semantics { contentDescription = sentence.text },
        ) {
            val id = if (remembrance) "sprig" else moment.illustrationId
            if (id != null) {
                Illustration(
                    id = id,
                    colour = colour,
                    mode = if (remembrance) IllustrationMode.NORMAL else IllustrationMode.POSTER,
                    still = remembrance,
                    // Centred down the card's right side, about its height, bleeding off the right edge.
                    modifier = Modifier.align(Alignment.CenterEnd).offset(x = TodayBleed).size(TodayIllustration).clearAndSetSemantics { },
                )
            }
            // Clear of the illustration's visible part on the right.
            Column(
                Modifier
                    .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = TodayIllustration - TodayBleed + 8.dp)
                    .clearAndSetSemantics { },
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (remembrance) {
                    Text(sentence.text, style = TextStyle(fontFamily = frauncesText(), fontSize = 19.sp, lineHeight = 25.sp), color = ink)
                } else {
                    val lead = sentence.before.trim()
                    if (lead.isNotEmpty()) Text(lead, style = TextStyle(fontFamily = frauncesText(), fontSize = 16.sp, lineHeight = 21.sp), color = ink)
                    Text(
                        sentence.number.ifEmpty { sentence.text },
                        style = TextStyle(fontFamily = frauncesDisplay(), fontSize = 30.sp, lineHeight = 32.sp),
                        color = ink,
                    )
                    val rest = sentence.after.trim()
                    if (rest.isNotEmpty() && sentence.number.isNotEmpty()) {
                        Text(rest, style = TextStyle(fontFamily = frauncesText(), fontSize = 17.sp, lineHeight = 22.sp), color = ink)
                    }
                    Text(
                        stringResource(Res.string.home_tap_to_celebrate),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = ink,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}
