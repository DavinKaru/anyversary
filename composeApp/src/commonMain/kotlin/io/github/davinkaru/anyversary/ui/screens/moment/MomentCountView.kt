/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.card.MomentCount
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.moment_count_just_days
import io.github.davinkaru.anyversary.resources.moment_count_years_months_days
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.frauncesDisplay
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A moment's count: its sentence with the years, months and days in large numbers down the left, a
 * line to each. Swiping the numbers, or tapping the dots under them, changes them to just the days
 * and back: the years and months fade and the days number grows and rolls up to the total, following
 * the finger. When nothing may move, it swaps as the finger lifts. Under a month both are the same
 * days, so there's nothing to swipe and no dots.
 *
 * A screen reader hears the whole sentence as a heading, and the dots as a button that switches it.
 *
 * The number on the moment's tile doesn't travel here as the card opens: it's one number and this is
 * several lines, so it would stretch over them. It fades with its tile instead.
 */
@Composable
internal fun MomentCountView(id: MomentId, count: MomentCount, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val still by rememberUpdatedState(LocalReducedMotion.current)
    val swipe = rememberSaveable(id.value, saver = CountSwipe.Saver) { CountSwipe(justDays = false) }

    Column(modifier.fillMaxWidth()) {
        if (count.lead.isNotEmpty()) {
            Text(
                count.lead,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 26.sp),
                color = palette.text.copy(alpha = SOFT),
                modifier = Modifier.padding(bottom = 6.dp).clearAndSetSemantics { },
            )
        }
        // The dots are part of what's swiped: their touch target reaches over the numbers.
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (count.switches) Modifier.pointerInput(swipe) { swipeCount(swipe, scope) { still } } else Modifier),
        ) {
            val spoken = count.spoken(justDays = count.switches && swipe.justDays)
            CountNumbers(
                count,
                progress = { if (count.switches) swipe.progress else 0f },
                Modifier.clearAndSetSemantics {
                    contentDescription = spoken
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            if (count.switches) CountDots(swipe, onTurn = { swipe.settle(!swipe.justDays, scope, still) })
        }
        if (count.after.isNotEmpty()) {
            Text(
                count.after,
                style = TextStyle(fontFamily = frauncesText(), fontSize = 19.sp, lineHeight = 25.sp),
                color = palette.text,
                modifier = Modifier.padding(top = if (count.switches) 0.dp else 6.dp).clearAndSetSemantics { },
            )
        }
    }
}

/** Which way the count shows, and how far a swipe or a tap has taken it between the two. */
@Stable
internal class CountSwipe(justDays: Boolean) {
    /** Whether it rests on (or is on its way to) just the days. */
    var justDays by mutableStateOf(justDays)
        private set

    /** From 0, the full date, to 1, just the days. Read it only while drawing: it changes every frame. */
    var progress by mutableFloatStateOf(if (justDays) 1f else 0f)
        private set

    private var settling: Job? = null

    /** Stops where it is, under a finger that has just landed. */
    fun hold() {
        settling?.cancel()
        settling = null
    }

    /** Whether there's anywhere for the count to go when a finger moves [by] pixels sideways. */
    fun takes(by: Float): Boolean = if (by < 0f) progress < 1f else progress > 0f

    /** Follows the finger to [to]. */
    fun moveTo(to: Float) {
        progress = to.coerceIn(0f, 1f)
    }

    /** Comes to rest on one of the two, slowing as it lands; at once when nothing may move ([still]). */
    fun settle(justDays: Boolean, scope: CoroutineScope, still: Boolean) {
        hold()
        this.justDays = justDays
        val target = if (justDays) 1f else 0f
        if (still) progress = target
        val from = progress
        if (from == target) return
        val millis = SETTLE_MILLIS + SETTLE_MORE_MILLIS * abs(target - from)
        settling = scope.launch {
            animate(from, target, animationSpec = tween(millis.roundToInt(), easing = SlowToLand)) { value, _ -> progress = value }
        }
    }

    companion object {
        /** A settle takes 140 ms, and up to 420 more the further there is to go. */
        private const val SETTLE_MILLIS = 140
        private const val SETTLE_MORE_MILLIS = 420
        private val SlowToLand = Easing { 1f - (1f - it) * (1f - it) * (1f - it) }

        val Saver: Saver<CountSwipe, Boolean> = Saver(save = { it.justDays }, restore = { CountSwipe(it) })
    }
}

/** How far a finger goes to take the count from one way to the other, and the least that turns it. */
private val SwipeWhole = 220.dp
private val SwipeEnough = 40.dp

/**
 * Sideways swipes on the count. It takes a swipe only when there's somewhere for the count to go
 * that way; otherwise it leaves it, and the deck turns to the next or previous moment. Scrolling the
 * card up and down is left alone, and so is a touch that lands while the card or the deck is still
 * moving: that touch is theirs.
 */
private suspend fun PointerInputScope.swipeCount(swipe: CountSwipe, scope: CoroutineScope, still: () -> Boolean) {
    awaitEachGesture {
        // Seen on its way down to the dots, so a press on them, which they use up, can still become a
        // swipe. A scroll still moving has used the touch by now, and this waits for the next one.
        val down = awaitFirstDown(pass = PointerEventPass.Initial)
        awaitPointerEvent(PointerEventPass.Main)
        swipe.hold()
        val from = swipe.progress
        var moved = 0f
        fun follow() {
            if (!still()) swipe.moveTo(from - moved / SwipeWhole.toPx())
        }
        val taken = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
            // Which way is told from where the finger landed: a slow one can arrive exactly at the slop,
            // with nothing over it. A quick flick up the card can pass both slops in one step, so it's
            // a swipe only when it's more across than up or down.
            val travel = change.position - down.position
            if (swipe.takes(travel.x) && abs(travel.x) > abs(travel.y)) {
                change.consume()
                moved = over
            }
        }
        var across = 0f
        if (taken != null) {
            follow()
            var x = taken.position.x
            val lifted = horizontalDrag(taken.id) { change ->
                moved += change.positionChange().x
                x = change.position.x
                change.consume()
                follow()
            }
            if (lifted) across = x - down.position.x
        }
        val enough = SwipeEnough.toPx()
        val turnTo = if (across < -enough) true else if (across > enough) false else swipe.justDays
        swipe.settle(turnTo, scope, still())
    }
}

/**
 * The two dots under the numbers, the one showing lighter. Small and neutral, so they aren't taken
 * for the deck's own dots. The button around them is 48 dp tall but takes only 28 dp of the column:
 * the rest reaches over what's above and below.
 */
@Composable
private fun CountDots(swipe: CountSwipe, onTurn: () -> Unit) {
    val label = stringResource(if (swipe.justDays) Res.string.moment_count_years_months_days else Res.string.moment_count_just_days)
    val on = palette.textOnTint
    val off = palette.controlEdge
    // Changes once in a swipe, so the card these are drawn on isn't drawn again every frame.
    val days by remember(swipe) { derivedStateOf { swipe.progress >= 0.5f } }
    Box(
        Modifier
            .layout { measurable, _ ->
                val target = measurable.measure(Constraints())
                val overlap = DotsOverlap.roundToPx()
                layout(target.width, target.height - overlap * 2) { target.place(0, -overlap) }
            }
            .size(MinTouchTarget)
            .focusRing(12.dp)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onTurn)
            .semantics { contentDescription = label }
            .drawBehind {
                val radius = DotSize.toPx() / 2
                val first = Offset(DotsIndent.toPx() + radius, size.height / 2)
                drawCircle(if (days) off else on, radius, first)
                drawCircle(if (days) on else off, radius, first.copy(x = first.x + (DotSize + DotsGap).toPx()))
            },
    )
}

private val DotSize = 5.dp
private val DotsGap = 6.dp
private val DotsIndent = 2.dp
private val DotsOverlap = 10.dp

/** The units and the lead are a little quieter than the numbers. */
private const val SOFT = 0.92f

/** The numbers and their units, drawn [progress] of the way from the full date to just the days. */
@Composable
private fun CountNumbers(count: MomentCount, progress: () -> Float, modifier: Modifier) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val numbers = frauncesDisplay()
    val words = frauncesText()
    // The units follow the text size up to a point; past it, the numbers beside them would shrink too far.
    val unitSize = with(density) { min(UnitSize.toPx(), LargestUnit.toPx()) }
    val drawing = remember(count, measurer, numbers, words, unitSize) {
        CountDrawing(count, CountText(measurer, density.density, numbers, words, unitSize))
    }
    if (count.switches) {
        LaunchedEffect(drawing) {
            delay(OPENING_MILLIS)
            drawing.digitsToRoll().forEach { digit ->
                withFrameNanos { }
                drawing.measure(digit)
            }
        }
    }
    val colour = palette.text
    Spacer(
        modifier
            .layout { measurable, constraints ->
                val fit = drawing.fit(constraints.maxWidth.toFloat())
                val placeable = measurable.measure(Constraints.fixed(fit.fullWidth.roundToInt(), fit.height.roundToInt()))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            // A layer of its own: a swipe redraws the numbers, not the card and its illustration.
            .graphicsLayer()
            .drawBehind { with(drawing) { draw(progress(), colour) } },
    )
}

/** Long enough for the card to have opened, before the digits a swipe will need are measured. */
private const val OPENING_MILLIS = 600L

private val UnitSize = 28.sp
private val LargestUnit = 38.dp

/** Measures the count's text, each piece once and at its largest; it's scaled as it's drawn. */
private class CountText(
    private val measurer: TextMeasurer,
    /** The pixels in a dp. */
    val dp: Float,
    private val numbers: FontFamily,
    private val words: FontFamily,
    val unitSize: Float,
) {
    /** The size the numbers are measured at, in pixels. */
    val numberSize = CountFit.TOTAL * dp

    private val glyphs = HashMap<Char, TextLayoutResult>()

    /** One character of a number, measured when it's first asked for. */
    fun glyph(char: Char): TextLayoutResult = glyphs.getOrPut(char) { measure(char.toString(), numbers, numberSize) }

    fun advance(char: Char?): Float = if (char == null) 0f else glyph(char).size.width.toFloat()

    fun number(text: String): TypedNumber {
        if (text.length == 1) return TypedNumber(text, FloatArray(1), advance(text[0]))
        val typed = measure(text, numbers, numberSize)
        val tracking = TRACKING * numberSize
        return TypedNumber(
            text,
            left = FloatArray(text.length) { typed.getHorizontalPosition(it, usePrimaryDirection = true) + tracking * it },
            width = typed.size.width + tracking * (text.length - 1),
        )
    }

    fun unit(text: String): TextLayoutResult = measure(text, words, unitSize)

    // The size is given in pixels, so the text setting, already in it, isn't applied again.
    private fun measure(text: String, family: FontFamily, size: Float) = measurer.measure(
        text,
        TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = (size / dp).sp),
        overflow = TextOverflow.Visible,
        softWrap = false,
        maxLines = 1,
        density = Density(dp, fontScale = 1f),
    )

    private companion object {
        /** The numbers are drawn a little tight, in ems. */
        const val TRACKING = -0.03f
    }
}

/**
 * Where each character of [text] stands when the whole number is typed, the font's kerning included.
 * Its digits are drawn one by one in these places, so at rest it's spaced exactly as typed.
 */
private class TypedNumber(val text: String, val left: FloatArray, val width: Float)

/** Draws the count at any point of the swipe. What it needs is measured once; drawing only places it. */
private class CountDrawing(count: MomentCount, private val text: CountText) {
    private class Line(val number: TypedNumber, val unit: TextLayoutResult)

    private val lines = count.full.map { Line(text.number(it.number), text.unit(it.unit)) }

    /** The days in the full date, which grow into the total: its last line, when it has days. */
    private val days: Line? = lines.last().takeIf { count.daysInFull != null }
    private val others = if (days == null) lines else lines.dropLast(1)

    private val total = text.number(count.total.number)
    private val totalUnit = if (count.full.last().unit == count.total.unit) lines.last().unit else text.unit(count.total.unit)
    private val slots = digitSlots(days?.number?.text.orEmpty(), total.text)
    private val newPlaces = slots.count { it.from == null }

    /** The digits that pass during a swipe, for [measure] ahead of it: one a frame, so none is held up. */
    fun digitsToRoll(): Set<Char> = slots.flatMapTo(LinkedHashSet()) { slot -> (0..slot.steps).mapNotNull(slot::at) }

    fun measure(digit: Char) {
        text.glyph(digit)
    }

    private var fit: CountFit? = null
    private var fittedTo = -1f

    /** The sizes for [width], worked out again only when it changes. */
    fun fit(width: Float): CountFit {
        fit?.let { if (width == fittedTo) return it }
        fittedTo = width
        return CountFit.within(
            width = width,
            lines = lines.map { it.width() },
            total = Line(total, totalUnit).width(),
            unitSize = text.unitSize,
            dp = text.dp,
        ).also { fit = it }
    }

    private fun Line.width() = CountLineWidth(number.width / text.numberSize, unit.size.width.toFloat())

    fun DrawScope.draw(progress: Float, colour: Color) {
        val fit = fit ?: return
        val motion = CountMotion(progress)
        if (motion.others > 0f) {
            val aside = -OthersMove.toPx() * (1f - motion.others)
            others.forEachIndexed { index, line -> drawLine(line, index, aside, fit, colour, motion.others) }
        }
        if (days != null || motion.arriving > 0f) drawDays(fit, motion, colour)
    }

    /** A line of years or months. */
    private fun DrawScope.drawLine(line: Line, index: Int, x: Float, fit: CountFit, colour: Color, alpha: Float) {
        val scale = fit.number / text.numberSize
        val middle = fit.lineHeight * (index + 0.5f)
        withTransform({ translate(x, middle); scale(scale, scale, Offset.Zero) }) {
            line.number.text.forEachIndexed { at, char -> drawChar(char, line.number.left[at], 0f, colour, alpha) }
        }
        val left = x + line.number.width * scale + CountFit.UNIT_GAP.dp.toPx()
        drawUnit(line.unit, left, middle + numberBaseline * scale, fit.unitScale, colour, alpha)
    }

    /** The days number, wherever it has grown and rolled to, and its unit: beside it, then with the total. */
    private fun DrawScope.drawDays(fit: CountFit, motion: CountMotion, colour: Color) {
        val size = mix(fit.number, fit.total, motion.grow)
        val scale = size / text.numberSize
        val landed = fit.totalTop + fit.total / 2
        val middle = mix(fit.lineHeight * (lines.size - 0.5f), landed, motion.grow)
        val alpha = if (days == null) motion.arriving else 1f
        // With no days to open out from, each digit rolls in its final place.
        val opened = if (days == null) 1f else motion.roll
        withTransform({ translate(0f, middle); scale(scale, scale, Offset.Zero) }) {
            slots.forEachIndexed { index, slot ->
                val from = if (slot.from == null) 0f else days?.number?.left?.get(index - newPlaces) ?: 0f
                val left = mix(from, total.left[index], opened)
                val width = mix(text.advance(slot.from), text.advance(slot.to), opened)
                drawSlot(slot, left, width, motion.roll, opened, colour, alpha)
            }
        }
        if (days != null && motion.others > 0f) {
            val grown = size / fit.number
            val left = mix(days.number.width, total.width, motion.roll) * scale + CountFit.UNIT_GAP.dp.toPx() * grown
            drawUnit(days.unit, left, middle + numberBaseline * scale, fit.unitScale * grown, colour, motion.others)
        }
        if (motion.totalUnit > 0f) {
            val baseline = if (fit.totalUnitBeside) {
                landed + numberBaseline * fit.total / text.numberSize
            } else {
                fit.totalUnitMiddle + baselineBelowMiddle(totalUnit) * fit.totalUnitScale
            }
            drawUnit(totalUnit, fit.totalUnitLeft, baseline, fit.totalUnitScale, colour, motion.totalUnit)
        }
    }

    /**
     * One digit, rolled [roll] of its way: the digit leaving above and the next one arriving below,
     * seen through a window one line high. A place that wasn't there is [opened] so far.
     */
    private fun DrawScope.drawSlot(slot: DigitSlot, left: Float, width: Float, roll: Float, opened: Float, colour: Color, alpha: Float) {
        val rolled = slot.steps * roll
        val step = floor(rolled).toInt()
        val part = rolled - step
        // Centred while it passes; the first and last fill their place exactly.
        fun drawRolled(char: Char?, y: Float) {
            if (char != null) drawChar(char, left + (width - text.advance(char)) / 2, y, colour, alpha)
        }
        // At rest nothing is cut, so a digit that reaches past its own width shows whole.
        if (roll == 0f || roll == 1f || slot.steps == 0) {
            drawRolled(slot.at(step), 0f)
            return
        }
        val height = text.numberSize
        val slack = height * EDGE * if (slot.from == null) opened else 1f
        // A comma hangs below the line the digits stand in.
        val below = if (slot.to.isDigit()) 0f else height * EDGE
        clipRect(left - slack, -height / 2, left + width + slack, height / 2 + below) {
            drawRolled(slot.at(step), -part * height)
            drawRolled(slot.at(step + 1), (1f - part) * height)
        }
    }

    /** One character of a number, its line centred on [middle]. */
    private fun DrawScope.drawChar(char: Char, x: Float, middle: Float, colour: Color, alpha: Float) {
        val glyph = text.glyph(char)
        drawText(glyph, colour, Offset(x, middle - glyph.size.height / 2f), alpha)
    }

    private fun DrawScope.drawUnit(unit: TextLayoutResult, x: Float, baseline: Float, scale: Float, colour: Color, alpha: Float) {
        withTransform({ translate(x, baseline); scale(scale, scale, Offset.Zero) }) {
            drawText(unit, colour, Offset(0f, -unit.firstBaseline), alpha * SOFT)
        }
    }

    /** How far the numbers' baseline is below the middle of their line, at the size they're measured. */
    private val numberBaseline = baselineBelowMiddle(text.glyph(lines[0].number.text[0]))

    private fun baselineBelowMiddle(layout: TextLayoutResult): Float = layout.firstBaseline - layout.size.height / 2f

    private companion object {
        /** How far the years and months slide as they fade. */
        val OthersMove = 48.dp

        /** How far past its place a digit may show while it rolls, in ems: some reach past their own width. */
        const val EDGE = 0.08f
    }
}
