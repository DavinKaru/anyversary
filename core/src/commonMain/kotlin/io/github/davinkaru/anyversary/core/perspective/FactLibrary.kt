/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.perspective

import io.github.davinkaru.anyversary.core.moment.MomentKind
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Every perspective fact, read from `data/facts.json` (embedded at build time) and checked as it's
 * read: the shape of each fact, its Wikipedia source, its placeholders and the banned framings. A
 * problem fails loudly; the tests read the bundled library, so a bad edit never ships.
 */
class FactLibrary internal constructor(internal val facts: List<FactDefinition>) {
    companion object {
        /** The facts that ship with the app. */
        val bundled: FactLibrary by lazy { decode(GeneratedPerspectiveData.facts) }

        internal fun decode(text: String): FactLibrary {
            val file = json.decodeFromString(FactsFileV1.serializer(), text)
            check(file.format == "anyversary-facts") { "Not a facts file: format \"${file.format}\"." }
            check(file.version == 1) { "Unknown facts file version ${file.version}." }
            val facts = file.facts.map { entry ->
                try {
                    entry.toDefinition()
                } catch (e: IllegalArgumentException) {
                    throw IllegalStateException("Fact \"${entry.id}\": ${e.message}", e)
                } catch (e: IllegalStateException) {
                    throw IllegalStateException("Fact \"${entry.id}\": ${e.message}", e)
                }
            }
            val duplicate = facts.groupBy { it.id }.entries.firstOrNull { it.value.size > 1 }?.key
            check(duplicate == null) { "Two facts share the id \"$duplicate\"." }
            return FactLibrary(facts)
        }

        private val json = Json { ignoreUnknownKeys = false }
    }
}

/** Wording that must never appear on a card, from the banned framings. */
internal object Framing {
    /**
     * Whole words or phrases that compare the moment with someone else's effort ("longer than it
     * took to build…"), shrink it ("only 2%"), or set it beside wars, disasters or extinctions.
     */
    val BANNED: List<String> = listOf(
        "only", "just", "merely", "barely", "mere", "took", "longer than", "shorter than", "faster than",
        "build", "built", "war", "wars", "battle", "disaster", "disasters", "catastrophe", "extinct",
        "extinction", "died", "death", "deaths", "killed",
    )

    /** The words of [text] that break the rules, if any. An exclamation mark counts too. */
    fun problems(text: String): List<String> {
        val lower = text.lowercase()
        val found = BANNED.filter { Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(lower) }
        return if ('!' in text) found + "!" else found
    }
}

internal class FactDefinition(
    val id: String,
    val type: FactType,
    val topic: FactTopic,
    val tone: FactTone,
    val text: String,
    val textOne: String?,
    val rounding: Rounding,
    val howWeKnow: String,
    val howWeKnowImperial: String?,
    val source: FactSource,
    val minDays: Int?,
    val maxDays: Int?,
    /** The moment must be on or after this date (before it, the fact isn't true or the table is incomplete). */
    val momentFrom: LocalDate?,
    /** The fact holds only until this day (a table's last day, the ISS's planned end). */
    val todayUntil: LocalDate?,
    /** Only these kinds of moment, or any kind when null. */
    val kinds: Set<MomentKind>?,
    val calculation: Calculation,
)

/** How the number in a fact is written. */
internal enum class Rounding {
    /** "about 15,500", "nearly 2,000", "about 10 cm". */
    ABOUT,

    /** "once", "twice", "five times", "12 times". */
    TIMES,

    /** "two", "12"; with the singular wording for one. */
    COUNT,

    /** No number. */
    NONE,
}

internal sealed interface Calculation {
    /** [perDay] times the days elapsed, optionally divided by [divideBy], or a length in metres. */
    class Rate(val perDay: Double, val divideBy: Double?, val length: Boolean) : Calculation

    /** Whole orbits of a planet. */
    class Laps(val periodDays: Double) : Calculation

    /** Calendar occurrences after the moment, up to today. Dates sorted. */
    class Occurrences(val dates: List<LocalDate>) : Calculation

    /** Friday the 13ths after the moment, up to today. */
    data object FridayThe13th : Calculation

    /** Light from the farthest star that set out after the moment. */
    class Starlight(val stars: List<Star>) : Calculation

    /** How old someone was on [date] (birthdays). */
    class AgeAt(val date: LocalDate) : Calculation

    /** Exactly one of these numbers of whole years has passed. */
    class WholeYears(val years: Set<Int>) : Calculation

    /** Holds whenever the moment is within the fact's day range. */
    data object Span : Calculation
}

internal class Star(val name: String, val lightYears: Double, val source: FactSource)

// The file's shape. Fields documenting where a value was checked ("checked", "line", "validity",
// "rule", "note") are read and kept with the data so contributors can verify every value.

@Serializable
internal class FactsFileV1(val format: String, val version: Int, val note: String? = null, val facts: List<FactEntry>)

@Serializable
internal class FactEntry(
    val id: String,
    val type: String,
    val topic: String,
    val tone: String,
    val calculation: String,
    val text: String,
    val textOne: String? = null,
    val rounding: String = "none",
    val howWeKnow: String,
    val howWeKnowImperial: String? = null,
    val source: SourceEntry,
    val checked: String? = null,
    val validity: String? = null,
    val rule: String? = null,
    val minDays: Int? = null,
    val maxDays: Int? = null,
    val momentFrom: String? = null,
    val todayUntil: String? = null,
    val kinds: List<String>? = null,
    val perDay: Double? = null,
    val perYear: Double? = null,
    val everyMinutes: Double? = null,
    val divideBy: Double? = null,
    val length: Boolean = false,
    val periodDays: Double? = null,
    val occurrences: List<OccurrenceEntry>? = null,
    val stars: List<StarEntry>? = null,
    val sinceDate: String? = null,
    val wholeYears: List<Int>? = null,
)

@Serializable
internal class SourceEntry(val url: String, val topic: String)

@Serializable
internal class OccurrenceEntry(val date: String, val name: String? = null, val source: String? = null, val line: String)

@Serializable
internal class StarEntry(val name: String, val lightYears: Double, val checked: String, val source: SourceEntry)

private const val WIKIPEDIA = "https://en.wikipedia.org/wiki/"
private const val DAYS_PER_YEAR = 365.25
private const val MINUTES_PER_DAY = 1440.0

/** The placeholders a fact's wording may use. */
private val PLACEHOLDERS = setOf("n", "since", "you", "you_have", "you_were", "age", "star", "year", "light_years")

private fun FactEntry.toDefinition(): FactDefinition {
    require(id.matches(Regex("[a-z0-9]+(-[a-z0-9]+)*"))) { "ids are lower-case words joined by hyphens." }
    val calc = calculation()
    val rounding = when (rounding) {
        "about" -> Rounding.ABOUT
        "times" -> Rounding.TIMES
        "count" -> Rounding.COUNT
        "none" -> Rounding.NONE
        else -> error("Unknown rounding \"$rounding\".")
    }
    val wording = listOfNotNull(text, textOne, howWeKnow, howWeKnowImperial)
    wording.forEach { line ->
        val problems = Framing.problems(line)
        require(problems.isEmpty()) { "Banned framing ${problems.joinToString { "\"$it\"" }} in \"$line\"." }
        // Every brace escaped: Android's regex engine rejects a bare "}" that the JVM accepts.
        Regex("\\{([^\\}]*)\\}").findAll(line).forEach {
            require(it.groupValues[1] in PLACEHOLDERS) { "Unknown placeholder {${it.groupValues[1]}} in \"$line\"." }
        }
    }
    require((rounding == Rounding.NONE) == ("{n}" !in text)) { "Has {n} exactly when it has a rounding rule." }
    require(textOne == null || rounding == Rounding.COUNT) { "Only a count has singular wording." }
    require(rounding != Rounding.COUNT || textOne != null) { "A count needs its singular wording (textOne)." }
    if (minDays != null && maxDays != null) require(minDays <= maxDays) { "minDays is after maxDays." }
    require(todayUntil == null || !validity.isNullOrBlank()) { "A fact with an end date needs \"validity\": why it ends and what to update." }
    return FactDefinition(
        id = id,
        type = when (type) {
            "rate" -> FactType.RATE
            "calendar" -> FactType.CALENDAR
            "spotlight" -> FactType.SPOTLIGHT
            else -> error("Unknown type \"$type\".")
        },
        topic = when (topic) {
            "sky" -> FactTopic.SKY
            "our-planet" -> FactTopic.OUR_PLANET
            "calendar" -> FactTopic.CALENDAR
            "living-world" -> FactTopic.LIVING_WORLD
            "people" -> FactTopic.PEOPLE
            else -> error("Unknown topic \"$topic\".")
        },
        tone = when (tone) {
            "bright" -> FactTone.BRIGHT
            "gentle" -> FactTone.GENTLE
            else -> error("Unknown tone \"$tone\".")
        },
        text = text,
        textOne = textOne,
        rounding = rounding,
        howWeKnow = howWeKnow,
        howWeKnowImperial = howWeKnowImperial,
        source = source.toSource(),
        minDays = minDays,
        maxDays = maxDays,
        momentFrom = momentFrom?.let(LocalDate::parse),
        todayUntil = todayUntil?.let(LocalDate::parse),
        kinds = kinds?.map { kind -> MomentKind.entries.single { it.name.lowercase() == kind } }?.toSet(),
        calculation = calc,
    )
}

private fun FactEntry.calculation(): Calculation = when (calculation) {
    "rate" -> {
        val rates = listOfNotNull(perDay, perYear?.div(DAYS_PER_YEAR), everyMinutes?.let { MINUTES_PER_DAY / it })
        require(rates.size == 1) { "A rate needs exactly one of perDay, perYear or everyMinutes." }
        require(rates.single() > 0) { "A rate must be positive." }
        require(divideBy == null || divideBy > 0) { "divideBy must be positive." }
        require(rounding == "about") { "A rate is always approximate (rounding \"about\")." }
        require(checked != null) { "A rate needs the source line it was checked against (\"checked\")." }
        Calculation.Rate(rates.single(), divideBy, length)
    }
    "laps" -> {
        val period = requireNotNull(periodDays) { "Laps need periodDays." }
        require(period > 0) { "periodDays must be positive." }
        require(checked != null) { "Laps need the source line they were checked against (\"checked\")." }
        Calculation.Laps(period)
    }
    "occurrences" -> {
        val rows = requireNotNull(occurrences) { "Calendar occurrences need their table (\"occurrences\")." }
        require(rows.isNotEmpty()) { "The table is empty." }
        val dates = rows.map { LocalDate.parse(it.date) }
        require(dates.zipWithNext().all { (a, b) -> a < b }) { "Occurrences must be in date order, without repeats." }
        rows.forEach { row -> row.source?.let { require(it.startsWith(WIKIPEDIA)) { "Occurrence ${row.date}: source must be a Wikipedia article." } } }
        require(momentFrom != null && todayUntil != null) { "A table needs the span it covers (momentFrom and todayUntil)." }
        Calculation.Occurrences(dates)
    }
    "friday-13" -> Calculation.FridayThe13th
    "starlight" -> {
        val list = requireNotNull(stars) { "Starlight needs its stars." }
        require(list.isNotEmpty()) { "Starlight needs at least one star." }
        require(list.zipWithNext().all { (a, b) -> a.lightYears < b.lightYears }) { "Stars must be nearest first." }
        Calculation.Starlight(list.map { Star(it.name, it.lightYears, it.source.toSource()) })
    }
    "age-at" -> Calculation.AgeAt(LocalDate.parse(requireNotNull(sinceDate) { "age-at needs sinceDate." }))
    "whole-years" -> {
        val years = requireNotNull(wholeYears) { "whole-years needs wholeYears." }
        require(years.isNotEmpty() && years.all { it > 0 }) { "wholeYears must be positive." }
        Calculation.WholeYears(years.toSet())
    }
    "span" -> {
        require(minDays != null && maxDays != null) { "A span needs minDays and maxDays." }
        Calculation.Span
    }
    else -> error("Unknown calculation \"$calculation\".")
}

private fun SourceEntry.toSource(): FactSource {
    require(url.startsWith(WIKIPEDIA)) { "Sources must be English Wikipedia articles, was $url." }
    require(topic.isNotBlank()) { "A source needs its topic." }
    return FactSource(url, topic)
}
