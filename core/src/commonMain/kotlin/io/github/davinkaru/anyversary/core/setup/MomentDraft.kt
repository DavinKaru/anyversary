/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.setup

import io.github.davinkaru.anyversary.core.illustration.IllustrationCatalog
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.HeadsUpDefaults
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** The answer to "Whose moment is it?" while it's being set up. */
enum class OwnerChoice {
    /** "Mine", "I did". */
    MINE,

    /** "Someone else's", "Someone else". */
    SOMEONE,

    /** "Ours", "We did". */
    OURS,
}

/** Something the person still needs to fill in, or fix, before the moment can be added. */
enum class DraftProblem {
    /** Someone else's moment, or a remembrance, needs their name. */
    NEEDS_NAME,

    /** A shared moment needs the other person's name ("You and…"). */
    NEEDS_WITH_NAME,

    /** The sentence ("I started ___") is empty. */
    NEEDS_PHRASE,

    /** An anniversary needs "What are you celebrating?" answered. */
    NEEDS_OCCASION,

    /** A day, month or year is missing. */
    NEEDS_DATE,

    /** No such day, such as 31 April. */
    NO_SUCH_DATE,

    /** Anyversary counts up from days that have happened, never down to ones to come. */
    IN_THE_FUTURE,
}

/**
 * A moment while it's being added, step by step, in the person's own answers. [problems] says what
 * still needs answering; [toMoment] builds the moment once there are none.
 *
 * The date is kept as the three parts the person can fill in: [day] can be left out where a month
 * is enough (we count from the 1st). The year is always needed: every moment counts from a real
 * date. (The moments file and the engine still read year-less birthdays from older files.)
 */
data class MomentDraft(
    val kind: MomentKind,
    val owner: OwnerChoice? = ownerOptions(kind).firstOrNull(),
    /** Someone else's name, or the name of the person remembered. */
    val name: String = "",
    /** The other person in a shared moment: "You and Alex". */
    val withName: String = "",
    val occasion: AnniversaryOccasion? = null,
    /** The person's own words after the sentence's fixed start ("I started ___"). */
    val phrase: String = "",
    val day: Int? = null,
    val month: Int? = null,
    val year: Int? = null,
    val colour: MomentColour = kind.defaultColour,
    /** null until chosen: the default for the owner applies. */
    val headsUp: HeadsUp? = null,
    /** A remembrance's answer to "Would you like a quote on the day?". */
    val quotes: Boolean = false,
    val illustrationId: String? = kind.defaultIllustrationId,
    /** The heads-ups the person set as defaults, for [headsUpOrDefault]. */
    val headsUpDefaults: HeadsUpDefaults = HeadsUpDefaults(),
) {
    /** The owner this draft would be saved with. */
    val ownerChoice: OwnerChoice? get() = if (kind == MomentKind.REMEMBRANCE) OwnerChoice.SOMEONE else owner

    /** Whether a name for someone else (or the person remembered) is asked for. */
    val asksName: Boolean get() = ownerChoice == OwnerChoice.SOMEONE

    /** Whether the other person in a shared moment is asked for. */
    val asksWithName: Boolean get() = ownerChoice == OwnerChoice.OURS

    /** Whether the sentence field is shown. */
    val asksPhrase: Boolean
        get() = when (kind) {
            MomentKind.STARTED, MomentKind.ACHIEVED, MomentKind.OTHER -> true
            MomentKind.ANNIVERSARY -> occasion == AnniversaryOccasion.OTHER
            MomentKind.BIRTHDAY, MomentKind.REMEMBRANCE -> false
        }

    /** Whether the day can be left out ("Only know the month? We'll count from the 1st."). */
    val dayIsOptional: Boolean get() = kind in MONTH_IS_ENOUGH

    /** The heads-up this moment gets unless the person picks another. */
    val headsUpOrDefault: HeadsUp get() = headsUp ?: defaultHeadsUp(kind, ownerChoice, headsUpDefaults)

    /** What still needs answering on the "who, what, when" step, as of [today]. */
    fun problems(today: LocalDate): List<DraftProblem> = buildList {
        if (asksName && name.isBlank()) add(DraftProblem.NEEDS_NAME)
        if (asksWithName && withName.isBlank()) add(DraftProblem.NEEDS_WITH_NAME)
        if (kind == MomentKind.ANNIVERSARY && occasion == null) add(DraftProblem.NEEDS_OCCASION)
        if (asksPhrase && cleanPhrase().isEmpty()) add(DraftProblem.NEEDS_PHRASE)
        dateProblem(today)?.let { add(it) }
    }

    /** The date as it will be saved, or null if it isn't complete and real yet. */
    fun date(): LocalDate? {
        val m = month ?: return null
        val y = year ?: return null
        if (day == null && !dayIsOptional) return null
        return try {
            LocalDate(y, m, day ?: 1)
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    /** How much of the date the person gave. */
    val precision: DatePrecision
        get() = if (day == null && dayIsOptional) DatePrecision.MONTH else DatePrecision.DAY

    private fun dateProblem(today: LocalDate): DraftProblem? {
        if (month == null || year == null || (day == null && !dayIsOptional)) return DraftProblem.NEEDS_DATE
        val date = date() ?: return DraftProblem.NO_SUCH_DATE
        if (date > today) return DraftProblem.IN_THE_FUTURE
        return null
    }

    /** The moment, saved with [id]. Call only when [problems] is empty. */
    fun toMoment(id: MomentId, today: LocalDate): Moment {
        val problems = problems(today)
        require(problems.isEmpty()) { "The moment isn't ready: $problems" }
        val owner = when (ownerChoice) {
            OwnerChoice.SOMEONE -> Owner.Someone(name.trim())
            OwnerChoice.OURS -> Owner.Ours(withName.trim())
            OwnerChoice.MINE, null -> Owner.Mine
        }
        return Moment(
            id = id,
            title = title(),
            phrase = cleanPhrase().takeIf { asksPhrase && it.isNotEmpty() },
            date = date()!!,
            datePrecision = precision,
            kind = kind,
            owner = owner,
            colour = colour,
            illustrationId = if (kind == MomentKind.REMEMBRANCE) MomentKind.REMEMBRANCE.defaultIllustrationId else illustrationId,
            // No milestone choices of its own: it follows the app's defaults until changed.
            countingIn = null,
            headsUp = headsUpOrDefault,
            anniversaryOf = occasion.takeIf { kind == MomentKind.ANNIVERSARY },
            remembranceQuotes = kind == MomentKind.REMEMBRANCE && quotes,
        )
    }

    /**
     * The same answers for a moment of another [kind], as when the kind is changed in a moment's
     * settings: names, words and date carry over; the owner stays if the new kind offers it; the
     * occasion is kept only for an anniversary. Colour and illustration stay as chosen.
     */
    fun withKind(kind: MomentKind): MomentDraft {
        if (kind == this.kind) return this
        val owners = ownerOptions(kind)
        return copy(
            kind = kind,
            owner = ownerChoice?.takeIf { it in owners } ?: owners.firstOrNull(),
            occasion = occasion.takeIf { kind == MomentKind.ANNIVERSARY },
            quotes = quotes && kind == MomentKind.REMEMBRANCE,
        )
    }

    /**
     * [original] with these answers: its title, words, owner, kind and date from the draft, and
     * everything set elsewhere in its settings (colour, illustration, heads-up, milestone choices,
     * a remembrance's quotes) kept. The illustration falls back to the kind's own when the new kind can't have it
     * (a remembrance only has quiet ones). Call only when [problems] is empty.
     */
    fun applyTo(original: Moment, today: LocalDate): Moment {
        val answered = toMoment(original.id, today)
        val illustration = original.illustrationId?.let { id ->
            id.takeIf { IllustrationCatalog.allowedFor(kind).any { it.id == id } } ?: kind.defaultIllustrationId
        }
        return answered.copy(
            colour = original.colour,
            illustrationId = illustration,
            headsUp = original.headsUp,
            countingIn = original.countingIn,
            milestoneExtras = original.milestoneExtras,
            remembranceQuotes = kind == MomentKind.REMEMBRANCE && original.remembranceQuotes,
        )
    }

    /**
     * The moment's name on its card and tile, made from the answers (setup doesn't ask for one):
     * "My birthday", "Sam’s birthday", "Our wedding", "Learning the piano", "Nana".
     */
    fun title(): String {
        val who = name.trim()
        return when (kind) {
            MomentKind.BIRTHDAY -> if (ownerChoice == OwnerChoice.SOMEONE) "${MomentWording.possessive(who)} birthday" else "My birthday"
            MomentKind.ANNIVERSARY -> {
                val ours = ownerChoice != OwnerChoice.SOMEONE
                when (occasion) {
                    AnniversaryOccasion.WEDDING -> if (ours) "Our wedding" else "${MomentWording.possessive(who)} wedding"
                    AnniversaryOccasion.GETTING_TOGETHER -> if (ours) "Getting together" else "${MomentWording.possessive(who)} anniversary"
                    AnniversaryOccasion.ENGAGEMENT -> if (ours) "Our engagement" else "${MomentWording.possessive(who)} engagement"
                    AnniversaryOccasion.OTHER, null -> cleanPhrase().capitaliseFirst().ifEmpty { "Our anniversary" }
                }
            }
            MomentKind.REMEMBRANCE -> who
            MomentKind.STARTED, MomentKind.ACHIEVED, MomentKind.OTHER -> cleanPhrase().capitaliseFirst()
        }
    }

    /** The phrase without stray spaces or a closing full stop. */
    fun cleanPhrase(): String = phrase.trim().trimEnd('.', '!', ' ').replace(Regex("\\s+"), " ")

    /** What the illustration matcher reads: the person's own words, or the anniversary's occasion. */
    fun matchText(): String = when {
        asksPhrase -> cleanPhrase()
        kind == MomentKind.ANNIVERSARY -> when (occasion) {
            AnniversaryOccasion.WEDDING -> "wedding"
            AnniversaryOccasion.GETTING_TOGETHER -> "together"
            AnniversaryOccasion.ENGAGEMENT -> "engagement"
            else -> ""
        }
        else -> ""
    }

    companion object {
        /**
         * A saved moment as answers, for changing it in its settings. A birthday saved without a year
         * (older files) comes back with the year left blank, to be filled in.
         */
        fun from(moment: Moment): MomentDraft {
            val owner = moment.owner
            return MomentDraft(
                kind = moment.kind,
                owner = when (owner) {
                    Owner.Mine -> OwnerChoice.MINE
                    is Owner.Someone -> OwnerChoice.SOMEONE
                    is Owner.Ours -> OwnerChoice.OURS
                },
                name = (owner as? Owner.Someone)?.name.orEmpty(),
                withName = (owner as? Owner.Ours)?.withName.orEmpty(),
                occasion = moment.anniversaryOf,
                phrase = moment.phrase.orEmpty(),
                day = moment.date.day.takeIf { moment.datePrecision != DatePrecision.MONTH },
                month = moment.date.month.number,
                year = moment.date.year.takeIf { moment.datePrecision != DatePrecision.NO_YEAR },
                colour = moment.colour,
                headsUp = moment.headsUp,
                quotes = moment.remembranceQuotes,
                illustrationId = moment.illustrationId,
            )
        }

        /** The kinds where a month is enough. Birthdays and remembrance days are about one day. */
        private val MONTH_IS_ENOUGH = setOf(MomentKind.STARTED, MomentKind.ACHIEVED, MomentKind.OTHER, MomentKind.ANNIVERSARY)

        /** The answers to "Whose … is it?" for each kind, in the order they're shown. A remembrance asks none. */
        fun ownerOptions(kind: MomentKind): List<OwnerChoice> = when (kind) {
            MomentKind.BIRTHDAY -> listOf(OwnerChoice.MINE, OwnerChoice.SOMEONE)
            MomentKind.ANNIVERSARY -> listOf(OwnerChoice.OURS, OwnerChoice.SOMEONE)
            MomentKind.STARTED, MomentKind.ACHIEVED, MomentKind.OTHER -> listOf(OwnerChoice.MINE, OwnerChoice.SOMEONE, OwnerChoice.OURS)
            MomentKind.REMEMBRANCE -> emptyList()
        }

        /**
         * The heads-up a new moment starts with, from the person's [defaults] (at first: your own →
         * none; someone else's or shared → a week before). A remembrance → none, always quiet.
         */
        fun defaultHeadsUp(kind: MomentKind, owner: OwnerChoice?, defaults: HeadsUpDefaults = HeadsUpDefaults()): HeadsUp = when {
            kind == MomentKind.REMEMBRANCE -> HeadsUp.NONE
            owner == OwnerChoice.SOMEONE -> defaults.someone
            owner == OwnerChoice.OURS -> defaults.ours
            else -> defaults.mine
        }

        private fun String.capitaliseFirst(): String = if (isEmpty()) this else first().uppercaseChar() + substring(1)
    }
}
