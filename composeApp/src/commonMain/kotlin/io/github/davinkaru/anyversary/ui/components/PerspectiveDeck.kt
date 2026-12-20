/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import io.github.davinkaru.anyversary.ui.haptics.LocalHaptics
import io.github.davinkaru.anyversary.ui.haptics.HapticEvent
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.davinkaru.anyversary.core.perspective.FactCard
import io.github.davinkaru.anyversary.core.perspective.FactDeck
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.deck_back
import io.github.davinkaru.anyversary.resources.deck_how_we_know
import io.github.davinkaru.anyversary.resources.deck_learn_more
import io.github.davinkaru.anyversary.resources.deck_learn_more_about
import io.github.davinkaru.anyversary.resources.deck_link_failed
import io.github.davinkaru.anyversary.resources.deck_shuffle
import io.github.davinkaru.anyversary.ui.rememberAnnouncer
import io.github.davinkaru.anyversary.ui.rememberLinkOpener
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.motionSpec
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Cards kept laid out at once: the front, the two peeking behind it, and one waiting at the back. */
private const val WINDOW = 4

/** A whole shuffle: the front card lifts, then drops behind the stack. */
private const val SHUFFLE_MILLIS = 750

/** The cards behind move up one place, colour and shadow with them, over the shuffle's last 0.55 s. */
private const val MOVE_MILLIS = 550
private val MoveEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/**
 * A moment's perspective facts as a stacked deck: the title above ("The sky in perspective") with
 * the shuffle button beside it, outside the card so it never moves; the front card with two peeking
 * behind. "How we know" turns the card to its source, with "Learn more on Wikipedia" bottom-right on
 * that side only. The deck is as tall as its tallest card at the current text size, so nothing
 * jumps or clips. New facts and sources are announced. Shows nothing for an empty deck.
 *
 * Built once when the screen opens: the front card, the two peeking (with their real content, partly
 * hidden) and one more at the back are all laid out and kept, each keyed by its place in the deck.
 * A shuffle only moves them, then lays out one more at the back, so no card is ever blank or waits.
 *
 * The stack is lit from the front: the front card is the lightest, with a soft shadow, and each
 * card behind is darker. A card's colour and shadow belong to its place in the stack, so they change
 * as it moves, never after. [onMomentCard] keeps the moment card's own shades; elsewhere the deck
 * sits on a neutral page and uses the neutral ones.
 */
@Composable
fun PerspectiveDeck(deck: FactDeck, colour: Color, modifier: Modifier = Modifier, onMomentCard: Boolean = false) {
    if (deck.isEmpty()) return
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    // A new fact, or its source, is said to the screen reader as it shows: the card's text is a new
    // node, and live regions aren't announced when they first appear.
    val announce = rememberAnnouncer()
    var position by remember(deck) { mutableIntStateOf(0) }
    var flipped by remember(deck) { mutableStateOf(false) }
    val shuffle = remember { Animatable(0f) }
    val turn by animateFloatAsState(if (flipped) 180f else 0f, motionSpec(tween(450)), label = "flip")
    val front = deck.card(position)
    val screen = LocalDensity.current
    val lift = with(screen) { 38.dp.toPx() }
    val peek = with(screen) { 9.dp.toPx() }
    // Front to back, lightest to darkest.
    val faces = if (onMomentCard) {
        listOf(
            palette.text.copy(alpha = 0.10f).compositeOver(palette.raised),
            palette.text.copy(alpha = 0.05f).compositeOver(palette.raised),
            palette.raised,
        )
    } else {
        listOf(palette.deckFront, palette.deckMiddle, palette.deckBack)
    }
    val edge = palette.deckEdge

    fun showNext() {
        if (shuffle.isRunning) return
        // A light tap as the front card leaves.
        haptics.play(HapticEvent.TAP)
        scope.launch {
            // Reduced motion or Still: the cards swap at once, already in their new places' colours.
            if (!reduced) shuffle.animateTo(1f, tween(SHUFFLE_MILLIS, easing = LinearEasing))
            flipped = false
            position++
            shuffle.snapTo(0f)
            announce(deck.card(position).text)
        }
    }

    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = front.topic.title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                color = colour,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (deck.size > 1) {
                IconButton(stringResource(Res.string.deck_shuffle), ::showNext, circle = true) { ShuffleGlyph(colour, Modifier.size(20.dp)) }
            }
        }
        Spacer(Modifier.size(4.dp))
        Box(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
            // The faces that could be the tallest, invisible: they give the stack the height of the
            // tallest one. Every face shares its width and type, so the longest texts are the tallest;
            // a few of each side are measured, not every face of every card, which made opening a
            // moment stall. Laid out once, when the deck opens.
            val tallest = remember(deck) { TallestFaces(deck.cards) }
            Box(Modifier.alpha(0f).clearAndSetSemantics { }) {
                tallest.fronts.forEach { card -> CardFace(card, back = false, onTurn = {}) }
                tallest.backs.forEach { card -> CardFace(card, back = true, onTurn = {}) }
            }
            // The shuffle's clock, 0 to 1 at an even pace; each part eases on its own.
            val clock = shuffle.value
            // The front card's lift and drop.
            val p = FastOutSlowInEasing.transform(clock)
            // How far each card behind has moved up a place, its colour and shadow with it: the last
            // 0.55 s of the shuffle, once the front card has lifted.
            val moveStart = (SHUFFLE_MILLIS - MOVE_MILLIS).toFloat() / SHUFFLE_MILLIS
            val forward = MoveEasing.transform(((clock - moveStart) / (1f - moveStart)).coerceIn(0f, 1f))
            for (slot in 0 until WINDOW) {
                val place = position + slot
                key(place) {
                    val isFront = slot == 0
                    // Where the card is in the stack (0 front, 2 back), as it moves. The leaving card
                    // keeps the front's colour and shadow until it's gone.
                    val at = if (isFront) 0f else {
                        val restingSlot = minOf(slot, 2).toFloat()
                        restingSlot + (minOf(slot - 1, 2) - restingSlot) * forward
                    }
                    val face = faceAt(faces, at)
                    val lit = (1f - at).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .matchParentSize()
                            .zIndex(stackOrder(slot, p))
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                if (isFront) {
                                    // Lifts and tilts, then drops behind the stack.
                                    if (p < 0.5f) {
                                        val t = p / 0.5f
                                        translationY = -lift * t
                                        rotationZ = -3f * t
                                    } else {
                                        val t = (p - 0.5f) / 0.5f
                                        translationY = -lift + (lift + peek * 2) * t
                                        rotationZ = -3f * (1 - t)
                                        val scale = 1f - 0.10f * t
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = 1f - t
                                    }
                                    rotationY = turn
                                    cameraDistance = 12f * density
                                } else {
                                    // Each card behind moves up one place as the front one goes.
                                    val scale = 1f - 0.05f * at
                                    scaleX = scale
                                    scaleY = scale
                                    translationY = peek * at
                                    // The card waiting at the back shows only as the others move up.
                                    if (slot == WINDOW - 1) alpha = forward
                                }
                            }
                            // A soft shadow under the front card only (0 10 18 -10, black at 70%).
                            .dropShadow(CardShape) {
                                radius = 18.dp.toPx()
                                spread = -10.dp.toPx()
                                offset = Offset(0f, 10.dp.toPx())
                                color = Color.Black
                                alpha = 0.7f * lit
                            }
                            .background(face, CardShape)
                            .border(1.dp, edge, CardShape)
                            .then(if (isFront) Modifier else Modifier.clearAndSetSemantics { }),
                    ) {
                        val card = deck.card(place)
                        if (isFront) {
                            // Both sides stay laid out, so turning the card over never waits either.
                            val showingBack = turn > 90f
                            val turnOver = {
                                flipped = !flipped
                                announce(if (flipped) card.howWeKnow else card.text)
                            }
                            Box(Modifier.graphicsLayer { rotationY = 180f; alpha = if (showingBack) 1f else 0f }) {
                                CardFace(card, back = true, onTurn = turnOver, visible = showingBack)
                            }
                            Box(Modifier.graphicsLayer { alpha = if (showingBack) 0f else 1f }) {
                                CardFace(card, back = false, onTurn = turnOver, visible = !showingBack)
                            }
                        } else {
                            CardFace(card, back = false, onTurn = {})
                        }
                    }
                }
            }
        }
    }
}

/** The colour at [at] places from the front of the stack, between the [faces] either side. */
private fun faceAt(faces: List<Color>, at: Float): Color {
    val nearer = at.toInt().coerceIn(0, faces.lastIndex)
    val further = (nearer + 1).coerceAtMost(faces.lastIndex)
    return lerp(faces[nearer], faces[further], at - nearer)
}

/**
 * The cards whose faces could be the tallest: the few with the longest fact, and the few with the
 * longest source text. More than one of each, since line breaks can make a slightly shorter text
 * take an extra line.
 */
private class TallestFaces(cards: List<FactCard>) {
    val fronts = cards.sortedByDescending { it.text.length }.take(CANDIDATES)
    val backs = cards.sortedByDescending { it.howWeKnow.length }.take(CANDIDATES)
}

private const val CANDIDATES = 4

/** Draw order: the front on top while it lifts, then behind every other card as it drops back. */
private fun stackOrder(slot: Int, progress: Float): Float =
    if (slot == 0) (if (progress < 0.5f) WINDOW.toFloat() else -1f) else (WINDOW - slot).toFloat()

private val CardShape = RoundedCornerShape(18.dp)

/**
 * One side of a card: the fact with "How we know", or its source with "Back to the fact" and the
 * link. [visible] false hides the side from screen readers and touch while it's turned away.
 */
@Composable
private fun CardFace(card: FactCard, back: Boolean, onTurn: () -> Unit, visible: Boolean = true) {
    val opener = rememberLinkOpener()
    val announce = rememberAnnouncer()
    val linkFailedText = stringResource(Res.string.deck_link_failed)
    var linkFailed by remember(card.id) { mutableStateOf(false) }
    val hidden = if (visible) Modifier else Modifier.clearAndSetSemantics { }
    Column(Modifier.fillMaxWidth().then(hidden).padding(start = 16.dp, end = 10.dp, top = 14.dp, bottom = 6.dp)) {
        if (!back) {
            Text(
                text = card.text,
                style = TextStyle(fontFamily = frauncesText(), fontSize = 17.sp, lineHeight = 23.5.sp),
                color = palette.text,
                modifier = Modifier.padding(end = 8.dp),
            )
        } else {
            Text(
                text = if (linkFailed) linkFailedText else card.howWeKnow,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                color = palette.text,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        Spacer(Modifier.size(6.dp))
        if (visible) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                QuietButton(
                    text = stringResource(if (back) Res.string.deck_back else Res.string.deck_how_we_know),
                    onClick = onTurn,
                    colour = palette.textOnTint,
                    size = 12.sp,
                    weight = FontWeight.Normal,
                    underline = true,
                )
                if (back) {
                    QuietButton(
                        text = stringResource(Res.string.deck_learn_more),
                        onClick = {
                            linkFailed = !opener.open(card.source.url)
                            // Said on every failed tap, since the text doesn't change the second time.
                            if (linkFailed) announce(linkFailedText)
                        },
                        colour = palette.textOnTint,
                        size = 12.sp,
                        weight = FontWeight.SemiBold,
                        accessibleLabel = stringResource(Res.string.deck_learn_more_about, card.source.topic),
                        leading = { ExternalLinkGlyph(palette.textOnTint, Modifier.size(12.dp)) },
                    )
                }
            }
        } else {
            // The same space, so both sides measure alike; nothing to press while turned away.
            Spacer(Modifier.size(MinTouchTarget))
        }
    }
}
