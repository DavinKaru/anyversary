/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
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
import io.github.davinkaru.anyversary.ui.rememberLinkOpener
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.motionSpec
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * A moment's perspective facts as a stacked deck: the title above ("The sky in perspective") with
 * the shuffle button beside it, outside the card so it never moves; the front card with two peeking
 * behind. "How we know" turns the card to its source, with "Learn more on Wikipedia" bottom-right on
 * that side only. The deck is as tall as its tallest card at the current text size, so nothing
 * jumps or clips. New facts and sources are announced. Shows nothing for an empty deck.
 */
@Composable
fun PerspectiveDeck(deck: FactDeck, colour: Color, modifier: Modifier = Modifier) {
    if (deck.isEmpty()) return
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    var position by remember(deck) { mutableIntStateOf(0) }
    var flipped by remember(deck) { mutableStateOf(false) }
    val shuffle = remember { Animatable(0f) }
    val turn by animateFloatAsState(if (flipped) 180f else 0f, motionSpec(tween(450)), label = "flip")
    val front = deck.card(position)
    val screen = LocalDensity.current
    val lift = with(screen) { 38.dp.toPx() }
    val peek1 = with(screen) { 9.dp.toPx() }
    val peek2 = with(screen) { 18.dp.toPx() }
    val surface = palette.tintedSurface(colour)

    fun showNext() {
        if (shuffle.isRunning) return
        scope.launch {
            if (!reduced) shuffle.animateTo(1f, tween(750))
            flipped = false
            position++
            shuffle.snapTo(0f)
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
                IconButton(stringResource(Res.string.deck_shuffle), ::showNext) { ShuffleGlyph(palette.text) }
            }
        }
        Spacer(Modifier.size(4.dp))
        Box(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
            // Every face of every card, invisible: they give the stack the height of the tallest one.
            Box(Modifier.alpha(0f).clearAndSetSemantics { }) {
                deck.cards.forEach { card ->
                    CardFace(card, back = false, onTurn = {})
                    CardFace(card, back = true, onTurn = {})
                }
            }
            val p = shuffle.value
            val forward = ((p - 0.3f) / 0.7f).coerceIn(0f, 1f)
            // The two cards peeking behind; they move up a place as the front one goes to the back.
            if (deck.size > 2) {
                Box(
                    Modifier.matchParentSize().zIndex(0f).graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        val scale = 0.90f + 0.05f * forward
                        scaleX = scale
                        scaleY = scale
                        translationY = peek2 - (peek2 - peek1) * forward
                    }.background(surface, CardShape).border(1.dp, palette.hairline, CardShape).clearAndSetSemantics { },
                )
            }
            if (deck.size > 1) {
                Box(
                    Modifier.matchParentSize().zIndex(1f).graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        val scale = 0.95f + 0.05f * forward
                        scaleX = scale
                        scaleY = scale
                        translationY = peek1 * (1 - forward)
                    }.background(surface, CardShape).border(1.dp, palette.hairline, CardShape).clearAndSetSemantics { },
                )
            }
            // The front card: lifts and tilts, then drops behind the stack; turns over for its source.
            val lifting = p < 0.5f
            Box(
                Modifier
                    .matchParentSize()
                    .zIndex(if (lifting) 2f else -1f)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        if (lifting) {
                            val t = p / 0.5f
                            translationY = -lift * t
                            rotationZ = -3f * t
                        } else {
                            val t = (p - 0.5f) / 0.5f
                            translationY = -lift + (lift + peek2) * t
                            rotationZ = -3f * (1 - t)
                            val scale = 1f - 0.10f * t
                            scaleX = scale
                            scaleY = scale
                        }
                        rotationY = turn
                        cameraDistance = 12f * density
                    }
                    .background(surface, CardShape)
                    .border(1.dp, palette.hairline, CardShape),
            ) {
                val showingBack = turn > 90f
                Box(Modifier.graphicsLayer { rotationY = if (showingBack) 180f else 0f }) {
                    CardFace(
                        card = front,
                        back = showingBack,
                        onTurn = { flipped = !flipped },
                        live = true,
                    )
                }
            }
        }
    }
}

private val CardShape = RoundedCornerShape(22.dp)

/** One side of a card: the fact with "How we know", or its source with "Back to the fact" and the link. */
@Composable
private fun CardFace(card: FactCard, back: Boolean, onTurn: () -> Unit, live: Boolean = false) {
    val opener = rememberLinkOpener()
    var linkFailed by remember(card.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 18.dp, bottom = 4.dp)) {
        val liveRegion = if (live) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
        if (!back) {
            Text(
                text = card.text,
                style = TextStyle(fontFamily = frauncesText(), fontSize = 18.sp, lineHeight = 26.sp),
                color = palette.text,
                modifier = Modifier.padding(end = 8.dp).then(liveRegion),
            )
        } else {
            Text(
                text = if (linkFailed) stringResource(Res.string.deck_link_failed) else card.howWeKnow,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                color = palette.textOnTint,
                modifier = Modifier.padding(end = 8.dp).then(liveRegion),
            )
        }
        Spacer(Modifier.size(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            QuietButton(
                text = stringResource(if (back) Res.string.deck_back else Res.string.deck_how_we_know),
                onClick = onTurn,
            )
            if (back) {
                QuietButton(
                    text = stringResource(Res.string.deck_learn_more),
                    onClick = { linkFailed = !opener.open(card.source.url) },
                    accessibleLabel = stringResource(Res.string.deck_learn_more_about, card.source.topic),
                    trailing = { ExternalLinkGlyph(palette.text) },
                )
            }
        }
    }
}
