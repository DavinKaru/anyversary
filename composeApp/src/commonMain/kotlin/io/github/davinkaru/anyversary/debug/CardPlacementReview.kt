/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.debug

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.illustration.IllustrationCatalog
import io.github.davinkaru.anyversary.core.illustration.IllustrationUse
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.ui.illustration.CardArtBox
import io.github.davinkaru.anyversary.ui.illustration.CardIllustration
import io.github.davinkaru.anyversary.ui.illustration.cardArtBox
import io.github.davinkaru.anyversary.ui.illustration.cardPlacementOutline
import io.github.davinkaru.anyversary.ui.theme.AnyversaryColours
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.numberStyle
import io.github.davinkaru.anyversary.ui.theme.toColor

/** The kinds of card to review on: the five celebrating kinds look alike; remembrance is quieter. */
private enum class ReviewCard(val label: String, val kicker: String, val remembrance: Boolean = false) {
    BIRTHDAY("birthday", "Someone else’s birthday"),
    ANNIVERSARY("anniversary", "Your anniversary"),
    STARTED("started", "Something you started together"),
    ACHIEVED("achieved", "Something someone else achieved"),
    OTHER("other", "A moment you share"),
    REMEMBRANCE("remembrance", "Remembrance", remembrance = true),
}

/**
 * Debug builds only (from the illustration gallery): every illustration on a moment card as its
 * placement in art/motifs.json puts it, for reviewing all 64 in one pass. Choose the card's kind,
 * the phone's width (the card is the screen less 16 dp a side), the text size (up to Android's
 * largest, 200%) and the colour; "outlines" shows the art box (green) and the must-show area
 * (amber). The text stands in for the card's (kicker, title, a long number, the sentence's end)
 * and keeps clear of the art box the same way. Remembrance shows only its quiet illustrations,
 * still, as a remembrance card would.
 */
@Composable
internal fun CardPlacementReview(onBack: () -> Unit) {
    var kind by remember { mutableStateOf(ReviewCard.BIRTHDAY) }
    var phoneWidth by remember { mutableFloatStateOf(390f) }
    var textScale by remember { mutableFloatStateOf(1f) }
    var colour by remember { mutableStateOf(MomentColour.AMBER) }
    var outlines by remember { mutableStateOf(false) }
    val box = cardArtBox()
    val illustrations = IllustrationCatalog.all.filter { !kind.remembrance || it.use == IllustrationUse.QUIET }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
        TextButton(onClick = onBack) { Text("Back", style = MaterialTheme.typography.labelLarge) }
        Text("On the moment card", style = MaterialTheme.typography.headlineMedium)
        Text(
            if (box == null) "The illustration data hasn't loaded." else "${illustrations.size} illustrations. Art box ${box.width.toInt()} × ${box.height.toInt()} dp in the card's top-right corner.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Chips {
            ReviewCard.entries.forEach { option -> FilterChip(selected = option == kind, onClick = { kind = option }, label = { Text(option.label) }) }
        }
        Chips {
            listOf(320f, 360f, 390f, 430f).forEach { w -> FilterChip(selected = w == phoneWidth, onClick = { phoneWidth = w }, label = { Text("${w.toInt()} dp") }) }
            listOf(1f, 1.5f, 2f).forEach { s -> FilterChip(selected = s == textScale, onClick = { textScale = s }, label = { Text("text ${(s * 100).toInt()}%") }) }
            FilterChip(selected = outlines, onClick = { outlines = !outlines }, label = { Text("outlines") })
        }
        Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MomentColour.entries.forEach { option ->
                Box(
                    Modifier
                        .size(28.dp)
                        .background(option.toColor(), CircleShape)
                        .border(2.dp, if (option == colour) AnyversaryColours.TextPrimary else Color.Transparent, CircleShape)
                        .clickable { colour = option },
                )
            }
        }
        if (box == null) return@Column
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(illustrations, key = { it.id }) { illustration ->
                // The card at the chosen phone width, scrolling sideways if this screen is narrower.
                Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    Column(Modifier.width((phoneWidth - 32f).dp)) {
                        Text(illustration.id, style = MaterialTheme.typography.labelSmall, color = AnyversaryColours.TextSecondary)
                        val density = LocalDensity.current
                        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale)) {
                            ReviewCardView(illustration.id, illustration.name, kind, colour.toColor(), box, outlines)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Chips(content: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/** A stand-in for the moment card's top: the illustration in its art box, the text beside it. */
@Composable
private fun ReviewCardView(id: String, name: String, kind: ReviewCard, colour: Color, box: CardArtBox, outlines: Boolean) {
    val shape = RoundedCornerShape(box.corner.dp)
    val remembrance = kind.remembrance
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (remembrance) {
                    Modifier.background(AnyversaryColours.Raised).border(1.dp, AnyversaryColours.Hairline, shape)
                } else {
                    Modifier.background(colour.copy(alpha = 0.10f).compositeOver(AnyversaryColours.Background)).border(1.dp, colour.copy(alpha = 0.25f), shape)
                },
            ),
    ) {
        CardIllustration(id, colour, Modifier.align(Alignment.TopEnd).size(box.width.dp, box.height.dp), still = remembrance)
        if (outlines) {
            Canvas(Modifier.align(Alignment.TopEnd).size(box.width.dp, box.height.dp)) {
                val scale = size.width / box.width
                drawRect(Color(0xFF50FF78), style = Stroke(1.dp.toPx()))
                cardPlacementOutline(id)?.let { corners ->
                    val path = Path().apply {
                        corners.forEachIndexed { i, c -> if (i == 0) moveTo(c.x * scale, c.y * scale) else lineTo(c.x * scale, c.y * scale) }
                        close()
                    }
                    drawPath(path, Color(0xFFFFC46B), style = Stroke(1.dp.toPx()))
                }
                drawCircle(Color(0xFF50FF78), radius = 2.dp.toPx(), center = Offset(size.width, 0f))
            }
        }
        // The card's text column: 20 dp in, clear of the art box by 8 dp, at least as tall as it.
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 22.dp, bottom = 22.dp, end = (box.width + 8f).dp)
                .heightIn(min = (box.height - 22f).dp),
        ) {
            Text(kind.kicker, style = MaterialTheme.typography.labelLarge, color = AnyversaryColours.TextOnTint)
            Spacer(Modifier.height(6.dp))
            Text(
                if (remembrance) "Remembering Nana" else "My first ${name.lowercase()}",
                style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 26.sp, lineHeight = 32.sp),
                color = AnyversaryColours.TextPrimary,
            )
            Spacer(Modifier.height(16.dp))
            Text("It’s been", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp), color = AnyversaryColours.TextPrimary)
            BasicText(
                if (remembrance) "12" else "10,000",
                style = numberStyle().copy(fontSize = 76.sp, lineHeight = 1.em, color = AnyversaryColours.TextPrimary),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 48.sp, maxFontSize = 76.sp, stepSize = 2.sp),
            )
            Text(
                if (remembrance) "years since we said goodbye" else "days since it began",
                style = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 28.sp),
                color = AnyversaryColours.TextPrimary,
            )
        }
    }
}
