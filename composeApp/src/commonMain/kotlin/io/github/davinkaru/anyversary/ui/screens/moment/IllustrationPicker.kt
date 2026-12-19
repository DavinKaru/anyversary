/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import io.github.davinkaru.anyversary.ui.haptics.tickingSelectable
import androidx.compose.ui.semantics.selected
import io.github.davinkaru.anyversary.core.card.MomentCards
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.compositeOver
import io.github.davinkaru.anyversary.ui.components.focusOnOpen
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.illustration.Illustration as IllustrationInfo
import io.github.davinkaru.anyversary.core.illustration.IllustrationCatalog
import io.github.davinkaru.anyversary.core.illustration.IllustrationMatcher
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.setup.MomentDraft
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_back
import io.github.davinkaru.anyversary.resources.action_done
import io.github.davinkaru.anyversary.resources.deck_link_failed
import io.github.davinkaru.anyversary.resources.moment_row_illustration
import io.github.davinkaru.anyversary.resources.picker_match_many
import io.github.davinkaru.anyversary.resources.picker_match_one
import io.github.davinkaru.anyversary.resources.picker_no_match
import io.github.davinkaru.anyversary.resources.picker_none
import io.github.davinkaru.anyversary.resources.picker_quiet_note
import io.github.davinkaru.anyversary.resources.picker_search
import io.github.davinkaru.anyversary.resources.picker_search_label
import io.github.davinkaru.anyversary.resources.picker_suggest
import io.github.davinkaru.anyversary.resources.picker_suggested
import io.github.davinkaru.anyversary.ui.components.BackGlyph
import io.github.davinkaru.anyversary.ui.components.CheckGlyph
import io.github.davinkaru.anyversary.ui.components.ChoiceChip
import io.github.davinkaru.anyversary.ui.components.IconButton
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.SearchField
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.rememberLinkOpener
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import org.jetbrains.compose.resources.stringResource

/**
 * Choose an illustration: a live preview card in the moment's colour with the choice bleeding off
 * it, a search using the same matcher as setup (suggestions and categories hide while searching,
 * and the count is announced), five suggested for this moment, category chips and a calm grid of
 * still tiles (the chosen one has a border and a tick). "No illustration" and "Suggest an
 * illustration" sit apart at the bottom. A remembrance sees only the quiet illustrations, with no
 * categories. Nothing changes until "Done"; back leaves the choice as it was.
 */
@Composable
internal fun IllustrationPicker(moment: Moment, onBack: () -> Unit, onDone: (String?) -> Unit) {
    val remembrance = moment.kind == MomentKind.REMEMBRANCE
    val colour = moment.colour.toColor()
    val matcher = remember { IllustrationMatcher() }
    var chosen by rememberSaveable { mutableStateOf(moment.illustrationId) }
    var query by rememberSaveable { mutableStateOf("") }
    val allowed = remember(moment.kind) { IllustrationCatalog.allowedFor(moment.kind) }
    val categories = remember(allowed) { IllustrationCatalog.categories.filter { c -> allowed.any { it.category == c.id } } }
    var category by rememberSaveable {
        mutableStateOf(IllustrationCatalog[moment.illustrationId ?: ""]?.category ?: categories.firstOrNull()?.id)
    }
    val suggested = remember(moment) { matcher.suggest(moment.kind, MomentDraft.from(moment).matchText()) }
    val results = remember(query, moment.kind) { matcher.search(moment.kind, query) }
    val searching = query.isNotBlank()
    val opener = rememberLinkOpener()
    var linkFailed by remember { mutableStateOf(false) }
    val columns = if (LocalDensity.current.fontScale >= 1.5f) 3 else 4
    val searchLabel = stringResource(Res.string.picker_search_label)

    val quietName = remember(allowed) { IllustrationCatalog.categories.firstOrNull { c -> allowed.any { it.category == c.id } }?.name }
    val categoryName = categories.firstOrNull { it.id == category }?.name

    Column(Modifier.fillMaxSize()) {
        // Back, the title centred, and Done in the moment's colour.
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(stringResource(Res.string.action_back), onBack, circle = true) { BackGlyph(palette.text, Modifier.size(20.dp)) }
            Text(
                stringResource(Res.string.moment_row_illustration),
                style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp),
                color = palette.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).focusOnOpen().semantics { heading() },
            )
            QuietButton(stringResource(Res.string.action_done), onClick = { onDone(chosen) }, colour = colour, weight = FontWeight.SemiBold)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PreviewCard(moment, chosen, colour)
            if (remembrance) {
                Text(
                    stringResource(Res.string.picker_quiet_note),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            SearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(Res.string.picker_search),
                label = searchLabel,
            )
            if (searching) {
                val trimmed = query.trim()
                if (results.isEmpty()) {
                    // No count to show: a note in place of the grid, read out as it appears.
                    Text(
                        stringResource(Res.string.picker_no_match),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                        color = palette.textOnTint,
                        modifier = Modifier.padding(horizontal = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    )
                } else {
                    GridTitle(
                        if (results.size == 1) {
                            stringResource(Res.string.picker_match_one, trimmed)
                        } else {
                            stringResource(Res.string.picker_match_many, results.size, trimmed)
                        },
                        live = true,
                    )
                }
                TileGrid(results, chosen, colour, columns) { chosen = it }
            } else {
                Text(
                    stringResource(Res.string.picker_suggested),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    color = colour,
                    modifier = Modifier.semantics { heading() },
                )
                SuggestedRow(suggested.take(5), chosen, colour) { chosen = it }
                if (remembrance) {
                    quietName?.let { GridTitle(it) }
                    TileGrid(allowed, chosen, colour, columns) { chosen = it }
                } else {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        categories.forEach { c ->
                            ChoiceChip(c.name, selected = c.id == category, onClick = { category = c.id }, colour = colour)
                        }
                    }
                    categoryName?.let { GridTitle(it) }
                    TileGrid(allowed.filter { it.category == category }, chosen, colour, columns) { chosen = it }
                }
            }
            if (linkFailed) {
                Text(stringResource(Res.string.deck_link_failed), style = MaterialTheme.typography.bodyMedium, color = palette.warning)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Chosen, it turns the moment's colour and says so.
            val none = chosen == null
            QuietButton(
                stringResource(Res.string.picker_none),
                onClick = { chosen = null },
                colour = if (none) colour else palette.text,
                modifier = Modifier.semantics { selected = none },
            )
            QuietButton(
                stringResource(Res.string.picker_suggest),
                onClick = { linkFailed = !opener.open(suggestIllustrationLink(query.trim())) },
                colour = palette.textSecondary,
                size = 13.sp,
                weight = FontWeight.Normal,
            )
        }
    }
}

/** Above the grid: the category shown, or how many illustrations match the search (announced). */
@Composable
private fun GridTitle(text: String, live: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
        color = palette.textSecondary,
        modifier = if (live) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
    )
}

/**
 * The choice on a dark card tinted with the moment's colour, the illustration bleeding off its
 * top-right corner and moving as it would on the card, with the moment's title and count.
 */
@Composable
private fun PreviewCard(moment: Moment, chosen: String?, colour: Color) {
    val services = LocalAppServices.current
    val remembrance = moment.kind == MomentKind.REMEMBRANCE
    val count = remember(moment) {
        val card = MomentCards.build(moment, services.reminders.milestones, services.reminders.today())
        val sentence = card.sentence
        // A remembrance in its first year has no count: "Remembered since 6 October 2026".
        if (card.firstYear) sentence.sentence else listOf(sentence.number, sentence.rest).filter { it.isNotEmpty() }.joinToString(" ")
    }
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp)
            .clip(shape)
            .background(if (remembrance) palette.hairline else colour.copy(alpha = 0.10f).compositeOver(palette.background))
            .border(1.dp, colour.copy(alpha = 0.25f), shape)
            .clearAndSetSemantics { },
    ) {
        if (chosen != null) {
            Illustration(
                id = chosen,
                colour = colour,
                still = remembrance,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 34.dp, y = (-18).dp).size(176.dp).rotate(-8f),
            )
        }
        Column(Modifier.padding(start = 18.dp, top = 18.dp, bottom = 18.dp, end = 130.dp)) {
            Text(
                moment.title,
                style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp),
                color = palette.text,
            )
            Spacer(Modifier.height(4.dp))
            Text(count, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = palette.textOnTint)
        }
    }
}

/** The suggestions as one row of small tiles, without names (each is read out). */
@Composable
private fun SuggestedRow(items: List<IllustrationInfo>, chosen: String?, colour: Color, onChoose: (String) -> Unit) {
    if (items.isEmpty()) return
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            val selected = item.id == chosen
            val shape = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .size(64.dp)
                    .focusRing(16.dp)
                    .clip(shape)
                    .background(palette.raised)
                    .border(if (selected) 2.dp else 1.dp, if (selected) colour else palette.hairline, shape)
                    .tickingSelectable(selected = selected) { onChoose(item.id) }
                    .semantics { contentDescription = item.name },
                contentAlignment = Alignment.Center,
            ) {
                Illustration(item.id, colour, Modifier.size(52.dp), still = true)
                if (selected) TickBadge(colour, Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

/** A tick in the moment's colour, so the choice never rests on the border's colour alone. */
@Composable
private fun TickBadge(colour: Color, modifier: Modifier) {
    Box(
        modifier.padding(5.dp).size(20.dp).clip(CircleShape).background(colour),
        contentAlignment = Alignment.Center,
    ) { CheckGlyph(palette.background, Modifier.size(12.dp)) }
}

/** A calm grid of still tiles, each with its name inside; the chosen one has a border and a tick. */
@Composable
private fun TileGrid(items: List<IllustrationInfo>, chosen: String?, colour: Color, columns: Int, onChoose: (String) -> Unit) {
    if (items.isEmpty()) return
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item -> Tile(item, item.id == chosen, colour, Modifier.weight(1f)) { onChoose(item.id) } }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Tile(item: IllustrationInfo, selected: Boolean, colour: Color, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .heightIn(min = 92.dp)
            .focusRing(16.dp)
            .clip(shape)
            .background(palette.raised)
            .border(if (selected) 2.dp else 1.dp, if (selected) colour else palette.hairline, shape)
            .tickingSelectable(selected = selected, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = item.name },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Illustration(item.id, colour, Modifier.size(58.dp).clearAndSetSemantics { }, still = true)
            Spacer(Modifier.height(4.dp))
            Text(
                item.name,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp),
                color = palette.text,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
        if (selected) TickBadge(colour, Modifier.align(Alignment.TopEnd))
    }
}

/** Where "Suggest an illustration" goes: a new issue on the project, filled in with what was searched for, nothing else. */
internal fun suggestIllustrationLink(searchedFor: String): String {
    val body = buildString {
        append("What would you like an illustration of?\n\n")
        if (searchedFor.isNotEmpty()) append("I searched for: $searchedFor\n")
    }
    return "$PROJECT/issues/new?title=${encode("Illustration idea")}&labels=illustration&body=${encode(body)}"
}

/** The project's home, where suggestions and problems are reported. */
internal const val PROJECT = "https://github.com/DavinKaru/anyversary"

/** Percent-encodes [text] for a link's query, as UTF-8. */
internal fun encode(text: String): String = buildString {
    for (byte in text.encodeToByteArray()) {
        val b = byte.toInt() and 0xFF
        val c = b.toChar()
        if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in "-._~") {
            append(c)
        } else {
            append('%')
            append("0123456789ABCDEF"[b shr 4])
            append("0123456789ABCDEF"[b and 0xF])
        }
    }
}
