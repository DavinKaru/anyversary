/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.perspective

import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.yearsUntil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * The perspective fact engine: answers "why is this meaningful?" using only the time elapsed since
 * a moment. The world keeps the moment company; it never competes with it.
 *
 * Every fact comes from [library] and is worked out from the moment's date and today, so it is always
 * true on the day it's shown. Nothing is generated: each sentence is a checked template.
 *
 * Remembrances get no facts at all, nor do birthdays without a year (their age isn't known).
 */
class PerspectiveFacts(private val library: FactLibrary = FactLibrary.bundled) {

    /**
     * The deck for [moment] on [today]: a strong opener (a spotlight or calendar fact) first, then the
     * rest, with no two cards in a row from the same family (topic) whenever the cards allow it,
     * counting the step from the last card back to the first, since the deck loops. The order is the same every time for the same moment and day, so the deck doesn't jump
     * about between screens.
     *
     * @param units metric or imperial, from the phone's region.
     * @param since how the facts refer back to the moment; "since then" under a card that already
     *   names it.
     * @param firstPerson the facts spoken by the person whose moment it is, as on their share card:
     *   "I've lived through…", "Earth has carried me…" ("we" and "us" for a shared moment).
     */
    fun deck(
        moment: Moment,
        today: LocalDate,
        units: MeasurementSystem = MeasurementSystem.METRIC,
        since: String = "since then",
        firstPerson: Boolean = false,
    ): FactDeck {
        val cards = cards(moment, today, units, since, firstPerson)
        if (cards.isEmpty()) return FactDeck(emptyList())
        val shuffled = cards.shuffled(Random(seed(moment.id.value)))
        return FactDeck(arrange(shuffled))
    }

    /** Every fact that holds for [moment] on [today], in the library's order. */
    fun cards(
        moment: Moment,
        today: LocalDate,
        units: MeasurementSystem = MeasurementSystem.METRIC,
        since: String = "since then",
        firstPerson: Boolean = false,
    ): List<FactCard> {
        if (moment.kind == MomentKind.REMEMBRANCE) return emptyList()
        if (moment.datePrecision == DatePrecision.NO_YEAR) return emptyList()
        if (moment.date >= today) return emptyList()
        return library.facts.mapNotNull { fact -> card(fact, moment, today, units, since, firstPerson) }
    }

    private fun card(fact: FactDefinition, moment: Moment, today: LocalDate, units: MeasurementSystem, since: String, firstPerson: Boolean): FactCard? {
        val days = moment.date.daysUntil(today)
        if (fact.minDays != null && days < fact.minDays) return null
        if (fact.maxDays != null && days > fact.maxDays) return null
        if (fact.momentFrom != null && moment.date < fact.momentFrom) return null
        if (fact.todayUntil != null && today > fact.todayUntil) return null
        if (fact.kinds != null && moment.kind !in fact.kinds) return null

        val values = mutableMapOf("since" to since)
        values += person(moment.owner, firstPerson)
        var one = false
        var source = fact.source
        var howWeKnow = if (units == MeasurementSystem.IMPERIAL) fact.howWeKnowImperial ?: fact.howWeKnow else fact.howWeKnow

        when (val calc = fact.calculation) {
            is Calculation.Rate -> {
                val amount = calc.perDay * days
                values["n"] = when {
                    calc.length -> FactNumbers.length(amount, units)
                    calc.divideBy != null -> FactNumbers.about(amount / calc.divideBy)
                    else -> FactNumbers.about(amount)
                }
            }
            is Calculation.Laps -> {
                val laps = floor(days / calc.periodDays).toLong()
                if (laps < 1) return null
                values["n"] = FactNumbers.times(laps)
            }
            is Calculation.Occurrences -> {
                val count = calc.dates.count { it > moment.date && it <= today }.toLong()
                if (count < 1) return null
                one = count == 1L
                values["n"] = FactNumbers.count(count)
            }
            Calculation.FridayThe13th -> {
                val count = fridayThe13ths(moment.date, today)
                if (count < 1) return null
                one = count == 1L
                values["n"] = FactNumbers.count(count)
            }
            is Calculation.Starlight -> {
                val years = days / DAYS_PER_YEAR
                val star = calc.stars.lastOrNull { it.lightYears <= years } ?: return null
                val setOut = today.minus((star.lightYears * DAYS_PER_YEAR).roundToInt(), DateTimeUnit.DAY)
                values["star"] = star.name
                values["year"] = setOut.year.toString()
                values["light_years"] = lightYears(star.lightYears)
                source = star.source
            }
            is Calculation.AgeAt -> {
                if (moment.date >= calc.date) return null
                val age = (moment.date.daysUntil(calc.date) / DAYS_PER_YEAR).roundToLong()
                if (age < 1) return null
                values["age"] = FactNumbers.count(age)
            }
            is Calculation.WholeYears -> if (moment.date.yearsUntil(today) !in calc.years) return null
            Calculation.Span -> Unit
        }

        val template = if (one) fact.textOne ?: fact.text else fact.text
        return FactCard(
            id = fact.id,
            type = fact.type,
            topic = fact.topic,
            tone = fact.tone,
            text = fill(template, values).capitaliseFirst(),
            howWeKnow = fill(howWeKnow, values).capitaliseFirst(),
            source = source,
        )
    }

    /**
     * Words for the person whose moment it is; never a pronoun for someone else. In the
     * [firstPerson], the person speaks: "me", "I've", "I was" ("us", "we've", "we were" together).
     */
    private fun person(owner: Owner, firstPerson: Boolean): Map<String, String> = when {
        owner is Owner.Someone -> mapOf("you" to owner.name, "you_have" to "${owner.name} has", "you_were" to "${owner.name} was")
        firstPerson && owner is Owner.Ours -> mapOf("you" to "us", "you_have" to "we’ve", "you_were" to "we were")
        firstPerson -> mapOf("you" to "me", "you_have" to "I’ve", "you_were" to "I was")
        owner is Owner.Ours -> "you & ${owner.withName}".let { mapOf("you" to it, "you_have" to "$it have", "you_were" to "$it were") }
        else -> mapOf("you" to "you", "you_have" to "you’ve", "you_were" to "you were")
    }

    private fun fill(template: String, values: Map<String, String>): String =
        // Every brace escaped: Android's regex engine rejects a bare "}" that the JVM accepts.
        Regex("\\{([a-z_]+)\\}").replace(template) { match ->
            values[match.groupValues[1]] ?: error("No value for {${match.groupValues[1]}} in \"$template\".")
        }

    private fun String.capitaliseFirst(): String = replaceFirstChar { it.uppercaseChar() }

    /** "25", "8.6", "4.25". */
    private fun lightYears(value: Double): String {
        val hundredths = (value * 100).roundToLong()
        return if (hundredths % 100 == 0L) "${hundredths / 100}" else "$value"
    }

    internal companion object {
        const val DAYS_PER_YEAR = 365.25

        /**
         * [shuffled] in deck order: a strong opener first (a spotlight or calendar fact, the first one
         * in [shuffled] that allows it), then the rest, never two of one family in a row, the last
         * back to the first included, when the cards allow it. Within that, the shuffled order holds.
         * When it can't be done (most cards from one family), the cards are spread as evenly as they go.
         */
        fun arrange(shuffled: List<FactCard>): List<FactCard> {
            if (shuffled.size < 2) return shuffled
            val openers = shuffled.filter { it.type != FactType.RATE }.ifEmpty { listOf(shuffled.first()) }
            val budget = intArrayOf(SEARCH_BUDGET)
            for (opener in openers) {
                search(listOf(opener), shuffled - opener, shuffled, budget)?.let { return it }
            }
            return spread(openers.first(), shuffled - openers.first(), shuffled)
        }

        /** Depth-first: the next card from a different family, the family with most cards left first. */
        private fun search(placed: List<FactCard>, rest: List<FactCard>, order: List<FactCard>, budget: IntArray): List<FactCard>? {
            // Decks are small, but a bound keeps the search quick whatever the cards.
            if (--budget[0] < 0) return null
            val first = placed.first().topic
            val previous = placed.last().topic
            if (rest.isEmpty()) return placed.takeIf { placed.size < 2 || previous != first }
            val counts = rest.groupingBy { it.topic }.eachCount()
            // Every family must fit between cards of other families: no more than half the rest, rounded up.
            if (counts.values.max() > (rest.size + 1) / 2) return null
            for (topic in familiesByNeed(rest, counts, order)) {
                if (topic == previous) continue
                val card = rest.first { it.topic == topic }
                search(placed + card, rest - card, order, budget)?.let { return it }
            }
            return null
        }

        private const val SEARCH_BUDGET = 20_000

        /** When no arrangement keeps families apart: still avoid repeats where possible, greedily. */
        private fun spread(opener: FactCard, rest: List<FactCard>, order: List<FactCard>): List<FactCard> {
            val placed = mutableListOf(opener)
            val left = rest.toMutableList()
            while (left.isNotEmpty()) {
                val counts = left.groupingBy { it.topic }.eachCount()
                val topic = familiesByNeed(left, counts, order).firstOrNull { it != placed.last().topic } ?: left.first().topic
                val card = left.first { it.topic == topic }
                placed += card
                left -= card
            }
            return placed
        }

        /** Families with most cards left first; ties by which comes first in the shuffled order. */
        private fun familiesByNeed(rest: List<FactCard>, counts: Map<FactTopic, Int>, order: List<FactCard>): List<FactTopic> =
            rest.map { it.topic }.distinct().sortedWith(
                compareByDescending<FactTopic> { counts.getValue(it) }.thenBy { topic -> order.indexOfFirst { it.topic == topic } },
            )

        /** Friday the 13ths after [from], up to and including [to]. */
        fun fridayThe13ths(from: LocalDate, to: LocalDate): Long {
            var count = 0L
            var year = from.year
            var month = from.month.ordinal + 1
            while (true) {
                val thirteenth = LocalDate(year, month, 13)
                if (thirteenth > to) return count
                if (thirteenth > from && thirteenth.dayOfWeek == DayOfWeek.FRIDAY) count++
                if (month == 12) {
                    month = 1
                    year++
                } else {
                    month++
                }
            }
        }

        /** A stable seed from the moment's id (FNV-1a), the same on every platform. */
        fun seed(id: String): Int {
            var hash = 0x811C9DC5.toInt()
            for (c in id) {
                hash = hash xor c.code
                hash *= 0x01000193
            }
            return hash
        }
    }
}
