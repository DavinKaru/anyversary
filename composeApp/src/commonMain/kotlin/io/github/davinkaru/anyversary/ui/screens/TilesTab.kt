/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import io.github.davinkaru.anyversary.ui.components.sharedMomentPart
import io.github.davinkaru.anyversary.ui.components.MomentPart
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.home.HomeTile
import io.github.davinkaru.anyversary.core.home.HomeTiles
import io.github.davinkaru.anyversary.core.home.TileSize
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.home_celebrate
import io.github.davinkaru.anyversary.resources.home_open_moment
import io.github.davinkaru.anyversary.resources.home_remembering
import io.github.davinkaru.anyversary.resources.home_tap_to_celebrate
import io.github.davinkaru.anyversary.resources.home_today
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.illustration.IllustrationMode
import io.github.davinkaru.anyversary.ui.theme.frauncesDisplay
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import org.jetbrains.compose.resources.stringResource

private val Gap = 12.dp
private val SmallTile = 132.dp

/** The illustration's size, and how much of it shows inside the tile's bottom-right corner. */
private val TileIllustration = 92.dp
private val IllustrationShowing = 68.dp

/**
 * Tiles: every moment in a two-column grid, sized by how close its next milestone is (today's
 * fills two columns and two rows, the next two are twice as tall, a remembrance is wide and
 * quiet). Rows grow with their words; at the largest text sizes the grid is one column.
 */
@Composable
internal fun TilesTab(
    tiles: List<HomeTile>,
    padding: PaddingValues,
    onOpenMoment: (MomentId) -> Unit,
    onCelebrate: (MomentId) -> Unit,
    shared: Boolean = false,
) {
    val columns = if (LocalDensity.current.fontScale >= 1.5f) 1 else 2
    val rows = HomeTiles.rows(tiles, columns)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 8.dp,
            start = 20.dp,
            end = 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        items(rows, key = { row -> row.joinToString { it.moment.id.value } }) { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                row.forEach { tile ->
                    val celebrates = tile.isToday && tile.size == TileSize.LARGE
                    Tile(
                        tile = tile,
                        single = columns == 1,
                        // Today's big tile opens the celebration, so nothing travels into a card.
                        shared = shared && !celebrates,
                        onClick = { if (celebrates) onCelebrate(tile.moment.id) else onOpenMoment(tile.moment.id) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                // A lone tile at the end keeps its column's width.
                if (columns == 2 && row.size == 1 && !row.single().size.fullWidth) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun minHeight(size: TileSize, single: Boolean): Dp = when {
    single -> if (size == TileSize.LARGE) SmallTile * 1.5f else SmallTile
    size == TileSize.LARGE || size == TileSize.TALL -> SmallTile * 2 + Gap
    size == TileSize.WIDE -> SmallTile
    else -> SmallTile
}

/**
 * One tile: the moment's title, how far it has come ("9,988 days"), and its next milestone
 * ("10,000 days in 12 days"), with the illustration cropped into the bottom-right corner. The
 * number and next-milestone line keep clear of the illustration's visible part. Today's tile is
 * filled with the moment's colour and its illustration plays Gentle motion in poster tones; the
 * others are still. No progress bar: the next-milestone line says it.
 */
@Composable
private fun Tile(tile: HomeTile, single: Boolean, shared: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val moment = tile.moment
    val colour = moment.colour.toColor()
    val today = tile.size == TileSize.LARGE
    val remembrance = tile.size == TileSize.WIDE
    val shape = RoundedCornerShape(22.dp)
    val ink = if (today) palette.background else palette.text
    val quiet = if (today) palette.background else palette.textSecondary
    val label = stringResource(if (today) Res.string.home_celebrate else Res.string.home_open_moment)

    Box(
        modifier
            .heightIn(min = minHeight(tile.size, single))
            .focusRing(22.dp)
            .clip(shape)
            .then(
                when {
                    today -> Modifier.background(colour)
                    remembrance -> Modifier.background(palette.remembranceBackground).border(1.dp, palette.hairline, shape)
                    else -> Modifier.background(palette.tintedSurface(colour)).border(1.dp, palette.hairline, shape)
                },
            )
            // Read as one: title, count, next milestone.
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
    ) {
        moment.illustrationId?.let { id ->
            Illustration(
                id = id,
                colour = colour,
                mode = if (today) IllustrationMode.POSTER else IllustrationMode.NORMAL,
                still = !today || remembrance,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = TileIllustration - IllustrationShowing, y = TileIllustration - IllustrationShowing)
                    .size(TileIllustration)
                    .sharedMomentPart(moment.id, MomentPart.ILLUSTRATION, shared)
                    .clearAndSetSemantics { },
            )
        }
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text(moment.title, style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.sharedMomentPart(moment.id, MomentPart.TITLE, shared))
            if (remembrance) Text(stringResource(Res.string.home_remembering), style = MaterialTheme.typography.bodyMedium, color = quiet)
            Spacer(Modifier.height(12.dp))
            Spacer(Modifier.weight(1f))
            Column(Modifier.padding(end = IllustrationShowing)) {
                val count = tile.countNow
                val number = when {
                    today -> tile.next?.let { next -> next.value?.let { MomentWording.count(next.unit, it) } }
                    count != null -> MomentWording.count(tile.countUnit, count)
                    else -> null
                }
                if (number != null) {
                    WholeNumberText(
                        number,
                        style = TextStyle(fontFamily = frauncesDisplay(), fontSize = if (today) 40.sp else 28.sp, lineHeight = if (today) 46.sp else 34.sp),
                        color = ink,
                        modifier = Modifier.sharedMomentPart(moment.id, MomentPart.NUMBER, shared),
                    )
                }
                nextLine(tile)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = quiet) }
                if (today) {
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(Res.string.home_tap_to_celebrate), style = MaterialTheme.typography.labelLarge, color = ink)
                }
            }
        }
    }
}

/** "10,000 days in 12 days", "Today", or nothing for a remembrance or a moment with nothing to come. */
@Composable
private fun nextLine(tile: HomeTile): String? {
    val next = tile.next ?: return null
    val days = tile.daysUntil ?: return null
    if (tile.size == TileSize.WIDE) return null
    if (days == 0L) return stringResource(Res.string.home_today)
    val what = next.value?.let { MomentWording.count(next.unit, it) } ?: MomentWording.timelineLine(tile.moment, next).text
    return "$what ${MomentWording.inTime(days)}"
}

/**
 * A count like "27,927 days" that may wrap between words but never inside one: when a line breaks
 * inside a word (the number wider than the room the tile leaves beside its illustration), the text
 * steps down in size and is laid out again, hidden until it fits, but no smaller than
 * [MIN_COUNT_SIZE]. A plain Text rather than one that measures its room first, so the tile row can
 * still ask for its height.
 */
@Composable
private fun WholeNumberText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    var scale by remember(text, style) { mutableFloatStateOf(1f) }
    var fits by remember(text, style) { mutableStateOf(false) }
    val smallest = MIN_COUNT_SIZE.value / style.fontSize.value
    Text(
        text,
        style = style.copy(fontSize = style.fontSize * scale, lineHeight = style.lineHeight * scale),
        color = color,
        onTextLayout = { layout ->
            val brokenWord = (0 until layout.lineCount - 1).any { line ->
                val end = layout.getLineEnd(line)
                end in 1 until text.length && !text[end - 1].isWhitespace() && !text[end].isWhitespace()
            }
            if (brokenWord && scale > smallest) {
                scale = maxOf(scale - 0.05f, smallest)
            } else {
                fits = true
            }
        },
        modifier = modifier.drawWithContent { if (fits) drawContent() },
    )
}

/** The smallest a tile's count gets to keep a number whole. */
private val MIN_COUNT_SIZE = 18.sp
