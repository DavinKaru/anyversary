/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.reminder

import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.milestone.MilestoneSize
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MomentWordingTest {

    private fun moment(
        kind: MomentKind,
        owner: Owner = Owner.Mine,
        phrase: String? = null,
        title: String = "A moment",
        date: LocalDate = LocalDate(2024, 3, 11),
        precision: DatePrecision = DatePrecision.DAY,
        occasion: AnniversaryOccasion? = null,
    ) = Moment(
        id = MomentId("m"),
        title = title,
        phrase = phrase,
        date = date,
        datePrecision = precision,
        kind = kind,
        owner = owner,
        countingIn = setOf(CountingUnit.DAYS, CountingUnit.YEARS),
        headsUp = HeadsUp.NONE,
        anniversaryOf = occasion,
    )

    private fun line(moment: Moment, unit: CountingUnit, value: Long?, spell: Boolean = false) =
        MomentWording.milestoneLine(moment, Milestone(moment, moment.date, unit, value, MilestoneSize.BIG), spell)

    private fun timeline(moment: Moment, unit: CountingUnit, value: Long?, past: Boolean = false) =
        MomentWording.timelineLine(moment, Milestone(moment, moment.date, unit, value, MilestoneSize.BIG), past)

    @Test
    fun `a birthday's years read as the birthday - other milestones as their count`() {
        val birthday = moment(MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"))
        assertEquals("28th birthday", MomentWording.milestoneName(birthday, Milestone(birthday, birthday.date, CountingUnit.YEARS, 28, MilestoneSize.BIG)))
        assertEquals("10,000 days", MomentWording.milestoneName(birthday, Milestone(birthday, birthday.date, CountingUnit.DAYS, 10_000, MilestoneSize.BIG)))
        val running = moment(MomentKind.STARTED, phrase = "running")
        assertEquals("3 years", MomentWording.milestoneName(running, Milestone(running, running.date, CountingUnit.YEARS, 3, MilestoneSize.BIG)))
        assertEquals(listOf("1st", "2nd", "3rd", "4th", "11th", "12th", "13th", "21st", "22nd", "101st", "111th"), listOf(1L, 2, 3, 4, 11, 12, 13, 21, 22, 101, 111).map { MomentWording.ordinal(it) })
    }

    @Test
    fun `a share card refers back to its moment in the first person`() {
        assertEquals("since I started running", MomentWording.sinceInFirstPerson(moment(MomentKind.STARTED, phrase = "running")))
        assertEquals("since I was born", MomentWording.sinceInFirstPerson(moment(MomentKind.BIRTHDAY)))
        assertEquals("since Sam was born", MomentWording.sinceInFirstPerson(moment(MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"))))
        assertEquals(
            "since we got married",
            MomentWording.sinceInFirstPerson(moment(MomentKind.ANNIVERSARY, owner = Owner.Ours("Alex"), occasion = AnniversaryOccasion.WEDDING)),
        )
        assertEquals("since I ran my first marathon", MomentWording.sinceInFirstPerson(moment(MomentKind.ACHIEVED, phrase = "ran my first marathon")))
        assertEquals("since then", MomentWording.sinceInFirstPerson(moment(MomentKind.OTHER)))
    }

    @Test
    fun `timeline lines split around the number`() {
        val married = moment(MomentKind.ANNIVERSARY, occasion = AnniversaryOccasion.WEDDING)
        assertEquals(MilestoneSentence("", "6 years", " married"), timeline(married, CountingUnit.YEARS, 6))
        val sam = moment(MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"), date = LocalDate(1999, 8, 2))
        assertEquals(MilestoneSentence("Sam turns ", "10,000 days", " old"), timeline(sam, CountingUnit.DAYS, 10_000))
        assertEquals(MilestoneSentence("Sam turns ", "27", ""), timeline(sam, CountingUnit.YEARS, 27))
        val running = moment(MomentKind.STARTED, phrase = "running")
        assertEquals("1,000 days of running", timeline(running, CountingUnit.DAYS, 1_000).text)
    }

    @Test
    fun `past birthdays on the timeline are in the past tense`() {
        val sam = moment(MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"), date = LocalDate(1999, 8, 2))
        assertEquals("Sam turned 27", timeline(sam, CountingUnit.YEARS, 27, past = true).text)
        assertEquals("You turned 30", timeline(moment(MomentKind.BIRTHDAY), CountingUnit.YEARS, 30, past = true).text)
        // Notifications keep the present tense.
        assertEquals("Sam turns 27", line(sam, CountingUnit.YEARS, 27))
    }

    @Test
    fun `the timeline says remembering for a remembrance`() {
        val nana = moment(MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana"), title = "Nana")
        assertEquals(MilestoneSentence("", "11 years", " remembering Nana"), timeline(nana, CountingUnit.YEARS, 11))
    }

    @Test
    fun `a birthday without a year picks out the birthday as a count would be`() {
        val sam = moment(MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"), date = LocalDate(2000, 8, 2), precision = DatePrecision.NO_YEAR)
        assertEquals(MilestoneSentence("Sam’s ", "birthday", ""), timeline(sam, CountingUnit.YEARS, null))
        val mine = moment(MomentKind.BIRTHDAY, date = LocalDate(2000, 8, 2), precision = DatePrecision.NO_YEAR)
        assertEquals(MilestoneSentence("Your ", "birthday", ""), timeline(mine, CountingUnit.YEARS, null))
        // The whole sentence reads as before, wherever it's shown plainly.
        assertEquals("Sam’s birthday", timeline(sam, CountingUnit.YEARS, null).text)
    }

    @Test
    fun `a line with no count otherwise has no number to pick out`() {
        val started = moment(MomentKind.STARTED, title = "Running")
        assertEquals("", timeline(started, CountingUnit.YEARS, null).number)
    }

    @Test
    fun `a birthday without a year shows its date as the hero - never a countdown`() {
        val mum = moment(
            MomentKind.BIRTHDAY,
            owner = Owner.Someone("Mum"),
            title = "Mum’s birthday",
            date = LocalDate(2000, 12, 31),
            precision = DatePrecision.NO_YEAR,
        )
        assertEquals(EveryYearDate("31", "December"), MomentWording.everyYearDate(mum))
        assertNull(MomentWording.everyYearDate(moment(MomentKind.BIRTHDAY)))
        assertEquals("Every year · next in 12 days", MomentWording.everyYearNext(12))
        assertEquals("Every year · next in 7 weeks", MomentWording.everyYearNext(49))
        assertEquals("Every year · tomorrow", MomentWording.everyYearNext(1))
        assertEquals("Every year · today", MomentWording.everyYearNext(0))
        assertEquals("Mum’s birthday, every year on 31 December, next in 12 days.", MomentWording.everyYearSpoken(mum, 12))
        assertEquals("Mum’s birthday, every year on 31 December, and it’s today.", MomentWording.everyYearSpoken(mum, 0))
    }

    @Test
    fun `coming up days carry their weekday and year - so two of one birthday never read the same`() {
        assertEquals("Thursday, 31 Dec 2026", MomentWording.weekdayDate(LocalDate(2026, 12, 31)))
        assertEquals("Friday, 31 Dec 2027", MomentWording.weekdayDate(LocalDate(2027, 12, 31)))
        assertEquals("Thursday, 31 December", MomentWording.nextOn(LocalDate(2026, 12, 31)))
    }

    @Test
    fun `how long ago - and the short dates`() {
        assertEquals("today", MomentWording.ago(0))
        assertEquals("yesterday", MomentWording.ago(1))
        assertEquals("5 days ago", MomentWording.ago(5))
        assertEquals("3 weeks ago", MomentWording.ago(21))
        assertEquals("6 weeks ago", MomentWording.ago(45))
        assertEquals("2 months ago", MomentWording.ago(70))
        assertEquals("5 months ago", MomentWording.ago(150))
        assertEquals("3 years ago", MomentWording.ago(1_100))
        // Months up to 11, then years.
        assertEquals("11 months ago", MomentWording.ago(345))
        assertEquals("1 year ago", MomentWording.ago(360))
        assertEquals("1 year ago", MomentWording.ago(400))
        assertEquals("1 year ago", MomentWording.ago(729))
        assertEquals("2 years ago", MomentWording.ago(730))
        assertEquals("in 11 months", MomentWording.inTime(345))
        assertEquals("in 1 year", MomentWording.inTime(360))
        assertEquals("in 1 year", MomentWording.inTime(500))
        assertEquals("in 2 years", MomentWording.inTime(800))
        assertEquals("6 Dec 2026", MomentWording.shortDate(LocalDate(2026, 12, 6)))
        assertEquals("Sun 6 Dec", MomentWording.headerDate(LocalDate(2026, 12, 6)))
    }

    @Test
    fun `started - the docs example`() {
        val running = moment(MomentKind.STARTED, phrase = "running")
        assertEquals("1,000 days of running", line(running, CountingUnit.DAYS, 1000))
        assertEquals("You started on 11 March 2024", MomentWording.whenItHappened(running))
    }

    @Test
    fun `someone else's start is named inside the sentence - not guessed`() {
        val sam = moment(MomentKind.STARTED, owner = Owner.Someone("Sam"), phrase = "learning to swim")
        assertEquals("100 days since Sam started learning to swim", line(sam, CountingUnit.DAYS, 100))
        assertEquals("Sam started on 11 March 2024", MomentWording.whenItHappened(sam))
    }

    @Test
    fun `birthdays turn an age or a count`() {
        val sam = moment(MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"), date = LocalDate(1999, 8, 2))
        assertEquals("Sam turns 10,000 days old", line(sam, CountingUnit.DAYS, 10_000))
        assertEquals("Sam turns 27", line(sam, CountingUnit.YEARS, 27))
        assertEquals("Sam was born on 2 August 1999", MomentWording.whenItHappened(sam))

        val mine = moment(MomentKind.BIRTHDAY, date = LocalDate(1996, 8, 2))
        assertEquals("You turn 30", line(mine, CountingUnit.YEARS, 30))
        assertEquals("You were born on 2 August 1996", MomentWording.whenItHappened(mine))
    }

    @Test
    fun `a birthday without a year has no age`() {
        val sam = moment(MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"), date = LocalDate(2000, 8, 2), precision = DatePrecision.NO_YEAR)
        assertEquals("Sam’s birthday", line(sam, CountingUnit.YEARS, null))
        assertNull(MomentWording.whenItHappened(sam))
        val mine = moment(MomentKind.BIRTHDAY, date = LocalDate(2000, 8, 2), precision = DatePrecision.NO_YEAR)
        assertEquals("Your birthday", line(mine, CountingUnit.YEARS, null))
    }

    @Test
    fun `anniversaries follow the occasion`() {
        val wedding = moment(MomentKind.ANNIVERSARY, owner = Owner.Ours("Alex"), occasion = AnniversaryOccasion.WEDDING, date = LocalDate(2020, 12, 12))
        assertEquals("6 years married", line(wedding, CountingUnit.YEARS, 6))
        assertEquals("You & Alex got married on 12 December 2020", MomentWording.whenItHappened(wedding))
        assertEquals("Six years married", line(wedding, CountingUnit.YEARS, 6, spell = true))

        val together = wedding.copy(anniversaryOf = AnniversaryOccasion.GETTING_TOGETHER)
        assertEquals("10 years together", line(together, CountingUnit.YEARS, 10))

        val parents = moment(MomentKind.ANNIVERSARY, owner = Owner.Someone("Mum and Dad"), occasion = AnniversaryOccasion.WEDDING)
        assertEquals("30 years since Mum and Dad got married", line(parents, CountingUnit.YEARS, 30))
        assertEquals("5 years since Mum and Dad got together", line(parents.copy(anniversaryOf = AnniversaryOccasion.GETTING_TOGETHER), CountingUnit.YEARS, 5))
        assertEquals("1 year since Mum and Dad got engaged", line(parents.copy(anniversaryOf = AnniversaryOccasion.ENGAGEMENT), CountingUnit.YEARS, 1))
    }

    @Test
    fun `no line puts a name in front as a prefix`() {
        val sam = Owner.Someone("Sam")
        val lines = listOf(
            line(moment(MomentKind.STARTED, owner = sam, phrase = "running"), CountingUnit.DAYS, 1000),
            line(moment(MomentKind.ACHIEVED, owner = sam, phrase = "graduated"), CountingUnit.YEARS, 5),
            line(moment(MomentKind.OTHER, owner = sam, phrase = "moved to Perth"), CountingUnit.YEARS, 3),
            line(moment(MomentKind.ANNIVERSARY, owner = sam, occasion = AnniversaryOccasion.WEDDING), CountingUnit.YEARS, 6),
            line(moment(MomentKind.BIRTHDAY, owner = sam), CountingUnit.YEARS, 27),
        )
        lines.forEach { assertTrue(":" !in it, it) }
    }

    @Test
    fun `mid-sentence lines start in lower case unless they start with a name`() {
        val birthday = moment(MomentKind.BIRTHDAY, date = LocalDate(2019, 8, 2))
        val milestone = Milestone(birthday, birthday.date, CountingUnit.YEARS, 7, MilestoneSize.BIG)
        assertEquals("you turn seven", MomentWording.milestoneLineMidSentence(birthday, milestone, spellSmallNumbers = true))
        val sam = birthday.copy(owner = Owner.Someone("Sam"))
        assertEquals("Sam turns seven", MomentWording.milestoneLineMidSentence(sam, milestone.copy(moment = sam), spellSmallNumbers = true))
    }

    @Test
    fun `possessives use a typographic apostrophe`() {
        assertEquals("Nana’s", MomentWording.possessive("Nana"))
        assertEquals("James’", MomentWording.possessive("James"))
    }

    @Test
    fun `first person turns into second person for your own and shared moments`() {
        val marathon = moment(MomentKind.ACHIEVED, phrase = "ran my first marathon", date = LocalDate(2026, 2, 3))
        assertEquals("1 year since you ran your first marathon", line(marathon, CountingUnit.YEARS, 1))
        assertEquals("You ran your first marathon on 3 February 2026", MomentWording.whenItHappened(marathon))

        // The setup reveal's wording: "since you & Alex got the keys to your first home".
        val keys = moment(MomentKind.OTHER, owner = Owner.Ours("Alex"), phrase = "got the keys to our first home")
        assertEquals("2,900 days since you & Alex got the keys to your first home", line(keys, CountingUnit.DAYS, 2900))

        assertEquals("You moved into your first home and you're happy", MomentWording.ownWords(Owner.Mine, "We moved into our first home and I'm happy"))
        assertEquals("moved into their first home", MomentWording.ownWords(Owner.Someone("Sam"), "moved into their first home"))
    }

    @Test
    fun `a moment's name reads naturally mid-sentence`() {
        assertEquals("your first marathon", MomentWording.titleInSentence(moment(MomentKind.ACHIEVED, title = "My first marathon")))
        assertEquals("Sam’s birthday", MomentWording.titleInSentence(moment(MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"), title = "Sam’s birthday")))
        assertEquals("your wedding", MomentWording.titleInSentence(moment(MomentKind.ANNIVERSARY, owner = Owner.Ours("Alex"), title = "Our wedding")))
        assertEquals("Running", MomentWording.titleInSentence(moment(MomentKind.STARTED, title = "Running")))
        assertEquals("Nana", MomentWording.titleInSentence(moment(MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana"), title = "Remembering Nana")))
    }

    @Test
    fun `remembrance is quiet and uses the name`() {
        val nana = moment(MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana"), title = "Remembering Nana", date = LocalDate(2015, 12, 6))
        assertEquals("11 years since Nana", line(nana, CountingUnit.YEARS, 11))
        assertEquals("Nana", MomentWording.rememberedName(nana))
    }

    @Test
    fun `month-only dates say the month`() {
        val started = moment(MomentKind.STARTED, phrase = "running", date = LocalDate(2024, 3, 1), precision = DatePrecision.MONTH)
        assertEquals("You started in March 2024", MomentWording.whenItHappened(started))
    }

    @Test
    fun `numbers - units and dates`() {
        assertEquals("10,000", MomentWording.number(10_000))
        assertEquals("999", MomentWording.number(999))
        assertEquals("1,234,567", MomentWording.number(1_234_567))
        assertEquals("1 full moon", MomentWording.count(CountingUnit.FULL_MOONS, 1))
        assertEquals("100 full moons", MomentWording.count(CountingUnit.FULL_MOONS, 100))
        assertEquals("six years", MomentWording.count(CountingUnit.YEARS, 6, spellSmallNumbers = true))
        assertEquals("10 years", MomentWording.count(CountingUnit.YEARS, 10, spellSmallNumbers = true))
        assertEquals("11 March 2024", MomentWording.date(LocalDate(2024, 3, 11)))
        assertEquals("Saturday 12 December", MomentWording.dayOfYear(LocalDate(2026, 12, 12)))
    }

    @Test
    fun `milestone hints say when - soon in days or weeks and later by year`() {
        val today = LocalDate(2026, 12, 6)
        assertEquals("in 12 days", MomentWording.soonOrYear(today, LocalDate(2026, 12, 18)))
        assertEquals("in 2028", MomentWording.soonOrYear(today, LocalDate(2028, 3, 1)))
        assertEquals("Dec 2026", MomentWording.monthYear(LocalDate(2026, 12, 18)))
    }

    // Issue #30: a title mid-sentence reads naturally, and names keep their capitals. The titles
    // are from the test moments file, with the owners they have there, plus names that start with
    // an ordinary word.

    private fun mid(title: String, owner: Owner = Owner.Mine, kind: MomentKind = MomentKind.OTHER) =
        MomentWording.titleInSentence(moment(kind, owner = owner, title = title))

    @Test
    fun `an ordinary first word loses its capital mid-sentence`() {
        val lowered = listOf(
            "First love letter", "Best mates", "Moving day", "First steps", "New job", "First gym session",
            "Cycling to work", "Learning to swim", "Daily yoga", "Early mornings", "Learning the piano",
            "Learning guitar", "Reading every day", "Pottery class", "First video game", "Vegetable garden",
            "Road trip", "First camping trip", "Best in show", "A very good day", "Office party",
        )
        for (title in lowered) assertEquals(title.replaceFirstChar { it.lowercaseChar() }, mid(title), title)
    }

    @Test
    fun `names keep their capitals mid-sentence`() {
        val kept = listOf(
            "Miso came home", "Rufus came home", "Bubbles the goldfish", "Around the world",
            // An ordinary word that begins a name: the next word's capital gives it away.
            "New York trip", "New Year’s Eve", "Big Ben", "Little Women", "Reading Festival", "Early Learning Centre",
            "Met Gala", "Left Bank",
        )
        for (title in kept) assertEquals(title, mid(title), title)
        assertEquals("Leo was born", mid("Leo was born", Owner.Someone("Leo"), MomentKind.BIRTHDAY))
        assertEquals("Sam's birthday", mid("Sam's birthday", Owner.Someone("Sam"), MomentKind.BIRTHDAY))
        assertEquals("Ava's first birthday", mid("Ava's first birthday", Owner.Someone("Ava"), MomentKind.BIRTHDAY))
    }

    @Test
    fun `a single word or an unusual capital is left as typed`() {
        for (title in listOf("Lisbon", "Graduation", "Retirement", "Photography", "Journalling", "Together", "NYC trip", "FIRST day")) {
            assertEquals(title, mid(title), title)
        }
    }

    @Test
    fun `your own words are still turned as before`() {
        assertEquals("your first toast", mid("Our first toast", Owner.Ours("Alex"), MomentKind.ANNIVERSARY))
        assertEquals("your first marathon", mid("My first marathon", kind = MomentKind.ACHIEVED))
        // ownWords already turned every first-person word in a title, before this change too.
        assertEquals("Passed your driving test", mid("Passed my driving test", kind = MomentKind.ACHIEVED))
    }

    @Test
    fun `after since a title that starts with something done gets its subject`() {
        fun since(title: String, owner: Owner = Owner.Mine, kind: MomentKind = MomentKind.OTHER) =
            line(moment(kind, owner = owner, title = title), CountingUnit.DAYS, 50)
        assertEquals("50 days since you went vegan", since("Went vegan", kind = MomentKind.STARTED))
        assertEquals("50 days since you got the keys", since("Got the keys"))
        assertEquals("50 days since you got your diploma", since("Got my diploma", kind = MomentKind.ACHIEVED))
        assertEquals("50 days since you passed your driving test", since("Passed my driving test", kind = MomentKind.ACHIEVED))
        assertEquals("50 days since you adopted Biscuit", since("Adopted Biscuit"))
        assertEquals("50 days since you climbed Kilimanjaro", since("Climbed Kilimanjaro", kind = MomentKind.ACHIEVED))
        assertEquals("50 days since you started running", since("Started running", kind = MomentKind.STARTED))
        assertEquals("50 days since Sam got the keys", since("Got the keys", Owner.Someone("Sam")))
        assertEquals("50 days since you & Alex got the keys", since("Got the keys", Owner.Ours("Alex"), MomentKind.ANNIVERSARY))
        // In a list of names it keeps its capital: "including Went vegan" is no worse than before.
        assertEquals("Went vegan", mid("Went vegan"))
    }

    @Test
    fun `the sentences use the title as it reads mid-sentence`() {
        val toast = moment(MomentKind.ANNIVERSARY, owner = Owner.Ours("Alex"), title = "Our first toast")
        assertEquals("2,000 days since your first toast", line(toast, CountingUnit.DAYS, 2_000))
        val letter = moment(MomentKind.ANNIVERSARY, owner = Owner.Ours("Alex"), title = "First love letter")
        assertEquals("10,000 days since first love letter", line(letter, CountingUnit.DAYS, 10_000))
        val vegan = moment(MomentKind.STARTED, title = "Went vegan")
        assertEquals("It’s been 50 days since you went vegan.", MomentWording.reveal(vegan, 50).sentence)
        assertEquals("It’s been 50 days since you went vegan", MomentWording.card(vegan, CountingUnit.DAYS, 50).sentence)
        val lisbon = moment(MomentKind.OTHER, title = "Lisbon")
        assertEquals("1,000 days since Lisbon", line(lisbon, CountingUnit.DAYS, 1_000))
        // At the start of a sentence the title keeps its capital.
        assertEquals("Went vegan, 11 March 2024", MomentWording.whenItHappened(moment(MomentKind.OTHER, title = "Went vegan")))
    }
}
