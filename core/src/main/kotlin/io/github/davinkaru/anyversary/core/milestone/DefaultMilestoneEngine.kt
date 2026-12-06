package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.counting.WayOfCounting
import io.github.davinkaru.anyversary.core.counting.standardWaysOfCounting
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.Moment
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * The milestone engine: [MilestoneCadence] applied to pluggable [WayOfCounting] modules.
 *
 * @param waysOfCounting one module per [CountingUnit].
 */
class DefaultMilestoneEngine(waysOfCounting: List<WayOfCounting>) : MilestoneEngine {

    /** The standard engine. [timeZone] decides the local date of each full moon. */
    constructor(timeZone: TimeZone) : this(standardWaysOfCounting(timeZone))

    private val ways: Map<CountingUnit, WayOfCounting> = waysOfCounting.associateBy { it.unit }

    init {
        val missing = CountingUnit.entries.filterNot { it in ways }
        require(missing.isEmpty()) { "No way of counting for $missing." }
        require(ways.size == waysOfCounting.size) { "More than one way of counting for the same unit." }
    }

    override fun milestonesIn(moment: Moment, range: ClosedRange<LocalDate>): List<Milestone> {
        if (range.isEmpty()) return emptyList()
        val reached = moment.countingIn.flatMap { unit -> countsIn(moment, unit, range) }
        return merge(moment, reached)
    }

    override fun countAt(moment: Moment, unit: CountingUnit, date: LocalDate): Long =
        way(unit).countAt(moment.date, date)

    override fun nextMilestone(moment: Moment, after: LocalDate, unit: CountingUnit?): Milestone? {
        val units = if (unit != null) setOf(unit) else moment.countingIn
        if (units.isEmpty()) return null
        val candidates = units.map { u -> nextIn(moment, u, after) }
        val earliest = candidates.minOf { it.first }
        return merge(moment, candidates.filter { it.first == earliest }).single()
    }

    override fun passedMilestones(moment: Moment, asOf: LocalDate): List<Milestone> {
        val firstPossible = moment.date.plus(1, DateTimeUnit.DAY)
        val lastPassed = asOf.minus(1, DateTimeUnit.DAY)
        return milestonesIn(moment, DateSpan(firstPossible, lastPassed))
    }

    override fun progress(moment: Moment, unit: CountingUnit, date: LocalDate): MilestoneProgress {
        val way = way(unit)
        val count = way.countAt(moment.date, date)

        val previous = MilestoneCadence.previousAtOrBefore(unit, count)?.let { value ->
            single(moment, way.dateOf(moment.date, value), unit, value)
        }
        val (nextDate, nextCount) = nextIn(moment, unit, date)
        val next = single(moment, nextDate, unit, nextCount.value)

        val from = previous?.date ?: moment.date
        val span = from.daysUntil(nextDate)
        val done = from.daysUntil(date).coerceIn(0, span)
        return MilestoneProgress(
            unit = unit,
            date = date,
            count = count,
            previous = previous,
            next = next,
            fraction = done.toDouble() / span,
        )
    }

    /** Every milestone count in [unit] whose date falls in [range]. */
    private fun countsIn(moment: Moment, unit: CountingUnit, range: ClosedRange<LocalDate>): List<Pair<LocalDate, MilestoneCount>> {
        val way = way(unit)
        val dayBefore = range.start.minus(1, DateTimeUnit.DAY)
        var value = MilestoneCadence.nextAfter(unit, way.countAt(moment.date, dayBefore))
        val found = mutableListOf<Pair<LocalDate, MilestoneCount>>()
        while (true) {
            val date = way.dateOf(moment.date, value)
            if (date > range.endInclusive) break
            if (date >= range.start) found += date to count(unit, value)
            value = MilestoneCadence.nextAfter(unit, value)
        }
        return found
    }

    /** The first milestone count in [unit] strictly after [after]. */
    private fun nextIn(moment: Moment, unit: CountingUnit, after: LocalDate): Pair<LocalDate, MilestoneCount> {
        val way = way(unit)
        val value = MilestoneCadence.nextAfter(unit, way.countAt(moment.date, after))
        return way.dateOf(moment.date, value) to count(unit, value)
    }

    /** Merges counts that land on the same day into one milestone each, biggest first. */
    private fun merge(moment: Moment, reached: List<Pair<LocalDate, MilestoneCount>>): List<Milestone> =
        reached
            .groupBy({ it.first }, { it.second })
            .entries
            .sortedBy { it.key }
            .map { (date, counts) ->
                val ordered = counts.sortedWith(BIGGEST_FIRST)
                val lead = ordered.first()
                Milestone(moment, date, lead.unit, lead.value, lead.size, alsoReached = ordered.drop(1))
            }

    private fun single(moment: Moment, date: LocalDate, unit: CountingUnit, value: Long): Milestone {
        val size = MilestoneCadence.sizeOf(unit, value)
        return Milestone(moment, date, unit, value, size)
    }

    private fun count(unit: CountingUnit, value: Long) =
        MilestoneCount(unit, value, MilestoneCadence.sizeOf(unit, value))

    private fun way(unit: CountingUnit): WayOfCounting = ways.getValue(unit)

    private data class DateSpan(
        override val start: LocalDate,
        override val endInclusive: LocalDate,
    ) : ClosedRange<LocalDate>

    companion object {
        /**
         * Which count leads when several land on the same day: big before small, then the
         * longer unit (an anniversary leads a day count).
         */
        val BIGGEST_FIRST: Comparator<MilestoneCount> =
            compareByDescending<MilestoneCount> { it.size == MilestoneSize.BIG }
                .thenBy { UNIT_PRIORITY.indexOf(it.unit) }

        private val UNIT_PRIORITY = listOf(
            CountingUnit.YEARS,
            CountingUnit.MONTHS,
            CountingUnit.FULL_MOONS,
            CountingUnit.WEEKS,
            CountingUnit.DAYS,
        )
    }
}
