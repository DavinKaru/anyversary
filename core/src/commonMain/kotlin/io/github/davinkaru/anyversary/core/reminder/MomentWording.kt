/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.reminder

import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.Month

/**
 * Builds the words for a moment's milestones.
 *
 * The person's own words sit in a fixed slot of a sentence frame ("I started ___", "I ___",
 * "The day we ___"), so first person can be safely turned into second person (I → you, my → your,
 * we → you, our → your). Pronouns are never guessed: someone else's moments use their name.
 *
 * English only for now; translations will move this into resources.
 */
object MomentWording {

    /**
     * The milestone as the moment's sentence, the one the timeline shows and notifications use as
     * their title: "6 years married", "Sam turns 10,000 days old", "1,000 days of running",
     * "11 years since Nana". Someone else's name sits inside the sentence, never as a prefix.
     * Present tense ("Sam turns 27"); the timeline's past tense comes with it in Phase 6b.
     */
    fun milestoneLine(moment: Moment, milestone: Milestone, spellSmallNumbers: Boolean = false): String =
        sentence(moment, milestone, spellSmallNumbers).capitaliseFirst()

    /**
     * [milestoneLine] as it reads mid-sentence, after "Tomorrow: ": "you turn 27",
     * "six years married". Names stay capitalised.
     */
    fun milestoneLineMidSentence(moment: Moment, milestone: Milestone, spellSmallNumbers: Boolean = false): String =
        sentence(moment, milestone, spellSmallNumbers)

    /**
     * The milestone as a timeline row reads it, split around its number so the number can stand
     * out: "6 years married", "Sam turns 10,000 days old", "11 years remembering Nana". With
     * [past], birthdays move into the past tense ("Sam turned 27"); the other sentences read the
     * same either way. A birthday without a year has no count, so "birthday" is the part that
     * stands out: "Mum’s " / "birthday".
     */
    fun timelineLine(moment: Moment, milestone: Milestone, past: Boolean = false): MilestoneSentence {
        val value = milestone.value
        val text = if (moment.kind == MomentKind.REMEMBRANCE && value != null) {
            "${count(milestone.unit, value)} remembering ${rememberedName(moment)}"
        } else {
            sentence(moment, milestone, spell = false, past = past).capitaliseFirst()
        }
        val number = when {
            value == null -> return everyYearLine(moment, text)
            moment.kind == MomentKind.BIRTHDAY && milestone.unit == CountingUnit.YEARS -> number(value)
            else -> count(milestone.unit, value)
        }
        val at = text.indexOf(number)
        if (at < 0) return MilestoneSentence(text, "", "")
        return MilestoneSentence(text.substring(0, at), number, text.substring(at + number.length))
    }

    private fun sentence(moment: Moment, milestone: Milestone, spell: Boolean, past: Boolean = false): String {
        val count = milestone.value?.let { count(milestone.unit, it, spell) }
        val phrase = moment.phrase?.let { ownWords(moment.owner, it) }
        val owner = moment.owner
        val someone = (owner as? Owner.Someone)?.name
        return when (moment.kind) {
            MomentKind.REMEMBRANCE -> "$count since ${rememberedName(moment)}"
            MomentKind.BIRTHDAY -> birthdayLine(moment, milestone, spell, past)
            MomentKind.ANNIVERSARY -> when (moment.anniversaryOf) {
                AnniversaryOccasion.WEDDING -> if (someone != null) "$count since $someone got married" else "$count married"
                AnniversaryOccasion.GETTING_TOGETHER -> if (someone != null) "$count since $someone got together" else "$count together"
                AnniversaryOccasion.ENGAGEMENT -> if (someone != null) "$count since $someone got engaged" else "$count engaged"
                AnniversaryOccasion.OTHER, null ->
                    if (phrase != null) "$count since ${subject(owner)} $phrase" else "$count since ${titleAfterSince(moment)}"
            }
            MomentKind.STARTED -> when {
                phrase == null -> "$count since ${titleAfterSince(moment)}"
                someone != null -> "$count since $someone started $phrase"
                else -> "$count of $phrase"
            }
            MomentKind.ACHIEVED, MomentKind.OTHER ->
                if (phrase != null) "$count since ${subject(owner)} $phrase" else "$count since ${titleAfterSince(moment)}"
        }
    }

    /**
     * When the moment happened, as a sentence ending before the full stop: "You started on
     * 11 March 2024", "Sam was born on 2 August 1999", "You & Alex got married on 12 December 2020".
     * `null` when there's nothing to say (a birthday without a year).
     */
    fun whenItHappened(moment: Moment): String? {
        if (moment.datePrecision == DatePrecision.NO_YEAR) return null
        val subject = subject(moment.owner).capitaliseFirst()
        val on = onDate(moment)
        val phrase = moment.phrase?.let { ownWords(moment.owner, it) }
        return when (moment.kind) {
            MomentKind.STARTED -> "$subject started $on"
            MomentKind.BIRTHDAY -> "$subject ${if (moment.owner is Owner.Someone) "was" else "were"} born $on"
            MomentKind.ANNIVERSARY -> when (moment.anniversaryOf) {
                AnniversaryOccasion.WEDDING -> "$subject got married $on"
                AnniversaryOccasion.GETTING_TOGETHER -> "$subject got together $on"
                AnniversaryOccasion.ENGAGEMENT -> "$subject got engaged $on"
                AnniversaryOccasion.OTHER, null -> if (phrase != null) "$subject $phrase $on" else "${moment.title}, ${date(moment)}"
            }
            MomentKind.ACHIEVED, MomentKind.OTHER -> if (phrase != null) "$subject $phrase $on" else "${moment.title}, ${date(moment)}"
            MomentKind.REMEMBRANCE -> "Remembering ${rememberedName(moment)} since ${date(moment)}"
        }
    }

    /**
     * The reveal after adding a moment, in three lines with the number in the middle: "It's been" /
     * "448 days" / "since you started learning the piano." [days] is the count today. Screen
     * readers read [RevealSentence.sentence], the three lines as one.
     */
    fun reveal(moment: Moment, days: Long, firstYear: Boolean = false): RevealSentence {
        val owner = moment.owner
        val count = count(CountingUnit.DAYS, days)
        val subject = subject(owner)
        val phrase = moment.phrase?.let { ownWords(owner, it) }
        if (moment.kind == MomentKind.REMEMBRANCE) {
            // Before the first remembrance day there's nothing yet to count.
            if (firstYear) return RevealSentence("We’ll remember ${rememberedName(moment)} on", dayMonth(moment), "each year.")
            return RevealSentence("Remembering ${rememberedName(moment)}", count, "since ${date(moment)}.")
        }
        if (moment.datePrecision == DatePrecision.NO_YEAR) {
            val whose = if (owner is Owner.Someone) possessive(owner.name) else "your"
            return RevealSentence("We’ll celebrate $whose birthday on", "${moment.date.day} ${monthName(moment.date.month)}", "every year.")
        }
        if (days <= 0L) return RevealSentence("", "Today", "is where it begins.")
        val since = "It’s been"
        return when (moment.kind) {
            MomentKind.BIRTHDAY -> RevealSentence(if (owner is Owner.Someone) "${owner.name} is" else "You are", count, "old.")
            MomentKind.ANNIVERSARY -> {
                val who = when (owner) {
                    is Owner.Ours -> "You and ${owner.withName} have"
                    is Owner.Someone -> "${owner.name} have"
                    Owner.Mine -> "You have"
                }
                when (moment.anniversaryOf) {
                    AnniversaryOccasion.WEDDING -> RevealSentence("$who been married for", count, "and counting.")
                    AnniversaryOccasion.GETTING_TOGETHER -> RevealSentence("$who been together for", count, "and counting.")
                    AnniversaryOccasion.ENGAGEMENT -> RevealSentence("$who been engaged for", count, "and counting.")
                    AnniversaryOccasion.OTHER, null ->
                        RevealSentence(since, count, if (phrase != null) "since $subject $phrase." else "since ${titleAfterSince(moment)}.")
                }
            }
            MomentKind.STARTED -> RevealSentence(since, count, if (phrase != null) "since $subject started $phrase." else "since ${titleAfterSince(moment)}.")
            MomentKind.ACHIEVED, MomentKind.OTHER ->
                RevealSentence(since, count, if (phrase != null) "since $subject $phrase." else "since ${titleAfterSince(moment)}.")
            MomentKind.REMEMBRANCE -> error("Handled above.")
        }
    }

    /**
     * The moment card's sentence in [unit], split around its number: "Sam is" / "9,988" /
     * "days old", "It’s been" / "64" / "weeks since you started learning the piano",
     * "It's been" / "11 years" / "since 6 December 2015" for a remembrance. [value] is the count today. A
     * birthday without a year, and a moment that began today, read as on the reveal.
     */
    fun card(moment: Moment, unit: CountingUnit, value: Long?, firstYear: Boolean = false): RevealSentence {
        val owner = moment.owner
        // A remembrance before its first remembrance day: never "0 years", the date instead.
        if (firstYear) return rememberedSince(moment)
        if (moment.datePrecision == DatePrecision.NO_YEAR || value == null) return reveal(moment, 0)
        if (value <= 0L && unit == CountingUnit.DAYS) return reveal(moment, 0)
        val number = number(value)
        val units = count(unit, value).substringAfter(' ')
        val subject = subject(owner)
        val phrase = moment.phrase?.let { ownWords(owner, it) }
        val since = "It’s been"
        return when (moment.kind) {
            // A remembrance keeps its unit with the number: "It's been" / "11 years" / "since 6 December 2015".
            MomentKind.REMEMBRANCE -> RevealSentence(since, "$number $units", "since ${date(moment)}")
            MomentKind.BIRTHDAY -> RevealSentence(if (owner is Owner.Someone) "${owner.name} is" else "You are", number, "$units old")
            MomentKind.ANNIVERSARY -> {
                val who = when (owner) {
                    is Owner.Ours -> "You and ${owner.withName} have"
                    is Owner.Someone -> "${owner.name} have"
                    Owner.Mine -> "You have"
                }
                when (moment.anniversaryOf) {
                    AnniversaryOccasion.WEDDING -> RevealSentence("$who been married for", number, units)
                    AnniversaryOccasion.GETTING_TOGETHER -> RevealSentence("$who been together for", number, units)
                    AnniversaryOccasion.ENGAGEMENT -> RevealSentence("$who been engaged for", number, units)
                    AnniversaryOccasion.OTHER, null ->
                        RevealSentence(since, number, if (phrase != null) "$units since $subject $phrase" else "$units since ${titleAfterSince(moment)}")
                }
            }
            MomentKind.STARTED ->
                RevealSentence(since, number, if (phrase != null) "$units since $subject started $phrase" else "$units since ${titleAfterSince(moment)}")
            MomentKind.ACHIEVED, MomentKind.OTHER ->
                RevealSentence(since, number, if (phrase != null) "$units since $subject $phrase" else "$units since ${titleAfterSince(moment)}")
        }
    }

    /**
     * A milestone as the celebration and share card show it, split around its number: "" /
     * "1,000" / "days of running", "Sam turns" / "27" / "", "" / "6" / "years married". The number
     * stands alone; its unit leads the words after it.
     */
    fun celebration(moment: Moment, milestone: Milestone): RevealSentence {
        val line = timelineLine(moment, milestone)
        val value = milestone.value ?: return RevealSentence("", line.text, "")
        if (line.number.isEmpty()) return RevealSentence("", line.text, "")
        val bare = number(value)
        val unit = line.number.removePrefix(bare).trim()
        val rest = listOf(unit, line.after.trim()).filter { it.isNotEmpty() }.joinToString(" ")
        return RevealSentence(line.before.trim(), bare, rest)
    }

    /**
     * How a moment's own share card refers back to it, in the first person, closing a perspective
     * line ("Two total solar eclipses since I started running."): "since I was born", "since we got
     * married", "since Sam started learning the piano". "since then" when there's nothing to say it
     * with.
     */
    fun sinceInFirstPerson(moment: Moment): String {
        val owner = moment.owner
        val who = when (owner) {
            Owner.Mine -> "I"
            is Owner.Someone -> owner.name
            is Owner.Ours -> "we"
        }
        val phrase = moment.phrase?.trim()?.takeIf { it.isNotEmpty() }
        return when (moment.kind) {
            MomentKind.BIRTHDAY -> "since $who ${if (owner is Owner.Mine) "was" else if (owner is Owner.Ours) "were" else "was"} born"
            MomentKind.ANNIVERSARY -> when (moment.anniversaryOf) {
                AnniversaryOccasion.WEDDING -> "since $who got married"
                AnniversaryOccasion.GETTING_TOGETHER -> "since $who got together"
                AnniversaryOccasion.ENGAGEMENT -> "since $who got engaged"
                AnniversaryOccasion.OTHER, null -> phrase?.let { "since $who $it" } ?: "since then"
            }
            MomentKind.STARTED -> phrase?.let { "since $who started $it" } ?: "since then"
            MomentKind.ACHIEVED, MomentKind.OTHER -> phrase?.let { "since $who $it" } ?: "since then"
            MomentKind.REMEMBRANCE -> "since then"
        }
    }

    /**
     * Under a celebration's number: when it all began. "since 11 March 2024"; for a birthday,
     * "Sam was born on 2 August 1999".
     */
    fun celebrationSince(moment: Moment): String? = when {
        moment.datePrecision == DatePrecision.NO_YEAR -> null
        moment.kind == MomentKind.BIRTHDAY -> whenItHappened(moment)
        else -> "since ${date(moment)}"
    }

    /**
     * How far ahead [days] is: "today", "tomorrow", "in 12 days", "in 7 weeks", "in 3 months", then
     * from 12 months "in 1 year", "in 2 years".
     */
    fun inTime(days: Long): String = when {
        days <= 0L -> "today"
        days == 1L -> "tomorrow"
        days < 14 -> "in $days days"
        days < 60 -> "in ${days / 7} weeks"
        days / 30 < 12 -> (days / 30).let { if (it == 1L) "in a month" else "in $it months" }
        else -> years(days).let { if (it == 1L) "in 1 year" else "in $it years" }
    }

    /**
     * How long ago [days] was: "today", "yesterday", "3 days ago", "2 weeks ago", "5 months ago", then
     * from 12 months "1 year ago", "2 years ago".
     */
    fun ago(days: Long): String = when {
        days <= 0L -> "today"
        days == 1L -> "yesterday"
        days < 14 -> "$days days ago"
        days < 60 -> "${days / 7} weeks ago"
        days / 30 < 12 -> (days / 30).let { if (it == 1L) "a month ago" else "$it months ago" }
        else -> years(days).let { if (it == 1L) "1 year ago" else "$it years ago" }
    }

    /** Whole years in [days], at least one: months stop at 11, so 360 to 364 days read as a year. */
    private fun years(days: Long): Long = maxOf(1L, days / 365)

    /** "Sun 6 Dec", for the home header. */
    fun headerDate(date: LocalDate): String = "${dayName(date.dayOfWeek).take(3)} ${date.day} ${monthName(date.month).take(3)}"

    /** "Dec 2026", for a milestone further off. */
    fun monthYear(date: LocalDate): String = "${monthName(date.month).take(3)} ${date.year}"

    /**
     * When a milestone arrives, briefly: "in 12 days" or "in 7 weeks" while it's close, then just
     * the year ("in 2028"), as the milestone settings' hints read.
     */
    fun soonOrYear(today: LocalDate, date: LocalDate): String {
        val days = today.daysUntil(date).toLong()
        return if (days < 60) inTime(days) else "in ${date.year}"
    }

    /**
     * A birthday without a year, split so "birthday" can stand out as a count would: "Mum’s " /
     * "birthday", "Your " / "birthday". Anything else with no count has no part to pick out.
     */
    private fun everyYearLine(moment: Moment, text: String): MilestoneSentence {
        val at = text.lastIndexOf(BIRTHDAY)
        if (moment.datePrecision != DatePrecision.NO_YEAR || at < 0) return MilestoneSentence(text, "", "")
        return MilestoneSentence(text.substring(0, at), BIRTHDAY, text.substring(at + BIRTHDAY.length))
    }

    private const val BIRTHDAY = "birthday"

    /**
     * A birthday without a year is a day that comes round, not a count, so its date is the hero
     * where a number would be: "31" over "December". Null for a moment with a year.
     */
    fun everyYearDate(moment: Moment): EveryYearDate? =
        if (moment.datePrecision != DatePrecision.NO_YEAR) null else EveryYearDate(moment.date.day.toString(), monthName(moment.date.month))

    /**
     * The small line under a birthday without a year: "Every year · next in 12 days", "Every
     * year · tomorrow", "Every year · today". Never a countdown of its own.
     */
    fun everyYearNext(daysUntil: Long): String = "Every year · ${nextTime(daysUntil)}"

    /** "next in 12 days", or just "tomorrow" or "today". */
    private fun nextTime(daysUntil: Long): String = if (daysUntil <= 1L) inTime(daysUntil) else "next ${inTime(daysUntil)}"

    /**
     * What a screen reader hears for a birthday without a year, on its tile and its card: "Mum’s
     * birthday, every year on 31 December, next in 12 days.", or "…, and it’s today."
     */
    fun everyYearSpoken(moment: Moment, daysUntil: Long): String {
        val next = if (daysUntil <= 1L) "and it’s ${inTime(daysUntil)}" else nextTime(daysUntil)
        return "${moment.title.trim()}, every year on ${date(moment)}, $next."
    }

    /**
     * When a day comes, with its weekday and year, as "Coming up" lists a birthday without a year:
     * "Thursday, 31 Dec 2026". The year keeps two rows of the same birthday from reading the same.
     */
    fun weekdayDate(date: LocalDate): String = "${dayName(date.dayOfWeek)}, ${shortDate(date)}"

    /** The next time a birthday without a year comes round, as its card says it: "Thursday, 31 December". */
    fun nextOn(date: LocalDate): String = "${dayName(date.dayOfWeek)}, ${date.day} ${monthName(date.month)}"

    /** "6 Dec 2026". */
    fun shortDate(date: LocalDate): String = "${date.day} ${monthName(date.month).take(3)} ${date.year}"

    /** "Wednesday 27 January 2027". */
    fun fullDate(date: LocalDate): String = "${dayName(date.dayOfWeek)} ${date.day} ${monthName(date.month)} ${date.year}"

    /**
     * A milestone's short name, as "Coming up", the celebration's "Next:" line and the reveal list
     * it: "10,000 days", "100 full moons", and a birthday's years as the birthday itself, "28th
     * birthday". Null for a milestone with no count (a birthday without a year).
     */
    fun milestoneName(moment: Moment, milestone: Milestone): String? {
        val value = milestone.value ?: return null
        return if (moment.kind == MomentKind.BIRTHDAY && milestone.unit == CountingUnit.YEARS) "${ordinal(value)} birthday" else count(milestone.unit, value)
    }

    /** "1st", "2nd", "3rd", "11th", "28th", "101st". */
    fun ordinal(value: Long): String {
        val suffix = when {
            value % 100 in 11..13 -> "th"
            value % 10 == 1L -> "st"
            value % 10 == 2L -> "nd"
            value % 10 == 3L -> "rd"
            else -> "th"
        }
        return number(value) + suffix
    }

    /** "1,000 days", "1 year", "100 full moons"; with [spellSmallNumbers], "six years". */
    fun count(unit: CountingUnit, value: Long, spellSmallNumbers: Boolean = false): String {
        val number = if (spellSmallNumbers && value in 1..9) SMALL_NUMBERS[value.toInt()] else number(value)
        val (one, many) = when (unit) {
            CountingUnit.DAYS -> "day" to "days"
            CountingUnit.WEEKS -> "week" to "weeks"
            CountingUnit.MONTHS -> "month" to "months"
            CountingUnit.YEARS -> "year" to "years"
            CountingUnit.FULL_MOONS -> "full moon" to "full moons"
        }
        return "$number ${if (value == 1L) one else many}"
    }

    /** A whole number with thousands separators: 10,000. */
    fun number(value: Long): String {
        val digits = kotlin.math.abs(value).toString()
        val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
        return if (value < 0) "-$grouped" else grouped
    }

    /** "11 March 2024". */
    fun date(date: LocalDate): String = "${date.day} ${monthName(date.month)} ${date.year}"

    /** "Saturday 12 December". */
    fun dayOfYear(date: LocalDate): String = "${dayName(date.dayOfWeek)} ${date.day} ${monthName(date.month)}"

    /**
     * A moment's name in the middle of a sentence ("including Nana, Sam's birthday and your first
     * marathon"): a remembrance by the person's name, the person's own titles in the second person.
     * The title's first letter is lowered only where it is surely just the start of a sentence: the
     * first word was turned ("My first marathon" → "your first marathon"), or the title starts with
     * an ordinary word ([ORDINARY_FIRST_WORDS]) written with only its first letter capital and
     * followed by a word in lower case ("Best mates" → "best mates", but "New York trip" stays).
     * Anything else keeps its capitals: one word ("Lisbon", "Graduation"), a name ("Miso came home",
     * "Sam’s birthday") or an unusual word ("NYC trip"). A capital left is better than a name lowered.
     */
    fun titleInSentence(moment: Moment): String {
        if (moment.kind == MomentKind.REMEMBRANCE) return rememberedName(moment)
        val title = moment.title.trim()
        val turned = ownWords(moment.owner, title)
        val first = title.substringBefore(' ')
        if (ownWords(moment.owner, first) != first) return turned.replaceFirstChar { it.lowercaseChar() }
        val second = title.substringAfter(' ', "").trimStart().firstOrNull()
        val lower = plainFirstWord(title) && second != null && second.isLowerCase() && first.lowercase() in ORDINARY_FIRST_WORDS
        return if (lower) turned.replaceFirstChar { it.lowercaseChar() } else turned
    }

    /**
     * A title after "since": as [titleInSentence], but a title that starts with something done
     * ([DONE_FIRST_WORDS]: "Went vegan", "Got my diploma") gets its subject, as a phrase does:
     * "since you went vegan", "since Sam got the keys", "since you got your diploma".
     */
    private fun titleAfterSince(moment: Moment): String {
        val title = moment.title.trim()
        val first = title.substringBefore(' ')
        if (moment.kind != MomentKind.REMEMBRANCE && plainFirstWord(title) && first.lowercase() in DONE_FIRST_WORDS) {
            return "${subject(moment.owner)} ${ownWords(moment.owner, title).replaceFirstChar { it.lowercaseChar() }}"
        }
        return titleInSentence(moment)
    }

    /** Two words or more, the first with only its first letter capital ("Went", not "NYC" or "iPhone"). */
    private fun plainFirstWord(title: String): Boolean {
        val first = title.substringBefore(' ')
        return ' ' in title && first.first().isUpperCase() && first.drop(1).all { it.isLowerCase() }
    }

    /**
     * Ordinary words a title can start with, so their capital may be only the start of the title
     * ([titleInSentence]). Some also begin names ("New York", "Big Ben", "Reading Festival"), so a
     * title is lowered only when the next word is in lower case. Deliberately short: a word missing
     * here just keeps its capital. English only: each language needs its own list when translation
     * starts, together with [DONE_FIRST_WORDS].
     */
    private val ORDINARY_FIRST_WORDS: Set<String> = setOf(
        // Articles, possessives and pointers.
        "a", "an", "the", "my", "our", "your", "his", "her", "their", "this",
        // Order and kind.
        "first", "last", "best", "new", "old", "big", "little", "daily", "early", "every",
        // What's going on.
        "learning", "reading", "cycling", "moving", "running", "writing", "playing", "living", "working",
        // Things a title often starts with.
        "office", "road", "pottery", "vegetable", "family", "school",
    )

    /**
     * Words for something done that a title can start with ("Went vegan", "Got the keys"). After
     * "since" such a title needs its subject ([titleAfterSince]). English only, as
     * [ORDINARY_FIRST_WORDS]. "Met", "Left" and "Made" are left out: they begin names ("Met Gala",
     * "Left Bank", "Made in Chelsea").
     */
    private val DONE_FIRST_WORDS: Set<String> = setOf(
        "got", "went", "moved", "started", "began", "quit", "passed", "won", "climbed", "launched",
        "planted", "adopted", "bought", "built", "finished", "joined", "opened", "learned",
        "learnt", "took", "signed", "ran", "became",
    )

    /**
     * The person's own words, turned from first to second person for their own and shared moments
     * ("ran my first marathon" → "ran your first marathon"). Someone else's moments are written about
     * them already, so they are left as they are.
     */
    fun ownWords(owner: Owner, phrase: String): String {
        val trimmed = phrase.trim()
        if (owner is Owner.Someone) return trimmed
        return FIRST_PERSON.replace(trimmed) { match ->
            val word = match.value
            val swapped = SECOND_PERSON.getValue(word.lowercase())
            // "I", "I'm" and so on are always capitalised, so their capital says nothing about the
            // start of a sentence; "My", "We" and "Our" are only capitalised at the start of one.
            if (word.first().isUpperCase() && word.first() != 'I') swapped.capitaliseFirst() else swapped
        }
    }

    private fun birthdayLine(moment: Moment, milestone: Milestone, spell: Boolean, past: Boolean): String {
        val owner = moment.owner
        val value = milestone.value
        if (moment.datePrecision == DatePrecision.NO_YEAR || value == null) {
            return if (owner is Owner.Someone) "${possessive(owner.name)} birthday" else "your birthday"
        }
        val verb = when {
            past -> "turned"
            owner is Owner.Someone -> "turns"
            else -> "turn"
        }
        val turns = "${subject(owner)} $verb"
        return if (milestone.unit == CountingUnit.YEARS) {
            "$turns ${if (spell && value in 1..9) SMALL_NUMBERS[value.toInt()] else number(value)}"
        } else {
            "$turns ${count(milestone.unit, value, spell)} old"
        }
    }

    private fun subject(owner: Owner): String = when (owner) {
        Owner.Mine -> "you"
        is Owner.Someone -> owner.name
        is Owner.Ours -> "you & ${owner.withName}"
    }

    /**
     * A remembrance before its first remembrance day, on its card: "Remembered since" /
     * "6 October 2026", with nothing after; read as "Remembered since 6 October 2026".
     */
    fun rememberedSince(moment: Moment): RevealSentence = RevealSentence("Remembered since", date(moment), "")

    /** A remembrance's tile before its first remembrance day, as a screen reader reads it: "Nana, remembered since 6 October 2026". */
    fun rememberedSinceTile(moment: Moment): String = "${rememberedName(moment)}, remembered since ${date(moment)}"

    /** The day and month a moment comes round on: "6 October". */
    fun dayMonth(moment: Moment): String = "${moment.date.day} ${monthName(moment.date.month)}"

    /** The name of the person a remembrance is for ("Nana"); never a pronoun. */
    fun rememberedName(moment: Moment): String =
        (moment.owner as? Owner.Someone)?.name ?: moment.title

    /** "Sam’s", "Nana’s"; "James’" for a name ending in s. Typographic apostrophe throughout. */
    fun possessive(name: String): String = if (name.endsWith("s")) "$name’" else "$name’s"

    private fun onDate(moment: Moment): String =
        if (moment.datePrecision == DatePrecision.MONTH) "in ${monthName(moment.date.month)} ${moment.date.year}" else "on ${date(moment.date)}"

    /** The moment's own date as precisely as it's known: "14 September 2025", "September 2025", or "2 August" without a year. */
    fun date(moment: Moment): String = when (moment.datePrecision) {
        DatePrecision.MONTH -> "${monthName(moment.date.month)} ${moment.date.year}"
        DatePrecision.NO_YEAR -> "${moment.date.day} ${monthName(moment.date.month)}"
        DatePrecision.DAY -> date(moment.date)
    }

    private fun monthName(month: Month): String = when (month) {
        Month.JANUARY -> "January"
        Month.FEBRUARY -> "February"
        Month.MARCH -> "March"
        Month.APRIL -> "April"
        Month.MAY -> "May"
        Month.JUNE -> "June"
        Month.JULY -> "July"
        Month.AUGUST -> "August"
        Month.SEPTEMBER -> "September"
        Month.OCTOBER -> "October"
        Month.NOVEMBER -> "November"
        Month.DECEMBER -> "December"
    }

    private fun dayName(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Monday"
        DayOfWeek.TUESDAY -> "Tuesday"
        DayOfWeek.WEDNESDAY -> "Wednesday"
        DayOfWeek.THURSDAY -> "Thursday"
        DayOfWeek.FRIDAY -> "Friday"
        DayOfWeek.SATURDAY -> "Saturday"
        DayOfWeek.SUNDAY -> "Sunday"
    }

    private fun String.capitaliseFirst(): String =
        if (isEmpty()) this else first().uppercaseChar() + substring(1)

    private val SMALL_NUMBERS = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine")

    private val SECOND_PERSON = mapOf(
        "i" to "you", "me" to "you", "my" to "your", "mine" to "yours", "myself" to "yourself",
        "we" to "you", "us" to "you", "our" to "your", "ours" to "yours", "ourselves" to "yourselves",
        "i'm" to "you're", "i've" to "you've", "i'd" to "you'd", "i'll" to "you'll",
        "we're" to "you're", "we've" to "you've", "we'd" to "you'd", "we'll" to "you'll",
        "i’m" to "you’re", "i’ve" to "you’ve", "we’re" to "you’re", "we’ve" to "you’ve",
    )

    private val FIRST_PERSON = Regex(
        "\\b(" + SECOND_PERSON.keys.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) } + ")\\b",
        RegexOption.IGNORE_CASE,
    )
}

/**
 * A sentence split around its number, as the reveal shows it: [lead] above, the big [number], then
 * [rest]. [lead] may be empty.
 */
data class RevealSentence(val lead: String, val number: String, val rest: String) {
    /** The three lines as one sentence, for screen readers. */
    val sentence: String get() = listOf(lead, number, rest).filter { it.isNotEmpty() }.joinToString(" ")
}

/** A birthday without a year's date as the hero shows it: [day] ("31") above [month] ("December"). */
data class EveryYearDate(val day: String, val month: String)

/**
 * A milestone's sentence split around its number: [before], the [number] to show larger or in the
 * moment's colour, then [after]. A birthday without a year has no count, so [number] is "birthday";
 * any other line with no count has an empty [number], and [before] holds the whole sentence.
 */
data class MilestoneSentence(val before: String, val number: String, val after: String) {
    /** The whole sentence, for screen readers and anywhere it's shown plainly. */
    val text: String get() = before + number + after
}
