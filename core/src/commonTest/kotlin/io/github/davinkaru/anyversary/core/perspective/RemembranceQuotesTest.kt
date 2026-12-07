/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.perspective

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemembranceQuotesTest {
    private val quotes = RemembranceQuotes.bundled

    private fun nana(id: String = "nana", quotesOn: Boolean = true) = Moment(
        id = MomentId(id),
        title = "Nana",
        phrase = null,
        date = LocalDate(2015, 12, 6),
        kind = MomentKind.REMEMBRANCE,
        owner = Owner.Someone("Nana"),
        countingIn = setOf(CountingUnit.YEARS),
        headsUp = HeadsUp.NONE,
        remembranceQuotes = quotesOn,
    )

    @Test
    fun onlyCheckedQuotesShip() {
        // The Dickinson lines couldn't be traced to a public-domain source, so they stay out.
        assertEquals(listOf("Thomas Campbell", "William Shakespeare", "Kahlil Gibran"), quotes.quotes.map { it.attribution.substringBefore(',') })
        assertEquals("View source on Wikiquote", quotes.quotes.first().sourceLabel)
        assertEquals("View source on Wikisource", quotes.quotes.last().sourceLabel)
    }

    @Test
    fun theSameQuoteNeverComesBackTheNextYear() {
        for (id in listOf("nana", "grandad", "a", "b", "c")) {
            val byYear = (2016..2040).map { quotes.quote(nana(id), LocalDate(it, 12, 6)) }
            byYear.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b, id) }
        }
    }

    @Test
    fun theQuoteStaysTheSameAllYear() {
        assertEquals(quotes.quote(nana(), LocalDate(2026, 12, 6)), quotes.quote(nana(), LocalDate(2027, 12, 5)))
    }

    @Test
    fun anotherQuoteMovesOn() {
        val day = LocalDate(2026, 12, 6)
        assertNotEquals(quotes.quote(nana(), day), quotes.quote(nana(), day, another = 1))
        assertEquals(quotes.quote(nana(), day), quotes.quote(nana(), day, another = quotes.quotes.size))
    }

    @Test
    fun noQuoteUnlessTurnedOnForARemembrance() {
        assertNull(quotes.quote(nana(quotesOn = false), LocalDate(2026, 12, 6)))
        val started = Moment(
            id = MomentId("piano"), title = "Piano", phrase = "learning the piano", date = LocalDate(2020, 1, 1),
            kind = MomentKind.STARTED, owner = Owner.Mine, countingIn = setOf(CountingUnit.DAYS), headsUp = HeadsUp.NONE,
        )
        assertNull(quotes.quote(started, LocalDate(2026, 12, 6)))
    }

    private fun file(
        source: String = "https://en.wikiquote.org/wiki/B",
        verified: Boolean = true,
        published: Int? = 1900,
        died: Int? = 1920,
    ) = """{"quotes": [{"lines": ["A"], "by": "B", "source": "$source", "site": "Wikiquote", "verified": $verified,
        "published": $published, "authorDied": $died, "authorDiedChecked": "y", "checked": "x"}]}"""

    @Test
    fun aQuoteThatMeetsTheRuleReads() {
        assertEquals(1, RemembranceQuotes.decode(file(), thisYear = 2026).quotes.size)
    }

    @Test
    fun quotesNeedACheckedSource() {
        assertTrue(runCatching { RemembranceQuotes.decode(file(source = "https://example.com"), thisYear = 2026) }.isFailure)
        assertEquals(0, RemembranceQuotes.decode(file(source = "https://example.com", verified = false), thisYear = 2026).quotes.size)
    }

    @Test
    fun quotesMustBePublishedBefore1929() {
        assertTrue(runCatching { RemembranceQuotes.decode(file(published = 1929), thisYear = 2026) }.isFailure)
        assertTrue(runCatching { RemembranceQuotes.decode(file(published = null), thisYear = 2026) }.isFailure)
    }

    @Test
    fun theAuthorMustHaveDiedMoreThan70YearsAgo() {
        assertEquals(1, RemembranceQuotes.decode(file(died = 1955), thisYear = 2026).quotes.size)
        assertTrue(runCatching { RemembranceQuotes.decode(file(died = 1956), thisYear = 2026) }.isFailure)
        assertTrue(runCatching { RemembranceQuotes.decode(file(died = null), thisYear = 2026) }.isFailure)
    }
}
