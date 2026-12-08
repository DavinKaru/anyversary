/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.resources.home_today_count
import androidx.compose.ui.unit.em
import androidx.compose.foundation.layout.width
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
import io.github.davinkaru.anyversary.resources.home_today
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.illustration.IllustrationMode
import io.github.davinkaru.anyversary.ui.theme.frauncesDisplay
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import org.jetbrains.compose.resources.stringResource

private val Gap = 12.dp

/**
 * How a tile's illustration sits in its bottom-right corner: its size, how far it bleeds past the
 * right and bottom edges, and how wide the part that shows is (which the words beside it keep
 * clear of).
 */
private class TileArt(val size: Dp, val bleedRight: Dp, val bleedBottom: Dp) {
    val showsWide: Dp get() = size - bleedRight
}

private fun art(size: TileSize): TileArt = when (size) {
    TileSize.LARGE -> TileArt(170.dp, bleedRight = 34.dp, bleedBottom = 18.dp)
    TileSize.TALL -> TileArt(104.dp, bleedRight = 14.dp, bleedBottom = 10.dp)
    TileSize.WIDE -> TileArt(84.dp, bleedRight = (-8).dp, bleedBottom = 16.dp)
    TileSize.SMALL -> TileArt(84.dp, bleedRight = 18.dp, bleedBottom = 12.dp)
}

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

/** The shortest a tile is: rows still grow with their words, as at larger text sizes. */
private fun minHeight(size: TileSize): Dp = when (size) {
    TileSize.LARGE -> 180.dp
    TileSize.TALL -> 176.dp
    TileSize.WIDE, TileSize.SMALL -> 84.dp
}

/**
 * One tile: the moment's title, how far it has come (the number in the moment's colour, its unit
 * smaller beside or under it), and on the taller tiles the next milestone, with the illustration
 * in the bottom-right corner bleeding off the edge. The words keep clear of the illustration's
 * visible part. Today's tile is filled with the moment's colour, says "Today" at the top and
 * "Today: 1,000 days" at the bottom, and its illustration plays Gentle motion in poster tones; the
 * others are still. A remembrance is quiet: grey number, "Remembering", the sprig. No progress bar.
 */
@Composable
private fun Tile(tile: HomeTile, single: Boolean, shared: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val moment = tile.moment
    val colour = moment.colour.toColor()
    val today = tile.size == TileSize.LARGE
    val remembrance = tile.size == TileSize.WIDE
    val tall = tile.size == TileSize.TALL && !single
    val art = art(tile.size)
    val shape = RoundedCornerShape(22.dp)
    val ink = if (today) palette.background else palette.text
    val quiet = if (today) palette.background else palette.textOnTint
    val numberColour = when {
        today -> palette.background
        remembrance -> palette.textSecondary
        else -> colour
    }
    val label = stringResource(if (today) Res.string.home_celebrate else Res.string.home_open_moment)
    val count = tile.countNow
    val counted = when {
        today -> tile.next?.let { next -> next.value?.let { MomentWording.count(next.unit, it) } }
        count != null -> MomentWording.count(tile.countUnit, count)
        else -> null
    }
    // "2,185 days": the number and its unit, set apart.
    val number = counted?.substringBefore(' ')
    val unit = counted?.substringAfter(' ', "").orEmpty()

    Box(
        modifier
            .heightIn(min = minHeight(tile.size))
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
        val id = if (remembrance) moment.illustrationId ?: "sprig" else moment.illustrationId
        id?.let {
            Illustration(
                id = it,
                colour = colour,
                mode = if (today) IllustrationMode.POSTER else IllustrationMode.NORMAL,
                still = !today || remembrance,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = art.bleedRight, y = art.bleedBottom)
                    .size(art.size)
                    .sharedMomentPart(moment.id, MomentPart.ILLUSTRATION, shared)
                    .clearAndSetSemantics { },
            )
        }
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    moment.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (today) ink else quiet,
                    modifier = Modifier.weight(1f).sharedMomentPart(moment.id, MomentPart.TITLE, shared),
                )
                when {
                    today -> Text(stringResource(Res.string.home_today), style = MaterialTheme.typography.titleMedium, color = ink)
                    remembrance -> Text(stringResource(Res.string.home_remembering), style = MaterialTheme.typography.titleSmall, color = quiet)
                }
            }
            if (number != null) {
                Spacer(Modifier.height(if (today) 20.dp else if (tall) 14.dp else 6.dp))
                val numberStyle = TextStyle(
                    fontFamily = frauncesDisplay(),
                    fontSize = when {
                        today -> 64.sp
                        tall -> 34.sp
                        else -> 30.sp
                    },
                    lineHeight = 1.1.em,
                )
                val unitStyle = if (today) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
                val bigNumber = @Composable { modifier: Modifier ->
                    FittedNumber(number, numberStyle, numberColour, modifier.sharedMomentPart(moment.id, MomentPart.NUMBER, shared))
                }
                if (tall) {
                    // A tall tile stacks the unit under the number.
                    bigNumber(Modifier)
                    if (unit.isNotEmpty()) Text(unit, style = unitStyle, color = quiet)
                } else {
                    // Otherwise the unit sits on the number's baseline, beside it, clear of the illustration.
                    Row(Modifier.padding(end = art.showsWide)) {
                        bigNumber(Modifier.weight(1f, fill = false).alignByBaseline())
                        if (unit.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Text(unit, style = unitStyle, color = quiet, modifier = Modifier.alignByBaseline())
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            when {
                today && counted != null -> Text(
                    stringResource(Res.string.home_today_count, counted),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ink,
                    // Already read above: the title, "Today" and the count.
                    modifier = Modifier.padding(top = 12.dp, end = art.showsWide).clearAndSetSemantics { },
                )
                tall || single -> nextLine(tile)?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = quiet, modifier = Modifier.padding(top = 12.dp, end = art.showsWide - 16.dp))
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
 * A tile's number, always whole and on one line: when it's wider than the room the tile leaves
 * beside its illustration, it steps down in size and is laid out again, hidden until it fits, but
 * no smaller than [MIN_COUNT_SIZE]. A plain Text rather than one that measures its room first, so
 * the tile row can still ask for its height.
 */
@Composable
private fun FittedNumber(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    var scale by remember(text, style) { mutableFloatStateOf(1f) }
    var fits by remember(text, style) { mutableStateOf(false) }
    val smallest = MIN_COUNT_SIZE.value / style.fontSize.value
    Text(
        text,
        style = style.copy(fontSize = style.fontSize * scale),
        color = color,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { layout ->
            if (layout.didOverflowWidth && scale > smallest) {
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
