/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.perspective

import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PerspectiveFactsTest {
    private val facts = PerspectiveFacts()

    /** "Now · 6 Dec 2026" in the screen designs. */
    private val today = LocalDate(2026, 12, 6)

    private fun moment(
        date: LocalDate,
        kind: MomentKind = MomentKind.STARTED,
        owner: Owner = Owner.Mine,
        precision: DatePrecision = DatePrecision.DAY,
        id: String = "m",
        quotes: Boolean = false,
    ) = Moment(
        id = MomentId(id),
        title = "A moment",
        phrase = if (kind == MomentKind.STARTED) "learning the piano" else null,
        date = date,
        datePrecision = precision,
        kind = kind,
        owner = owner,
        countingIn = setOf(CountingUnit.DAYS),
        headsUp = HeadsUp.NONE,
        anniversaryOf = if (kind == MomentKind.ANNIVERSARY) AnniversaryOccasion.WEDDING else null,
        remembranceQuotes = quotes,
    )

    private fun daysAgo(days: Int) = moment(today.minus(days, DateTimeUnit.DAY))

    private fun text(moment: Moment, id: String, units: MeasurementSystem = MeasurementSystem.METRIC): String? =
        facts.cards(moment, today, units).singleOrNull { it.id == id }?.text

    // The examples in the screen designs.

    @Test
    fun issOrbitsFor1000Days() {
        assertEquals("The International Space Station has circled Earth about 15,500 times since then.", text(daysAgo(1_000), "iss-orbits"))
    }

    @Test
    fun tidesFor1000Days() {
        assertEquals("The tide has come in and gone out nearly 2,000 times since then.", text(daysAgo(1_000), "tides"))
    }

    @Test
    fun mercuryFor448Days() {
        assertEquals("Mercury has circled the Sun five times since then.", text(daysAgo(448), "mercury-laps"))
    }

    // Rate facts.

    @Test
    fun earthCarriesThePersonWhoseMomentItIs() {
        assertEquals("Earth has carried you as far as nearly 7,000 trips to the Moon since then.", text(daysAgo(1_000), "earth-orbit"))
        val sams = moment(today.minus(1_000, DateTimeUnit.DAY), owner = Owner.Someone("Sam"))
        assertEquals("Earth has carried Sam as far as nearly 7,000 trips to the Moon since then.", text(sams, "earth-orbit"))
    }

    @Test
    fun moonDriftUsesThePersonsUnits() {
        assertEquals("The Moon has drifted about 10 cm further from Earth since then.", text(daysAgo(1_000), "moon-drift"))
        assertEquals("The Moon has drifted about 4 inches further from Earth since then.", text(daysAgo(1_000), "moon-drift", MeasurementSystem.IMPERIAL))
        val howWeKnow = facts.cards(daysAgo(1_000), today, MeasurementSystem.IMPERIAL).single { it.id == "moon-drift" }.howWeKnow
        assertEquals("The Moon moves away from Earth by about 1.5 inches a year.", howWeKnow)
    }

    @Test
    fun issFactsOnlyCountFromTheStationsLaunch() {
        assertNull(text(moment(LocalDate(1998, 11, 19)), "iss-orbits"))
        assertTrue(text(moment(LocalDate(1998, 11, 20)), "iss-orbits") != null)
    }

    @Test
    fun issFactsStopWhenTheStationIsExpectedToEnd() {
        val m = moment(LocalDate(2020, 1, 1))
        assertTrue(facts.cards(m, LocalDate(2030, 12, 31)).any { it.id == "iss-orbits" })
        assertTrue(facts.cards(m, LocalDate(2031, 1, 1)).none { it.id == "iss-orbits" })
    }

    @Test
    fun aPlanetNeedsOneWholeLap() {
        assertNull(text(daysAgo(87), "mercury-laps"))
        assertEquals("Mercury has circled the Sun once since then.", text(daysAgo(88), "mercury-laps"))
        assertEquals("Venus has circled the Sun twice since then.", text(daysAgo(450), "venus-laps"))
        assertEquals("Mercury has circled the Sun 41 times since then.", text(daysAgo(3_650), "mercury-laps"))
    }

    // Calendar facts.

    @Test
    fun totalSolarEclipsesAfterTheMoment() {
        assertEquals("Two total solar eclipses have crossed the Earth since then.", text(moment(LocalDate(2024, 1, 1)), "total-solar-eclipses"))
        assertEquals("A total solar eclipse has crossed the Earth since then.", text(moment(LocalDate(2025, 1, 1)), "total-solar-eclipses"))
        // On the day of an eclipse, that one isn't "since then".
        assertEquals("A total solar eclipse has crossed the Earth since then.", text(moment(LocalDate(2024, 4, 8)), "total-solar-eclipses"))
        assertNull(text(moment(LocalDate(2026, 8, 12)), "total-solar-eclipses"))
    }

    @Test
    fun eclipsesAreOnlyCountedWhereTheTableIsComplete() {
        // The table starts with the 21st century.
        assertNull(text(moment(LocalDate(2000, 12, 31)), "total-solar-eclipses"))
        assertEquals("16 total solar eclipses have crossed the Earth since then.", text(moment(LocalDate(2001, 1, 1)), "total-solar-eclipses"))
    }

    @Test
    fun olympicGamesAfterTheMoment() {
        assertEquals("Two Olympic Games have come and gone since then.", text(moment(LocalDate(2023, 1, 1)), "olympic-games"))
        assertEquals("One Olympic Games has come and gone since then.", text(moment(LocalDate(2025, 1, 1)), "olympic-games"))
        assertNull(text(moment(LocalDate(1991, 12, 31)), "olympic-games"))
    }

    @Test
    fun olympicGamesStopBeforeTheNextGamesTheTableDoesNotHave() {
        val m = moment(LocalDate(2020, 1, 1))
        assertTrue(facts.cards(m, LocalDate(2028, 7, 29)).any { it.id == "olympic-games" })
        assertTrue(facts.cards(m, LocalDate(2028, 7, 30)).none { it.id == "olympic-games" })
    }

    @Test
    fun fridayThe13thsMatchTheCalendar() {
        var day = LocalDate(1990, 1, 1)
        val end = LocalDate(2030, 12, 31)
        val byYear = mutableMapOf<Int, Int>()
        var total = 0L
        while (day <= end) {
            if (day.day == 13 && day.dayOfWeek == DayOfWeek.FRIDAY) {
                total++
                byYear[day.year] = (byYear[day.year] ?: 0) + 1
            }
            day = day.plus(1, DateTimeUnit.DAY)
        }
        assertEquals(total, PerspectiveFacts.fridayThe13ths(LocalDate(1989, 12, 31), end))
        // Wikipedia: "at least once every year but can occur up to three times in the same year".
        assertTrue(byYear.size == 41 && byYear.values.all { it in 1..3 })
    }

    @Test
    fun fridayThe13thsSpeakToWhoeverTheMomentBelongsTo() {
        val start = LocalDate(2026, 1, 1) // 2026: February, March and November.
        assertEquals("You’ve lived through three Friday the 13ths since then.", text(moment(start), "friday-13"))
        assertEquals("Sam has lived through three Friday the 13ths since then.", text(moment(start, owner = Owner.Someone("Sam")), "friday-13"))
        assertEquals(
            "You & Alex have lived through one Friday the 13th since then.",
            text(moment(LocalDate(2026, 4, 1), kind = MomentKind.ANNIVERSARY, owner = Owner.Ours("Alex")), "friday-13"),
        )
    }

    @Test
    fun onTheirOwnShareCardThePersonSpeaks() {
        val start = LocalDate(2026, 1, 1)
        fun firstPerson(moment: Moment) = facts.cards(moment, today, since = MomentWording.sinceInFirstPerson(moment), firstPerson = true)
            .single { it.id == "friday-13" }.text
        assertEquals("I’ve lived through three Friday the 13ths since I started learning the piano.", firstPerson(moment(start)))
        assertEquals(
            "We’ve lived through one Friday the 13th since we got married.",
            firstPerson(moment(LocalDate(2026, 4, 1), kind = MomentKind.ANNIVERSARY, owner = Owner.Ours("Alex"))),
        )
        // Someone else's moment still names them.
        assertEquals(
            "Sam has lived through three Friday the 13ths since Sam started learning the piano.",
            firstPerson(moment(start, owner = Owner.Someone("Sam"))),
        )
    }

    // Spotlight facts.

    @Test
    fun starlightFromTheFarthestStarWhoseLightSetOutSince() {
        assertNull(text(moment(LocalDate(2023, 1, 1)), "starlight"))
        assertEquals("The light reaching us tonight from Proxima Centauri set out around 2022.", text(moment(LocalDate(2021, 6, 1)), "starlight"))
        assertEquals("The light reaching us tonight from Sirius set out around 2018.", text(moment(LocalDate(2016, 12, 6)), "starlight"))
        assertEquals("The light reaching us tonight from Arcturus set out around 1990.", text(moment(LocalDate(1960, 1, 1)), "starlight"))
        val card = facts.cards(moment(LocalDate(2000, 1, 1)), today).single { it.id == "starlight" }
        assertEquals("https://en.wikipedia.org/wiki/Vega", card.source.url)
        assertEquals("Vega is about 25 light-years away, so its light takes about 25 years to reach us.", card.howWeKnow)
    }

    @Test
    fun someoneHasAlwaysBeenLivingInSpaceForBirthdays() {
        val mine = moment(LocalDate(1995, 11, 2), kind = MomentKind.BIRTHDAY)
        assertEquals("Since you were about five, someone has always been living in space.", text(mine, "people-in-space"))
        val sams = moment(LocalDate(1999, 8, 2), kind = MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"))
        assertEquals("Since Sam was about one, someone has always been living in space.", text(sams, "people-in-space"))
        assertNull(text(moment(LocalDate(2000, 6, 1), kind = MomentKind.BIRTHDAY), "people-in-space"))
        assertNull(text(moment(LocalDate(1995, 11, 2)), "people-in-space"))
    }

    @Test
    fun cicadasForThirteenOrSeventeenYears() {
        assertTrue(text(moment(LocalDate(2013, 12, 6)), "cicadas") != null)
        assertTrue(text(moment(LocalDate(2009, 6, 1)), "cicadas") != null)
        assertNull(text(moment(LocalDate(2012, 12, 6)), "cicadas"))
    }

    @Test
    fun arcticTernForAboutAYear() {
        assertEquals("In a year, an Arctic tern flies from the Arctic to the Antarctic and back.", text(daysAgo(365), "arctic-tern"))
        assertNull(text(daysAgo(349), "arctic-tern"))
        assertNull(text(daysAgo(381), "arctic-tern"))
    }

    // The deck.

    @Test
    fun nothingForRemembrances() {
        val nana = moment(LocalDate(2015, 12, 6), kind = MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana"))
        assertTrue(facts.deck(nana, today).isEmpty())
    }

    @Test
    fun nothingWithoutAYearOrBeforeTheMomentHasHappened() {
        val noYear = moment(LocalDate(2000, 3, 14), kind = MomentKind.BIRTHDAY, precision = DatePrecision.NO_YEAR)
        assertTrue(facts.deck(noYear, today).isEmpty())
        assertTrue(facts.deck(moment(today), today).isEmpty())
        assertTrue(facts.deck(moment(today.plus(1, DateTimeUnit.DAY)), today).isEmpty())
    }

    @Test
    fun theDeckOpensWithAStrongCardAndLoops() {
        for (days in listOf(400, 448, 1_000, 3_000, 9_988)) {
            val deck = facts.deck(daysAgo(days), today)
            assertTrue(deck.size > 1)
            assertNotEquals(FactType.RATE, deck.card(0).type, "$days days")
            assertEquals(deck.card(0), deck.card(deck.size))
            assertEquals(deck.card(deck.size - 1), deck.card(-1))
            assertEquals(deck.cards.toSet(), facts.cards(daysAgo(days), today).toSet())
        }
    }

    @Test
    fun aFullLoopNeverShowsTwoOfOneFamilyInARowWhenAvoidable() {
        var day = LocalDate(1950, 1, 1)
        var decksChecked = 0
        while (day < today) {
            for (kind in listOf(MomentKind.STARTED, MomentKind.BIRTHDAY)) {
                val deck = facts.deck(moment(day, kind = kind, id = "loop-$day-$kind"), today)
                val n = deck.size
                if (n < 2) continue
                decksChecked++
                val counts = deck.cards.groupingBy { it.topic }.eachCount()
                // In a loop, one family can be kept apart only if it has at most half the cards.
                val avoidable = counts.values.max() * 2 <= n
                val repeats = (0 until n).count { deck.card(it).topic == deck.card(it + 1).topic }
                if (avoidable) assertEquals(0, repeats, "$day $kind: ${deck.cards.map { it.topic }}")
                if (deck.cards.any { it.type != FactType.RATE }) assertNotEquals(FactType.RATE, deck.card(0).type)
            }
            day = day.plus(53, DateTimeUnit.DAY)
        }
        assertTrue(decksChecked > 500)
    }

    @Test
    fun arrangingKeepsFamiliesApartAndOpensStrong() {
        fun card(id: String, topic: FactTopic, type: FactType = FactType.RATE) =
            FactCard(id, type, topic, FactTone.BRIGHT, id, id, FactSource("https://en.wikipedia.org/wiki/X", "x"))
        val shuffled = listOf(
            card("a", FactTopic.SKY), card("b", FactTopic.SKY), card("c", FactTopic.SKY),
            card("d", FactTopic.OUR_PLANET), card("e", FactTopic.OUR_PLANET),
            card("f", FactTopic.CALENDAR, FactType.CALENDAR),
        )
        val arranged = PerspectiveFacts.arrange(shuffled)
        assertEquals("f", arranged.first().id)
        assertEquals(shuffled.toSet(), arranged.toSet())
        arranged.indices.forEach { i -> assertNotEquals(arranged[i].topic, arranged[(i + 1) % arranged.size].topic, "${arranged.map { it.id }}") }

        // Four of one family in six can't be kept apart: they're spread as evenly as they go.
        val crowded = PerspectiveFacts.arrange(
            listOf(card("s", FactTopic.SKY, FactType.SPOTLIGHT), card("t", FactTopic.SKY), card("u", FactTopic.SKY), card("v", FactTopic.SKY), card("w", FactTopic.PEOPLE), card("x", FactTopic.CALENDAR)),
        )
        assertEquals(6, crowded.size)
        assertEquals("s", crowded.first().id)
    }

    @Test
    fun theDeckIsTheSameEachTimeForAMoment() {
        val a = facts.deck(daysAgo(1_000), today)
        val b = facts.deck(daysAgo(1_000), today)
        assertEquals(a.cards, b.cards)
    }

    @Test
    fun everyCardIsShortTrueToTheRulesAndSourced() {
        var day = LocalDate(1950, 1, 1)
        while (day < today) {
            for (owner in listOf(Owner.Mine, Owner.Someone("Sam"))) {
                for (kind in listOf(MomentKind.STARTED, MomentKind.BIRTHDAY)) {
                    facts.cards(moment(day, kind = kind, owner = owner), today).forEach { card ->
                        assertTrue(Framing.problems(card.text).isEmpty(), card.text)
                        assertTrue(card.text.split(' ').size <= 15, "Too long: ${card.text}")
                        assertTrue(card.text.endsWith('.') && !card.text.contains('{'), card.text)
                        assertTrue(card.source.url.startsWith("https://en.wikipedia.org/wiki/"), card.source.url)
                    }
                }
            }
            day = day.plus(37, DateTimeUnit.DAY)
        }
    }
}
