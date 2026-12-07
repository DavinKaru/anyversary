/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.perspective.FactCard
import io.github.davinkaru.anyversary.core.perspective.MeasurementSystem
import io.github.davinkaru.anyversary.core.perspective.PerspectiveFacts
import io.github.davinkaru.anyversary.core.perspective.RemembranceQuotes
import io.github.davinkaru.anyversary.ui.rememberLinkOpener
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * Debug builds only (opened from the reminder test screen): every perspective fact for a few sample
 * moments, front and back, with working source links, and the remembrance quotes. For checking the
 * fact engine's wording and the browser hand-off on a device before the real screens exist.
 */
@Composable
internal fun PerspectivePreview(onBack: () -> Unit) {
    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    val samples = remember(today) { samples(today) }
    val facts = remember { PerspectiveFacts() }
    val opener = rememberLinkOpener()
    var imperial by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Tap a link to open it in the browser.") }
    var another by remember { mutableIntStateOf(0) }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(onClick = onBack) { Text("Back", style = MaterialTheme.typography.labelLarge) }
        Text("Perspective facts", style = MaterialTheme.typography.headlineMedium)
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FilterChip(selected = imperial, onClick = { imperial = !imperial }, label = { Text("imperial units") })

        samples.forEach { moment ->
            HorizontalDivider()
            Text(moment.title, style = MaterialTheme.typography.titleMedium)
            Text("${moment.date} · ${moment.kind.name.lowercase()}", style = MaterialTheme.typography.labelSmall)
            if (moment.kind == MomentKind.REMEMBRANCE) {
                val quote = RemembranceQuotes.bundled.quote(moment, today, another)
                if (quote == null) {
                    Text("No facts and no quote.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("No facts. A quote for today:", style = MaterialTheme.typography.bodySmall)
                    Text(quote.lines.joinToString("\n"), style = MaterialTheme.typography.bodyLarge)
                    Text(quote.attribution, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { status = opened(opener.open(quote.sourceUrl), quote.sourceUrl) }) { Text(quote.sourceLabel) }
                        TextButton(onClick = { another++ }) { Text("Another quote") }
                    }
                }
            } else {
                val deck = facts.deck(moment, today, if (imperial) MeasurementSystem.IMPERIAL else MeasurementSystem.METRIC)
                if (deck.isEmpty()) Text("No facts yet.", style = MaterialTheme.typography.bodySmall)
                deck.cards.forEachIndexed { index, card -> FactPreview(index, card) { status = opened(opener.open(card.source.url), card.source.url) } }
            }
        }
    }
}

@Composable
private fun FactPreview(index: Int, card: FactCard, onLink: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text("${index + 1} · ${card.topic.title} · ${card.type.name.lowercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(card.text, style = MaterialTheme.typography.bodyLarge)
        Text("How we know: ${card.howWeKnow}", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = onLink) { Text("Learn more on Wikipedia (${card.source.topic})") }
    }
}

private fun opened(ok: Boolean, url: String) = if (ok) "Opened $url" else "Nothing could open $url"

private fun samples(today: LocalDate): List<Moment> = listOf(
    sample("piano", "Learning the piano", MomentKind.STARTED, Owner.Mine, today.minus(448, DateTimeUnit.DAY), "learning the piano"),
    sample("running", "Running", MomentKind.STARTED, Owner.Mine, today.minus(1_000, DateTimeUnit.DAY), "running"),
    sample("tern", "First allotment", MomentKind.OTHER, Owner.Mine, today.minus(1, DateTimeUnit.YEAR), "got my first allotment"),
    sample("wedding", "Our wedding", MomentKind.ANNIVERSARY, Owner.Ours("Alex"), today.minus(13, DateTimeUnit.YEAR), occasion = AnniversaryOccasion.WEDDING),
    sample("me", "My birthday", MomentKind.BIRTHDAY, Owner.Mine, LocalDate(1990, 6, 14)),
    sample("sam", "Sam’s birthday", MomentKind.BIRTHDAY, Owner.Someone("Sam"), LocalDate(1999, 8, 2)),
    sample("nana", "Nana", MomentKind.REMEMBRANCE, Owner.Someone("Nana"), LocalDate(2015, 12, 6), quotes = true),
)

private fun sample(
    id: String,
    title: String,
    kind: MomentKind,
    owner: Owner,
    date: LocalDate,
    phrase: String? = null,
    occasion: AnniversaryOccasion? = null,
    quotes: Boolean = false,
) = Moment(
    id = MomentId("perspective-preview-$id"),
    title = title,
    phrase = phrase,
    date = date,
    kind = kind,
    owner = owner,
    countingIn = setOf(CountingUnit.DAYS, CountingUnit.YEARS),
    headsUp = HeadsUp.NONE,
    anniversaryOf = occasion,
    remembranceQuotes = quotes,
)
