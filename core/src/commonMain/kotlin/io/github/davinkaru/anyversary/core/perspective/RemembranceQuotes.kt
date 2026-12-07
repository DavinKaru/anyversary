/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.perspective

import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.yearsUntil
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock

/**
 * A quote for a remembrance day, about carrying someone with you.
 *
 * @property lines the quote, a line each (two or three on screen; where the original is prose,
 *   the breaks are ours).
 * @property attribution "Thomas Campbell, “Hallowed Ground”, 1825".
 * @property sourceUrl where the quote can be checked; opens in the browser.
 * @property sourceSite "Wikiquote", "Wikisource" or "Wikipedia", for the link "View source on Wikiquote".
 */
data class RemembranceQuote(
    val lines: List<String>,
    val attribution: String,
    val sourceUrl: String,
    val sourceSite: String,
) {
    /** The link's words: "View source on Wikiquote". */
    val sourceLabel: String get() = "View source on $sourceSite"
}

/**
 * The quotes for remembrance days, from `data/quotes.json`. A quote ships only if its author died
 * more than [AUTHOR_DIED_YEARS_AGO] years ago, it was published before [PUBLISHED_BEFORE], and its
 * words were checked word for word against a public source. The rest stay in the file, unshown.
 *
 * Each remembrance starts at its own place in the list and moves on one quote every year, so the
 * same quote never comes back on the next remembrance day. "Another quote" moves on from there.
 */
class RemembranceQuotes internal constructor(val quotes: List<RemembranceQuote>) {

    /**
     * The quote for [moment] on [today], or `null` if the moment doesn't have quotes turned on.
     * [another] counts taps on "Another quote".
     */
    fun quote(moment: Moment, today: LocalDate, another: Int = 0): RemembranceQuote? {
        if (moment.kind != MomentKind.REMEMBRANCE || !moment.remembranceQuotes || quotes.isEmpty()) return null
        val year = maxOf(moment.date.yearsUntil(today), 0)
        val start = PerspectiveFacts.seed(moment.id.value).mod(quotes.size)
        return quotes[(start + year + another).mod(quotes.size)]
    }

    companion object {
        /** An author must have died more than this many years ago. */
        const val AUTHOR_DIED_YEARS_AGO = 70

        /** A quote must have been published before this year. */
        const val PUBLISHED_BEFORE = 1929

        /** The quotes that ship with the app. */
        val bundled: RemembranceQuotes by lazy { decode(GeneratedPerspectiveData.quotes) }

        internal fun decode(text: String, thisYear: Int = Clock.System.now().toLocalDateTime(TimeZone.UTC).year): RemembranceQuotes {
            val file = Json.decodeFromString(QuotesFile.serializer(), text)
            val quotes = file.quotes.filter { it.verified }.map { entry ->
                val published = requireNotNull(entry.published) { "Say when the quote was published: ${entry.by}." }
                val died = requireNotNull(entry.authorDied) { "Say when the author died: ${entry.by}." }
                require(published < PUBLISHED_BEFORE) { "Published in $published, not before $PUBLISHED_BEFORE: ${entry.by}." }
                require(died < thisYear - AUTHOR_DIED_YEARS_AGO) { "The author died in $died, not more than $AUTHOR_DIED_YEARS_AGO years ago: ${entry.by}." }
                require(!entry.authorDiedChecked.isNullOrBlank()) { "Say where the author's death year was checked: ${entry.by}." }
                require(entry.lines.size in 1..4 && entry.lines.all { it.isNotBlank() }) { "A quote needs one to four lines: ${entry.by}." }
                require(entry.by.isNotBlank()) { "Every quote needs its attribution." }
                val site = SITES[entry.site] ?: error("Unknown site \"${entry.site}\".")
                require(entry.source.startsWith(site)) { "A ${entry.site} source must start with $site: ${entry.by}." }
                require(entry.checked.isNotBlank()) { "Say where the quote was checked: ${entry.by}." }
                RemembranceQuote(entry.lines, entry.by, entry.source, entry.site)
            }
            return RemembranceQuotes(quotes)
        }

        /** Where a quote can be checked, and the start of its links. */
        private val SITES = mapOf(
            "Wikiquote" to "https://en.wikiquote.org/wiki/",
            "Wikisource" to "https://en.wikisource.org/wiki/",
            "Wikipedia" to "https://en.wikipedia.org/wiki/",
        )
    }
}

@Serializable
internal class QuotesFile(val note: String? = null, val quotes: List<QuoteEntry>)

@Serializable
internal class QuoteEntry(
    val lines: List<String>,
    val by: String,
    val source: String,
    val site: String,
    val verified: Boolean,
    val published: Int? = null,
    val authorDied: Int? = null,
    val authorDiedChecked: String? = null,
    val checked: String,
)
