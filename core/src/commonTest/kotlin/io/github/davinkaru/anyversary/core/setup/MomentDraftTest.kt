/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.setup

import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MomentDraftTest {
    private val today = LocalDate(2026, 12, 6)
    private val id = MomentId("new")

    @Test
    fun aStartedMomentFromTheSentence() {
        val draft = MomentDraft(MomentKind.STARTED, phrase = "  learning the piano. ", day = 14, month = 9, year = 2025, illustrationId = "keys")
        assertEquals(emptyList(), draft.problems(today))
        val moment = draft.toMoment(id, today)
        assertEquals("Learning the piano", moment.title)
        assertEquals("learning the piano", moment.phrase)
        assertEquals(Owner.Mine, moment.owner)
        assertEquals(LocalDate(2025, 9, 14), moment.date)
        assertEquals(MomentColour.AMBER, moment.colour)
        assertEquals("keys", moment.illustrationId)
        assertEquals(setOf(CountingUnit.DAYS, CountingUnit.YEARS), moment.countingIn)
        assertEquals(HeadsUp.NONE, moment.headsUp)
    }

    @Test
    fun whatStillNeedsAnswering() {
        assertEquals(
            listOf(DraftProblem.NEEDS_PHRASE, DraftProblem.NEEDS_DATE),
            MomentDraft(MomentKind.STARTED).problems(today),
        )
        assertEquals(
            listOf(DraftProblem.NEEDS_NAME, DraftProblem.NEEDS_DATE),
            MomentDraft(MomentKind.BIRTHDAY, owner = OwnerChoice.SOMEONE).problems(today),
        )
        assertEquals(
            listOf(DraftProblem.NEEDS_WITH_NAME, DraftProblem.NEEDS_OCCASION, DraftProblem.NEEDS_DATE),
            MomentDraft(MomentKind.ANNIVERSARY).problems(today),
        )
        assertEquals(listOf(DraftProblem.NEEDS_NAME, DraftProblem.NEEDS_DATE), MomentDraft(MomentKind.REMEMBRANCE).problems(today))
    }

    @Test
    fun datesMustBeRealAndHappened() {
        val started = MomentDraft(MomentKind.STARTED, phrase = "running")
        assertEquals(listOf(DraftProblem.NO_SUCH_DATE), started.copy(day = 31, month = 4, year = 2024).problems(today))
        assertEquals(listOf(DraftProblem.IN_THE_FUTURE), started.copy(day = 7, month = 12, year = 2026).problems(today))
        assertEquals(emptyList(), started.copy(day = 6, month = 12, year = 2026).problems(today))
        assertEquals(listOf(DraftProblem.NEEDS_DATE), started.copy(day = 6, month = 12).problems(today))
    }

    @Test
    fun aMonthIsEnoughExceptForBirthdaysAndRemembrance() {
        val started = MomentDraft(MomentKind.STARTED, phrase = "running", month = 3, year = 2024).toMoment(id, today)
        assertEquals(DatePrecision.MONTH, started.datePrecision)
        assertEquals(LocalDate(2024, 3, 1), started.date)
        assertEquals(listOf(DraftProblem.NEEDS_DATE), MomentDraft(MomentKind.REMEMBRANCE, name = "Nana", month = 3, year = 2015).problems(today))
        assertEquals(listOf(DraftProblem.NEEDS_DATE), MomentDraft(MomentKind.BIRTHDAY, month = 3, year = 1999).problems(today))
    }

    @Test
    fun everyMomentNeedsAYear() {
        val sams = MomentDraft(MomentKind.BIRTHDAY, owner = OwnerChoice.SOMEONE, name = "Sam", day = 29, month = 2)
        assertEquals(listOf(DraftProblem.NEEDS_DATE), sams.problems(today))
        val moment = sams.copy(year = 2000).toMoment(id, today)
        assertEquals(DatePrecision.DAY, moment.datePrecision)
        assertEquals(LocalDate(2000, 2, 29), moment.date)
        assertEquals("Sam’s birthday", moment.title)
        assertEquals(HeadsUp.WEEK_BEFORE, moment.headsUp)
    }

    @Test
    fun titlesFromTheAnswers() {
        assertEquals("My birthday", MomentDraft(MomentKind.BIRTHDAY).title())
        assertEquals("Our wedding", MomentDraft(MomentKind.ANNIVERSARY, occasion = AnniversaryOccasion.WEDDING).title())
        assertEquals("James’ wedding", MomentDraft(MomentKind.ANNIVERSARY, owner = OwnerChoice.SOMEONE, name = "James", occasion = AnniversaryOccasion.WEDDING).title())
        assertEquals("Nana", MomentDraft(MomentKind.REMEMBRANCE, name = " Nana ").title())
        assertEquals("Got the keys to our first home", MomentDraft(MomentKind.OTHER, phrase = "got the keys to our first home").title())
    }

    @Test
    fun ownersAndHeadsUps() {
        val ours = MomentDraft(MomentKind.STARTED, owner = OwnerChoice.OURS, withName = "Alex", phrase = "running", day = 1, month = 1, year = 2020)
            .toMoment(id, today)
        assertEquals(Owner.Ours("Alex"), ours.owner)
        assertEquals(HeadsUp.WEEK_BEFORE, ours.headsUp)
        val nana = MomentDraft(MomentKind.REMEMBRANCE, name = "Nana", day = 6, month = 12, year = 2015, quotes = true).toMoment(id, today)
        assertEquals(Owner.Someone("Nana"), nana.owner)
        assertEquals(HeadsUp.NONE, nana.headsUp)
        assertTrue(nana.remembranceQuotes)
        assertEquals("sprig", nana.illustrationId)
        val chosen = MomentDraft(MomentKind.BIRTHDAY, day = 1, month = 1, year = 1990, headsUp = HeadsUp.DAY_BEFORE).toMoment(id, today)
        assertEquals(HeadsUp.DAY_BEFORE, chosen.headsUp)
    }

    @Test
    fun theOwnerQuestionPerKind() {
        assertEquals(listOf(OwnerChoice.MINE, OwnerChoice.SOMEONE), MomentDraft.ownerOptions(MomentKind.BIRTHDAY))
        assertEquals(listOf(OwnerChoice.OURS, OwnerChoice.SOMEONE), MomentDraft.ownerOptions(MomentKind.ANNIVERSARY))
        assertEquals(emptyList(), MomentDraft.ownerOptions(MomentKind.REMEMBRANCE))
        assertEquals(OwnerChoice.OURS, MomentDraft(MomentKind.ANNIVERSARY).owner)
    }

    // The reveal sentences in the screen designs.

    @Test
    fun revealSentences() {
        fun reveal(draft: MomentDraft, days: Long) = MomentWording.reveal(draft.toMoment(id, today), days)
        assertEquals(
            "It’s been 448 days since you started learning the piano.",
            reveal(MomentDraft(MomentKind.STARTED, phrase = "learning the piano", day = 14, month = 9, year = 2025), 448).sentence,
        )
        assertEquals("Sam is 9,988 days old.", reveal(MomentDraft(MomentKind.BIRTHDAY, owner = OwnerChoice.SOMEONE, name = "Sam", day = 2, month = 8, year = 1999), 9_988).sentence)
        assertEquals(
            "You and Alex have been married for 2,185 days and counting.",
            reveal(MomentDraft(MomentKind.ANNIVERSARY, withName = "Alex", occasion = AnniversaryOccasion.WEDDING, day = 12, month = 12, year = 2020), 2_185).sentence,
        )
        assertEquals(
            "It’s been 312 days since you ran your first marathon.",
            reveal(MomentDraft(MomentKind.ACHIEVED, phrase = "ran my first marathon", day = 1, month = 1, year = 2026), 312).sentence,
        )
        assertEquals(
            "It’s been 2,900 days since you & Alex got the keys to your first home.",
            reveal(MomentDraft(MomentKind.OTHER, owner = OwnerChoice.OURS, withName = "Alex", phrase = "got the keys to our first home", day = 1, month = 1, year = 2019), 2_900).sentence,
        )
        val nana = reveal(MomentDraft(MomentKind.REMEMBRANCE, name = "Nana", day = 6, month = 12, year = 2015), 4_018)
        assertEquals("Remembering Nana", nana.lead)
        assertEquals("4,018 days", nana.number)
        assertEquals("since 6 December 2015.", nana.rest)
    }

    @Test
    fun howFarAhead() {
        assertEquals("tomorrow", MomentWording.inTime(1))
        assertEquals("in 12 days", MomentWording.inTime(12))
        assertEquals("in 7 weeks", MomentWording.inTime(52))
        assertEquals("in 3 months", MomentWording.inTime(95))
        assertEquals("in 2 years", MomentWording.inTime(800))
        assertEquals("Wednesday 27 January 2027", MomentWording.fullDate(LocalDate(2027, 1, 27)))
    }
}
