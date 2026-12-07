/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.perspective

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FactLibraryTest {

    @Test
    fun theBundledLibraryReadsAndCoversEveryFamily() {
        val facts = FactLibrary.bundled.facts
        assertEquals(FactType.entries.toSet(), facts.map { it.type }.toSet())
        assertEquals(FactTopic.entries.toSet(), facts.map { it.topic }.toSet())
    }

    @Test
    fun theCalendarTablesAreComplete() {
        val tables = FactLibrary.bundled.facts.associate { it.id to it.calculation }
        val eclipses = tables.getValue("total-solar-eclipses") as Calculation.Occurrences
        // The list's own introduction: 68 of the century's 224 solar eclipses are total.
        assertEquals(68, eclipses.dates.size)
        assertEquals("2001-06-21", eclipses.dates.first().toString())
        assertEquals("2100-09-04", eclipses.dates.last().toString())
        val games = tables.getValue("olympic-games") as Calculation.Occurrences
        assertEquals(19, games.dates.size) // Nine Summer and ten Winter Games, 1992 to 2026.
    }

    @Test
    fun bannedFramingsAreRefused() {
        val compare = file(text = "Longer than it took to build the Empire State Building {since}.")
        assertTrue(assertFailsWith<IllegalStateException> { FactLibrary.decode(compare) }.message!!.contains("Banned framing"))
        assertFailsWith<IllegalStateException> { FactLibrary.decode(file(text = "That's only 2% of a life {since}.")) }
        assertFailsWith<IllegalStateException> { FactLibrary.decode(file(text = "Two wars have been fought {since}.")) }
        assertFailsWith<IllegalStateException> { FactLibrary.decode(file(text = "Wow, look at the sky {since}!")) }
    }

    @Test
    fun everyFactNeedsAWikipediaSource() {
        val elsewhere = file(url = "https://example.com/tern")
        assertTrue(assertFailsWith<IllegalStateException> { FactLibrary.decode(elsewhere) }.message!!.contains("Wikipedia"))
    }

    @Test
    fun unknownPlaceholdersAreRefused() {
        assertFailsWith<IllegalStateException> { FactLibrary.decode(file(text = "Hello {name} {since}.")) }
    }

    @Test
    fun aGoodFactReads() {
        assertEquals(1, FactLibrary.decode(file()).facts.size)
    }

    @Test
    fun calendarTablesMustBeInOrder() {
        val text = """
            {"format": "anyversary-facts", "version": 1, "facts": [{
              "id": "games", "type": "calendar", "topic": "calendar", "tone": "bright", "calculation": "occurrences",
              "momentFrom": "1992-01-01", "todayUntil": "2028-07-29", "rounding": "count",
              "text": "{n} Games {since}.", "textOne": "One Games {since}.", "howWeKnow": "Counted.",
              "source": {"url": "https://en.wikipedia.org/wiki/Olympic_Games", "topic": "the Olympic Games"},
              "occurrences": [{"date": "2024-08-11", "line": "b"}, {"date": "2022-02-20", "line": "a"}]
            }]}
        """.trimIndent()
        assertTrue(assertFailsWith<IllegalStateException> { FactLibrary.decode(text) }.message!!.contains("date order"))
    }

    private fun file(
        text: String = "In a year, an Arctic tern flies from the Arctic to the Antarctic and back.",
        url: String = "https://en.wikipedia.org/wiki/Arctic_tern",
    ) = """
        {"format": "anyversary-facts", "version": 1, "facts": [{
          "id": "tern", "type": "spotlight", "topic": "living-world", "tone": "gentle", "calculation": "span",
          "minDays": 350, "maxDays": 380, "text": "$text", "howWeKnow": "Every year.",
          "source": {"url": "$url", "topic": "the Arctic tern"}
        }]}
    """.trimIndent()
}

class FactNumbersTest {

    @Test
    fun nearlyJustBelowARoundNumber() {
        assertEquals("nearly 2,000", FactNumbers.about(1_932.0))
        assertEquals("nearly 7,000", FactNumbers.about(6_695.1))
        assertEquals("nearly 900", FactNumbers.about(865.5))
    }

    @Test
    fun aboutOtherwise() {
        assertEquals("about 15,500", FactNumbers.about(15_500.0))
        assertEquals("about 3,300", FactNumbers.about(3_347.6))
        assertEquals("about 19", FactNumbers.about(19.3))
        assertEquals("about 110", FactNumbers.about(108.5))
        assertEquals("about 2,000", FactNumbers.about(2_000.0))
        assertEquals("about 170,000", FactNumbers.about(170_123.0))
        assertEquals("about 2.57 million", FactNumbers.about(2_573_580.0))
        assertEquals("about 1.5 billion", FactNumbers.about(1_501_000_000.0))
    }

    @Test
    fun roundNumbers() {
        assertEquals(2_000.0, FactNumbers.nextRoundNumber(1_932.0))
        assertEquals(20_000.0, FactNumbers.nextRoundNumber(15_500.0))
        assertEquals(3_000.0, FactNumbers.nextRoundNumber(3_000.0))
    }

    @Test
    fun timesAndCounts() {
        assertEquals("once", FactNumbers.times(1))
        assertEquals("twice", FactNumbers.times(2))
        assertEquals("five times", FactNumbers.times(5))
        assertEquals("12 times", FactNumbers.times(12))
        assertEquals("two", FactNumbers.count(2))
        assertEquals("1,200", FactNumbers.count(1_200))
    }

    @Test
    fun lengths() {
        assertEquals("about 10 cm", FactNumbers.length(0.104, MeasurementSystem.METRIC))
        assertEquals("about 1.9 m", FactNumbers.length(1.9, MeasurementSystem.METRIC))
        assertEquals("about 4 inches", FactNumbers.length(0.104, MeasurementSystem.IMPERIAL))
        assertEquals("about 1 inch", FactNumbers.length(0.03, MeasurementSystem.IMPERIAL))
        assertEquals("about 6.2 feet", FactNumbers.length(1.9, MeasurementSystem.IMPERIAL))
    }
}
