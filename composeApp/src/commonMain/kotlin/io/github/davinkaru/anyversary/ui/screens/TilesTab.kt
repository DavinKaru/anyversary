/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import io.github.davinkaru.anyversary.resources.home_today_count
import androidx.compose.ui.unit.em
import io.github.davinkaru.anyversary.ui.components.sharedMomentPart
import io.github.davinkaru.anyversary.ui.components.MomentPart
import io.github.davinkaru.anyversary.ui.components.sharedMomentCard
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.home.HomeTile
import io.github.davinkaru.anyversary.core.home.HomeTiles
import io.github.davinkaru.anyversary.core.home.TileSize
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.home_celebrate
import io.github.davinkaru.anyversary.resources.home_open_moment
import io.github.davinkaru.anyversary.resources.home_remembering
import io.github.davinkaru.anyversary.resources.home_every_year
import io.github.davinkaru.anyversary.resources.home_today
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.illustration.IllustrationMode
import io.github.davinkaru.anyversary.ui.theme.frauncesDisplay
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import org.jetbrains.compose.resources.stringResource

private val Gap = 10.dp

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
    val columns = if (LocalDensity.current.fontScale >= TileGeometry.ONE_COLUMN) 1 else 2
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

/**
 * One tile: the moment's title at the top, how far it has come (the number in the moment's colour
 * with its unit beside it or under it), and on the taller tiles the next milestone under that, with
 * the illustration tilted into the bottom-right corner, bleeding off the edge. The words flow around
 * the illustration's own outline and the tile grows taller rather than squeeze them ([TileLayout]).
 * Today's tile is filled with the moment's colour, says "Today" at the top and "Today: 1,000 days"
 * under the count, and its illustration plays Gentle motion in poster tones; the others are still.
 * A remembrance is quiet: grey words, "Remembering", a faint sprig. No progress bar.
 */
@Composable
private fun Tile(tile: HomeTile, single: Boolean, shared: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val moment = tile.moment
    val colour = moment.colour.toColor()
    val today = tile.size == TileSize.LARGE
    val remembrance = tile.size == TileSize.WIDE
    // The title and number travel only to a card that shows them; on the others they fade with the tile.
    val wordsShared = shared && (moment.kind == MomentKind.REMEMBRANCE || tile.everyYear)
    val art = TileGeometry.art(tile.size)
    val shape = RoundedCornerShape(20.dp)
    val ink = if (today) palette.background else palette.text
    val quiet = when {
        today -> palette.background
        remembrance -> palette.textSecondary
        else -> palette.textOnTint
    }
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
    // A birthday without a year comes round rather than counts: its date is the hero, the day
    // where the number would be and the month as its unit ("31" "December").
    val everyYear = if (tile.everyYear) MomentWording.everyYearDate(moment) else null
    // "2,185 days": the number and its unit, set apart.
    val number = everyYear?.day ?: counted?.substringBefore(' ')
    val unit = everyYear?.month ?: counted?.substringAfter(' ', "").orEmpty()
    val badge = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = TileGeometry.BADGE_LINE.sp)
    val small = MaterialTheme.typography.bodySmall.copy(fontSize = TileGeometry.SMALL_SIZE.sp, lineHeight = TileGeometry.SMALL_LINE.sp)
    val todayWord = stringResource(Res.string.home_today)
    val rememberingWord = stringResource(Res.string.home_remembering)
    val id = if (remembrance) moment.illustrationId ?: "sprig" else moment.illustrationId
    val outline = remember(id, tile.size) { TileOutlines.of(id, tile.size) }
    val nextText = when {
        // "Every year · next in 12 days" where there's room; a small tile says just "Every year".
        everyYear != null -> when {
            remembrance -> null
            tile.daysUntil != null && (today || TileGeometry.showsNext(tile.size, single)) -> MomentWording.everyYearNext(tile.daysUntil!!)
            else -> stringResource(Res.string.home_every_year)
        }
        today -> counted?.let { stringResource(Res.string.home_today_count, it) }
        TileGeometry.showsNext(tile.size, single) -> nextLine(tile)
        else -> null
    }
    TileLayout(
        size = tile.size,
        outline = outline,
        modifier = modifier
            .heightIn(min = TileGeometry.minHeight(tile.size).dp)
            // Grows into the moment's card when it opens (a today tile opens its celebration instead).
            .sharedMomentCard(moment.id, cornerRadius = 20.dp, enabled = shared && !today)
            .focusRing(20.dp)
            .clip(shape)
            .then(
                when {
                    today -> Modifier.background(colour)
                    remembrance -> Modifier.background(palette.raised).border(1.dp, palette.hairline, shape)
                    // The moment's colour at 12% over the page.
                    else -> Modifier.background(colour.copy(alpha = 0.12f).compositeOver(palette.background)).border(1.dp, palette.hairline, shape)
                },
            )
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            // Read as one, from the words themselves rather than what's on screen, so a tile half
            // past the edge of the list still reads whole: title, count, next milestone. Today's
            // reads its title, "Today" and the count (its last line says the same again).
            .clearAndSetSemantics {
                contentDescription = if (everyYear != null && tile.daysUntil != null) {
                    // "Mum's birthday, every year on 31 December, next in 12 days."
                    MomentWording.everyYearSpoken(moment, tile.daysUntil!!)
                } else listOfNotNull(
                    moment.title,
                    everyYear?.let { "${it.day} ${it.month}" },
                    when {
                        today -> todayWord
                        remembrance -> rememberingWord
                        else -> null
                    },
                    counted,
                    nextText.takeIf { !today },
                ).joinToString(", ")
            },
        illustration = if (id == null) null else slot {
            Illustration(
                id = id,
                colour = colour,
                mode = if (today) IllustrationMode.POSTER else IllustrationMode.NORMAL,
                still = !today || remembrance,
                modifier = Modifier
                    .sharedMomentPart(moment.id, MomentPart.ILLUSTRATION, shared)
                    .rotate(TileGeometry.TILT)
                    .alpha(art.alpha)
                    .clearAndSetSemantics { },
            )
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    moment.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = TileGeometry.TITLE_LINE.sp),
                    color = if (today) ink else quiet,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).sharedMomentPart(moment.id, MomentPart.TITLE, wordsShared),
                )
                when {
                    today -> Text(todayWord, style = badge, color = ink, maxLines = 1)
                    remembrance -> Text(rememberingWord, style = badge, color = quiet, maxLines = 1)
                }
            }
        },
        number = if (number == null) null else slot {
            Text(
                number,
                style = TextStyle(
                    fontFamily = frauncesDisplay(),
                    fontSize = TileGeometry.countSize(tile.size, single).sp,
                    lineHeight = 1.em,
                ),
                color = numberColour,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    // The card shows a birthday without a year as "31 December" in one piece, so its
                    // day alone doesn't travel there (it would stretch to fill it).
                    .sharedMomentPart(moment.id, MomentPart.NUMBER, wordsShared && everyYear == null)
                    .fitWidth(),
            )
        },
        unit = if (number == null || unit.isEmpty()) null else slot { Text(unit, style = small, color = quiet, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        next = if (nextText == null) null else slot {
            Text(
                nextText,
                style = small,
                color = if (today) ink else quiet,
            )
        },
        nextText = nextText,
    )
}

/** A piece of a tile, for [TileLayout]. */
private fun slot(content: @Composable () -> Unit): @Composable () -> Unit = content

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
