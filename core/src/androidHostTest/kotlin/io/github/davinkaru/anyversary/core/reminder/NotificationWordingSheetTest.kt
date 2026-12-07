/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.reminder

import io.github.davinkaru.anyversary.core.milestone.DefaultMilestoneEngine
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import java.io.File
import kotlin.test.Test
import kotlin.test.fail

/**
 * Keeps `docs/NOTIFICATION-WORDING.md` true: every example in it is produced here by the real
 * planner, and the test fails when the file and the code disagree. On failure the up-to-date sheet
 * is written to `core/build/NOTIFICATION-WORDING.md`, ready to review and copy over.
 *
 * The templates are written by hand next to each case; the examples are never hand-written.
 */
class NotificationWordingSheetTest {

    private val engine = DefaultMilestoneEngine(TimeZone.UTC)
    private val settings = ReminderSettings()

    /** The examples land in 2026 and 2027, so the days of the week read as current. */
    private val window = LocalDate(2026, 1, 1)..LocalDate(2027, 12, 31)

    private class Case(
        val who: String,
        val moment: Moment,
        val unit: CountingUnit,
        val value: Long?,
        val titleTemplate: String,
        val bodyTemplate: String,
    )

    private fun moment(
        kind: MomentKind,
        owner: Owner,
        date: LocalDate,
        unit: CountingUnit,
        phrase: String? = null,
        title: String = "A moment",
        occasion: AnniversaryOccasion? = null,
        precision: DatePrecision = DatePrecision.DAY,
    ) = Moment(
        id = MomentId("sheet"),
        title = title,
        phrase = phrase,
        date = date,
        datePrecision = precision,
        kind = kind,
        owner = owner,
        countingIn = setOf(unit),
        headsUp = HeadsUp.NONE,
        anniversaryOf = occasion,
    )

    private val mine = Owner.Mine
    private val ours = Owner.Ours("Alex")
    private val sam = Owner.Someone("Sam")
    private val parents = Owner.Someone("Mum and Dad")

    private val sections: List<Pair<String, List<Case>>> = listOf(
        "Birthday" to listOf(
            Case("Yours, an age", moment(MomentKind.BIRTHDAY, mine, LocalDate(1999, 8, 2), CountingUnit.YEARS, title = "My birthday"), CountingUnit.YEARS, 27,
                "You turn {N}", "You were born on {date}. Tap to celebrate."),
            Case("Yours, a count", moment(MomentKind.BIRTHDAY, mine, LocalDate(1999, 8, 2), CountingUnit.DAYS, title = "My birthday"), CountingUnit.DAYS, 10_000,
                "You turn {count} old", "You were born on {date}. Tap to celebrate."),
            Case("Yours, no year", moment(MomentKind.BIRTHDAY, mine, LocalDate(2000, 8, 2), CountingUnit.YEARS, title = "My birthday", precision = DatePrecision.NO_YEAR), CountingUnit.YEARS, null,
                "Your birthday", "Tap to celebrate."),
            Case("Someone’s, an age", moment(MomentKind.BIRTHDAY, sam, LocalDate(1999, 8, 2), CountingUnit.YEARS, title = "Sam’s birthday"), CountingUnit.YEARS, 27,
                "{Name} turns {N}", "{Name} was born on {date}. Tap to celebrate."),
            Case("Someone’s, a count", moment(MomentKind.BIRTHDAY, sam, LocalDate(1999, 8, 2), CountingUnit.DAYS, title = "Sam’s birthday"), CountingUnit.DAYS, 10_000,
                "{Name} turns {count} old", "{Name} was born on {date}. Tap to celebrate."),
            Case("Someone’s, no year", moment(MomentKind.BIRTHDAY, sam, LocalDate(2000, 8, 2), CountingUnit.YEARS, title = "Sam’s birthday", precision = DatePrecision.NO_YEAR), CountingUnit.YEARS, null,
                "{Name}’s birthday", "Tap to celebrate."),
        ),
        "Anniversary" to listOf(
            Case("Ours, wedding", moment(MomentKind.ANNIVERSARY, ours, LocalDate(2020, 12, 12), CountingUnit.YEARS, title = "Our wedding", occasion = AnniversaryOccasion.WEDDING), CountingUnit.YEARS, 6,
                "{count} married", "You & {Partner} got married on {date}. Tap to celebrate."),
            Case("Ours, getting together", moment(MomentKind.ANNIVERSARY, ours, LocalDate(2016, 2, 14), CountingUnit.YEARS, title = "Us", occasion = AnniversaryOccasion.GETTING_TOGETHER), CountingUnit.YEARS, 10,
                "{count} together", "You & {Partner} got together on {date}. Tap to celebrate."),
            Case("Ours, engagement", moment(MomentKind.ANNIVERSARY, ours, LocalDate(2019, 6, 1), CountingUnit.YEARS, title = "Our engagement", occasion = AnniversaryOccasion.ENGAGEMENT), CountingUnit.YEARS, 7,
                "{count} engaged", "You & {Partner} got engaged on {date}. Tap to celebrate."),
            Case("Ours, something else", moment(MomentKind.ANNIVERSARY, ours, LocalDate(2016, 9, 10), CountingUnit.YEARS, phrase = "opened our café", title = "The café", occasion = AnniversaryOccasion.OTHER), CountingUnit.YEARS, 10,
                "{count} since you & {Partner} {words}", "You & {Partner} {words} on {date}. Tap to celebrate."),
            Case("Someone’s, wedding", moment(MomentKind.ANNIVERSARY, parents, LocalDate(1996, 11, 23), CountingUnit.YEARS, title = "Mum and Dad’s wedding", occasion = AnniversaryOccasion.WEDDING), CountingUnit.YEARS, 30,
                "{count} since {Name} got married", "{Name} got married on {date}. Tap to celebrate."),
            Case("Someone’s, getting together", moment(MomentKind.ANNIVERSARY, parents, LocalDate(2021, 5, 8), CountingUnit.YEARS, title = "Mum and Dad", occasion = AnniversaryOccasion.GETTING_TOGETHER), CountingUnit.YEARS, 5,
                "{count} since {Name} got together", "{Name} got together on {date}. Tap to celebrate."),
            Case("Someone’s, engagement", moment(MomentKind.ANNIVERSARY, parents, LocalDate(2025, 10, 4), CountingUnit.YEARS, title = "Mum and Dad’s engagement", occasion = AnniversaryOccasion.ENGAGEMENT), CountingUnit.YEARS, 1,
                "{count} since {Name} got engaged", "{Name} got engaged on {date}. Tap to celebrate."),
            Case("Someone’s, something else", moment(MomentKind.ANNIVERSARY, parents, LocalDate(2006, 3, 1), CountingUnit.YEARS, phrase = "opened their bakery", title = "The bakery", occasion = AnniversaryOccasion.OTHER), CountingUnit.YEARS, 20,
                "{count} since {Name} {words}", "{Name} {words} on {date}. Tap to celebrate."),
        ),
        "Started something" to listOf(
            Case("Yours", moment(MomentKind.STARTED, mine, LocalDate(2024, 3, 11), CountingUnit.DAYS, phrase = "running", title = "Running"), CountingUnit.DAYS, 1_000,
                "{count} of {words}", "You started on {date}. Tap to celebrate."),
            Case("Yours, month only", moment(MomentKind.STARTED, mine, LocalDate(2024, 3, 1), CountingUnit.DAYS, phrase = "learning Spanish", title = "Spanish", precision = DatePrecision.MONTH), CountingUnit.DAYS, 1_000,
                "{count} of {words}", "You started in {month}. Tap to celebrate."),
            Case("Ours", moment(MomentKind.STARTED, ours, LocalDate(2018, 4, 21), CountingUnit.YEARS, phrase = "living in our first home", title = "Our first home"), CountingUnit.YEARS, 8,
                "{count} of {words}", "You & {Partner} started on {date}. Tap to celebrate."),
            Case("Someone’s", moment(MomentKind.STARTED, sam, LocalDate(2025, 9, 14), CountingUnit.WEEKS, phrase = "learning the piano", title = "Sam’s piano"), CountingUnit.WEEKS, 100,
                "{count} since {Name} started {words}", "{Name} started on {date}. Tap to celebrate."),
        ),
        "Achieved something" to listOf(
            Case("Yours", moment(MomentKind.ACHIEVED, mine, LocalDate(2026, 2, 3), CountingUnit.YEARS, phrase = "ran my first marathon", title = "First marathon"), CountingUnit.YEARS, 1,
                "{count} since you {words}", "You {words} on {date}. Tap to celebrate."),
            Case("Ours", moment(MomentKind.ACHIEVED, ours, LocalDate(2024, 3, 20), CountingUnit.DAYS, phrase = "climbed Kilimanjaro", title = "Kilimanjaro"), CountingUnit.DAYS, 1_000,
                "{count} since you & {Partner} {words}", "You & {Partner} {words} on {date}. Tap to celebrate."),
            Case("Someone’s", moment(MomentKind.ACHIEVED, sam, LocalDate(2021, 11, 30), CountingUnit.YEARS, phrase = "graduated from uni", title = "Sam’s graduation"), CountingUnit.YEARS, 5,
                "{count} since {Name} {words}", "{Name} {words} on {date}. Tap to celebrate."),
            Case("Without words", moment(MomentKind.ACHIEVED, mine, LocalDate(2026, 2, 3), CountingUnit.YEARS, title = "First marathon"), CountingUnit.YEARS, 1,
                "{count} since {title}", "{title}, {date}. Tap to celebrate."),
        ),
        "Something else" to listOf(
            Case("Yours", moment(MomentKind.OTHER, mine, LocalDate(2016, 7, 1), CountingUnit.YEARS, phrase = "moved to Melbourne", title = "Melbourne"), CountingUnit.YEARS, 10,
                "{count} since you {words}", "You {words} on {date}. Tap to celebrate."),
            Case("Ours", moment(MomentKind.OTHER, ours, LocalDate(2018, 4, 21), CountingUnit.MONTHS, phrase = "got the keys to our first home", title = "Our first home"), CountingUnit.MONTHS, 100,
                "{count} since you & {Partner} {words}", "You & {Partner} {words} on {date}. Tap to celebrate."),
            Case("Someone’s", moment(MomentKind.OTHER, sam, LocalDate(2023, 1, 15), CountingUnit.YEARS, phrase = "moved to Perth", title = "Sam in Perth"), CountingUnit.YEARS, 3,
                "{count} since {Name} {words}", "{Name} {words} on {date}. Tap to celebrate."),
        ),
        "Remembrance" to listOf(
            Case("Someone remembered, years", moment(MomentKind.REMEMBRANCE, Owner.Someone("Nana"), LocalDate(2015, 12, 6), CountingUnit.YEARS, title = "Nana"), CountingUnit.YEARS, 11,
                "{count} since {Name}", "Thinking of {Name} today."),
            Case("Someone remembered, a count", moment(MomentKind.REMEMBRANCE, Owner.Someone("Grandad"), LocalDate(1999, 8, 2), CountingUnit.DAYS, title = "Grandad"), CountingUnit.DAYS, 10_000,
                "{count} since {Name}", "Thinking of {Name} today."),
        ),
    )

    @Test
    fun `docs-NOTIFICATION-WORDING-md matches the code`() {
        val expected = render()
        // Gradle runs host tests from the module folder, so the repository's docs/ is one level up.
        val sheet = File("../docs/NOTIFICATION-WORDING.md")
        if (!sheet.exists() || sheet.readText() != expected) {
            val fresh = File("build/NOTIFICATION-WORDING.md").apply { parentFile?.mkdirs(); writeText(expected) }
            fail("docs/NOTIFICATION-WORDING.md is out of date. The sheet the code produces is at ${fresh.absolutePath}")
        }
    }

    private fun render(): String = buildString {
        appendLine(
            """
            # Notification wording

            Every notification Anyversary shows: each template, with one example per kind of moment and owner. The examples are produced by the real planner (`core.reminder.ReminderPlanner` and `MomentWording`), and `NotificationWordingSheetTest` fails when this file and the code disagree. Don't edit the examples by hand: when the test fails, it writes the up-to-date sheet to `core/build/NOTIFICATION-WORDING.md`.

            Only Big milestones notify. Notifications arrive at the delivery time (9:00 am unless changed). Titles are the moment's timeline sentence (docs/DECISIONS.md § 2).

            ## Placeholders

            | Placeholder | Means | Example |
            |---|---|---|
            | `{count}` | A number and its unit. In heads-ups, 1 to 9 are spelled out. | 1,000 days · 6 years · 100 weeks · six years |
            | `{N}` | An age in years. | 27 |
            | `{words}` | The person's own words from the sentence frame ("I started ___", "I ___", "The day we ___"). For their own and shared moments, first person turns into second: I → you, my → your, we → you, our → your. Someone else's words stay as written. | ran my first marathon → ran your first marathon |
            | `{Name}` | Someone else's name (or the name a remembrance is for). Never a pronoun. | Sam · Mum and Dad · Nana |
            | `{Partner}` | The name a shared moment is with. | Alex |
            | `{date}` | The moment's date. | 11 March 2024 |
            | `{month}` | The moment's month, when only the month is known. | March 2024 |
            | `{title}` | The moment's title. | Our wedding |
            | `{day}` | The milestone's day. | Saturday 12 December |
            | `{sentence}` | The title on the day, as it reads mid-sentence: lower case unless it starts with a name, small numbers spelled out. | six years married · you turn 27 · Sam turns 27 |
            """.trimIndent(),
        )
        appendLine()
        appendLine("## Heads-ups")
        appendLine()
        appendLine("A heads-up arrives a day or a week before a Big milestone, at the delivery time, if the moment asks for one.")
        appendLine()
        appendLine("| Moment | When | Title template | Example title | Body template | Example body |")
        appendLine("|---|---|---|---|---|---|")
        val wedding = sections.first { it.first == "Anniversary" }.second.first()
        val nana = sections.first { it.first == "Remembrance" }.second.first()
        listOf(
            Triple(wedding, HeadsUp.DAY_BEFORE, "Tomorrow: {sentence}"),
            Triple(wedding, HeadsUp.WEEK_BEFORE, "In a week: {sentence}"),
            Triple(nana, HeadsUp.DAY_BEFORE, "{Name}’s remembrance day is tomorrow"),
            Triple(nana, HeadsUp.WEEK_BEFORE, "{Name}’s remembrance day is a week away"),
        ).forEach { (case, headsUp, titleTemplate) ->
            val planned = headsUp(case, headsUp)
            val moment = if (case.moment.kind == MomentKind.REMEMBRANCE) "Remembrance" else "Any other"
            val whenText = if (headsUp == HeadsUp.DAY_BEFORE) "A day before" else "A week before"
            val bodyTemplate = if (case.moment.kind == MomentKind.REMEMBRANCE) "{count} since {Name} · {day}" else "{title} · {day}"
            appendLine(row(moment, whenText, code(titleTemplate), planned.title, code(bodyTemplate), planned.body))
        }
        appendLine()
        appendLine("## On the day, by kind of moment")
        appendLine()
        appendLine("Each row also shows that moment's heads-up a day before, so every kind and owner can be read both ways.")
        sections.forEach { (kind, cases) ->
            appendLine()
            appendLine("### $kind")
            appendLine()
            appendLine("| Who | Title template | Example title | Body template | Example body | Heads-up a day before |")
            appendLine("|---|---|---|---|---|---|")
            cases.forEach { case ->
                val day = onTheDay(case)
                val before = headsUp(case, HeadsUp.DAY_BEFORE)
                appendLine(row(case.who, code(case.titleTemplate), day.title, code(case.bodyTemplate), day.body, "${before.title}<br>${before.body}"))
            }
        }
        appendLine()
        appendLine("## Notes")
        appendLine()
        appendLine("- Remembrance notifications, heads-ups included, never say \"celebrate\" and arrive quietly: no sound on Android (\"Remembrance days\" channel, low importance) or iOS (passive).")
        appendLine("- \"Without words\" covers a moment saved with no sentence-frame words, such as one from an older moments file. Setup always asks for them.")
        appendLine("- A birthday without a year has no age, so it has no \"born on\" line either.")
        appendLine("- English only for now. Translations will move these templates into resources.")
    }

    private fun milestoneDate(case: Case): LocalDate =
        engine.milestonesIn(case.moment, window)
            .firstOrNull { it.unit == case.unit && it.value == case.value }
            ?.date
            ?: fail("${case.who}: no ${case.value} ${case.unit} milestone in $window")

    private fun onTheDay(case: Case): PlannedNotification {
        val date = milestoneDate(case)
        return ReminderPlanner.dueOn(date, listOf(case.moment), engine, settings)
            .singleOrNull { it.kind != NotificationKind.HEADS_UP }
            ?: fail("${case.who}: no notification on $date")
    }

    private fun headsUp(case: Case, headsUp: HeadsUp): PlannedNotification {
        val date = milestoneDate(case)
        val daysBefore = if (headsUp == HeadsUp.DAY_BEFORE) 1 else 7
        return ReminderPlanner.dueOn(date.minus(daysBefore, DateTimeUnit.DAY), listOf(case.moment.copy(headsUp = headsUp)), engine, settings)
            .singleOrNull { it.kind == NotificationKind.HEADS_UP }
            ?: fail("${case.who}: no heads-up before $date")
    }

    private fun code(template: String) = "`$template`"

    private fun row(vararg cells: String) = cells.joinToString(" | ", prefix = "| ", postfix = " |")
}
