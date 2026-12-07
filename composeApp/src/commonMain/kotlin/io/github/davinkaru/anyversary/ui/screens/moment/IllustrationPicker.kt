/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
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
import io.github.davinkaru.anyversary.resources.picker_categories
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
import io.github.davinkaru.anyversary.ui.components.ExternalLinkGlyph
import io.github.davinkaru.anyversary.ui.components.IconButton
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.fieldColours
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.illustration.IllustrationMode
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

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(stringResource(Res.string.action_back), onBack) { BackGlyph(palette.text) }
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(Res.string.moment_row_illustration),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.text,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            QuietButton(stringResource(Res.string.action_done), onClick = { onDone(chosen) })
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            PreviewCard(moment, chosen, colour)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(Res.string.picker_search), color = palette.textSecondary) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.text),
                colors = fieldColours(),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = searchLabel },
            )
            if (searching) {
                val trimmed = query.trim()
                Text(
                    when (results.size) {
                        0 -> stringResource(Res.string.picker_no_match, trimmed)
                        1 -> stringResource(Res.string.picker_match_one, trimmed)
                        else -> stringResource(Res.string.picker_match_many, results.size, trimmed)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textOnTint,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                TileGrid(results, chosen, colour, columns) { chosen = it }
            } else {
                Section(stringResource(Res.string.picker_suggested))
                TileGrid(suggested, chosen, colour, columns) { chosen = it }
                if (remembrance) {
                    Text(stringResource(Res.string.picker_quiet_note), style = MaterialTheme.typography.bodyMedium, color = palette.textOnTint)
                    TileGrid(allowed, chosen, colour, columns) { chosen = it }
                } else {
                    Section(stringResource(Res.string.picker_categories))
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        categories.forEach { c ->
                            ChoiceChip(c.name, selected = c.id == category, onClick = { category = c.id }, colour = colour)
                        }
                    }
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
            QuietButton(stringResource(Res.string.picker_none), onClick = { chosen = null })
            QuietButton(
                stringResource(Res.string.picker_suggest),
                onClick = { linkFailed = !opener.open(suggestIllustrationLink(query.trim())) },
                trailing = { ExternalLinkGlyph(palette.text) },
            )
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = palette.text, modifier = Modifier.semantics { heading() })
}

/** The choice on a card filled with the moment's colour, bleeding off its right edge and moving as it would on the card. */
@Composable
private fun PreviewCard(moment: Moment, chosen: String?, colour: Color) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 150.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colour)
            .clearAndSetSemantics { },
    ) {
        if (chosen != null) {
            Illustration(
                id = chosen,
                colour = colour,
                mode = IllustrationMode.POSTER,
                still = moment.kind == MomentKind.REMEMBRANCE,
                modifier = Modifier.align(Alignment.CenterEnd).offset(x = 40.dp).size(170.dp).rotate(8f),
            )
        }
        Text(
            moment.title,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.background,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 18.dp, end = 150.dp),
        )
    }
}

/** A calm grid of still tiles, each with its name; the chosen one has a border and a tick. */
@Composable
private fun TileGrid(items: List<IllustrationInfo>, chosen: String?, colour: Color, columns: Int, onChoose: (String) -> Unit) {
    if (items.isEmpty()) return
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { item -> Tile(item, item.id == chosen, colour, Modifier.weight(1f)) { onChoose(item.id) } }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Tile(item: IllustrationInfo, selected: Boolean, colour: Color, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .focusRing(16.dp)
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = item.name }
            .padding(bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(palette.tintedSurface(colour, 0.12f))
                .border(if (selected) 2.dp else 1.dp, if (selected) colour else palette.hairline, shape),
        ) {
            Illustration(item.id, colour, Modifier.fillMaxSize().padding(8.dp), still = true)
            if (selected) {
                // A tick as well as the border, so the choice never rests on colour alone.
                Box(
                    Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp).clip(CircleShape).background(colour),
                    contentAlignment = Alignment.Center,
                ) { CheckGlyph(palette.background, Modifier.size(16.dp)) }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            item.name,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = palette.text,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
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
