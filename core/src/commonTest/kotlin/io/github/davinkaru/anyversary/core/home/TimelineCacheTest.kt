/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.home

import io.github.davinkaru.anyversary.core.milestone.DefaultMilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The cached timeline is the timeline: after any sequence of changes (moments edited, added,
 * removed and reordered, the defaults changed, the time zone changed, the day turning over, the
 * reach widening), [TimelineCache.build] equals [HomeTimeline.build] entry for entry, and the first
 * window is exactly the part of it near today.
 */
class TimelineCacheTest {
    private val zones = listOf("UTC", "Australia/Sydney", "Pacific/Kiritimati", "Pacific/Pago_Pago", "America/St_Johns").map { TimeZone.of(it) }

    /** Dates worth landing on: leap days, month and year ends, and the days around them. */
    private val edgeTodays = listOf(
        LocalDate(2028, 2, 28), LocalDate(2028, 2, 29), LocalDate(2028, 3, 1), LocalDate(2027, 2, 28), LocalDate(2027, 3, 1),
        LocalDate(2026, 12, 31), LocalDate(2027, 1, 1), LocalDate(2026, 12, 20), LocalDate(2027, 4, 30), LocalDate(2027, 5, 31),
    )

    private fun Random.date(): LocalDate = when (nextInt(6)) {
        0 -> LocalDate(listOf(2000, 2004, 2016, 2020, 2024).random(this), 2, 29)
        1 -> LocalDate(nextInt(1950, 2027), nextInt(1, 13), 1).plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY) // A month's last day.
        else -> LocalDate(nextInt(1940, 2027), nextInt(1, 13), nextInt(1, 29))
    }

    private fun Random.units(): Set<CountingUnit> = buildSet {
        add(CountingUnit.YEARS)
        if (nextBoolean()) add(CountingUnit.DAYS)
        if (nextInt(3) == 0) add(CountingUnit.WEEKS)
        when (nextInt(3)) {
            0 -> add(CountingUnit.MONTHS)
            1 -> add(CountingUnit.FULL_MOONS)
        }
    }

    private fun Random.extras(): Set<MilestoneExtra> = MilestoneExtra.entries.filter { nextInt(3) == 0 }.toSet()

    private fun Random.moment(id: Int): Moment {
        val kind = MomentKind.entries.random(this)
        val owner = when (kind) {
            MomentKind.REMEMBRANCE -> Owner.Someone("Nana")
            MomentKind.ANNIVERSARY -> if (nextBoolean()) Owner.Ours("Alex") else Owner.Someone("Sam")
            else -> listOf(Owner.Mine, Owner.Someone("Sam"), Owner.Ours("Alex")).random(this)
        }
        val precision = when {
            kind == MomentKind.BIRTHDAY && nextInt(4) == 0 -> DatePrecision.NO_YEAR
            kind != MomentKind.BIRTHDAY && kind != MomentKind.REMEMBRANCE && nextInt(4) == 0 -> DatePrecision.MONTH
            else -> DatePrecision.DAY
        }
        val raw = date()
        val date = if (precision == DatePrecision.MONTH) LocalDate(raw.year, raw.month, 1) else raw
        return Moment(
            id = MomentId("m$id"),
            title = "Moment $id",
            phrase = if (kind == MomentKind.STARTED) "started thing $id" else null,
            date = date,
            datePrecision = precision,
            kind = kind,
            owner = owner,
            countingIn = if (nextBoolean()) null else units(),
            headsUp = HeadsUp.NONE,
            anniversaryOf = if (kind == MomentKind.ANNIVERSARY) AnniversaryOccasion.entries.random(this) else null,
            remembranceQuotes = kind == MomentKind.REMEMBRANCE && nextBoolean(),
            milestoneExtras = if (nextBoolean()) null else extras(),
        )
    }

    @Test
    fun theCachedTimelineEqualsTheTimelineThroughAnySequenceOfChanges() {
        repeat(SEQUENCES) { seed ->
            val random = Random(seed)
            var defaults = MilestoneRules(random.units() - CountingUnit.YEARS, random.extras())
            val engines = HashMap<TimeZone, MilestoneEngine>()
            var zone = zones.random(random)
            fun engine() = engines.getOrPut(zone) { DefaultMilestoneEngine(zone) { defaults } }
            var nextId = 0
            var moments = List(random.nextInt(1, 9)) { random.moment(nextId++) }
            var today = if (random.nextBoolean()) edgeTodays.random(random) else random.date().plus(random.nextInt(0, 30), DateTimeUnit.YEAR)
            var reach = HomeTimeline.HORIZON_DAYS
            val cache = TimelineCache()
            repeat(STEPS) { step ->
                val change = when (random.nextInt(9)) {
                    0 -> "edit".also { if (moments.isNotEmpty()) { val i = random.nextInt(moments.size); moments = moments.toMutableList().apply { set(i, random.moment(i).copy(id = moments[i].id)) } } }
                    1 -> "add".also { moments = moments + random.moment(nextId++) }
                    2 -> "remove".also { if (moments.size > 1) moments = moments.toMutableList().apply { removeAt(random.nextInt(size)) } }
                    3 -> "reorder".also { moments = moments.shuffled(random) }
                    4 -> "defaults".also { defaults = MilestoneRules(random.units() - CountingUnit.YEARS, random.extras()) }
                    5 -> "zone".also { zone = zones.random(random) }
                    6 -> "midnight".also { today = today.plus(1, DateTimeUnit.DAY) }
                    7 -> "wider".also { reach = HomeTimeline.widerHorizon(reach)?.takeIf { it <= MAX_TEST_REACH } ?: HomeTimeline.HORIZON_DAYS }
                    else -> "nothing"
                }
                val where = "seed $seed step $step ($change): today $today, zone $zone, reach $reach, ${moments.size} moments"
                val expected = HomeTimeline.build(moments, engine(), today, reach)
                assertEquals(referenceBuild(moments, engine(), today, reach), expected, "HomeTimeline.build against the original, $where")
                assertEquals(expected, cache.build(moments, engine(), today, reach), where)
                assertEquals(expectedWindow(moments, engine(), today), cache.window(moments, engine(), today), "window, $where")
            }
        }
    }

    /** HomeTimeline.build as it was before it was split for the cache, word for word, to check the split changed nothing. */
    private fun referenceBuild(moments: List<Moment>, engine: MilestoneEngine, today: LocalDate, horizonDays: Int): TimelineSections {
        val horizon = today.plus(horizonDays, DateTimeUnit.DAY)
        val ahead = object : ClosedRange<LocalDate> {
            override val start = today.plus(1, DateTimeUnit.DAY)
            override val endInclusive = horizon
        }
        val onToday = object : ClosedRange<LocalDate> {
            override val start = today
            override val endInclusive = today
        }
        fun entry(milestone: Milestone): TimelineEntry {
            val days = today.daysUntil(milestone.date).toLong()
            return TimelineEntry(milestone, MomentWording.timelineLine(milestone.moment, milestone, past = days < 0), days)
        }

        val upcoming = moments.flatMap { moment ->
            engine.milestonesIn(moment, ahead).ifEmpty { listOfNotNull(engine.nextMilestone(moment, today)) }
        }
        val todays = moments.flatMap { engine.milestonesIn(it, onToday) }
        val past = moments.flatMap { engine.passedMilestones(it, today) }

        val order = moments.withIndex().associate { (i, m) -> m.id to i }
        val byMoment = compareBy<Milestone> { order[it.moment.id] ?: 0 }
        return TimelineSections(
            upcoming = upcoming.sortedWith(compareByDescending<Milestone> { it.date }.then(byMoment)).map(::entry),
            today = todays.sortedWith(compareByDescending<Milestone> { it.size }.then(byMoment)).map(::entry),
            past = past.sortedWith(compareByDescending<Milestone> { it.date }.then(byMoment)).map(::entry),
        )
    }

    /** The first window, as the full timeline would show it: upcoming as if it reached 60 days, today's, and 60 days back. */
    private fun expectedWindow(moments: List<Moment>, engine: MilestoneEngine, today: LocalDate): TimelineSections {
        val near = HomeTimeline.build(moments, engine, today, TimelineCache.WINDOW_DAYS)
        val from = today.minus(TimelineCache.WINDOW_DAYS, DateTimeUnit.DAY)
        return near.copy(past = near.past.filter { it.milestone.date >= from })
    }

    private companion object {
        const val SEQUENCES = 150
        const val STEPS = 12

        /** Wide enough to cover a reach growing twice; the hundred-year reach makes the test slow without adding cases. */
        const val MAX_TEST_REACH = 1_460
    }
}
