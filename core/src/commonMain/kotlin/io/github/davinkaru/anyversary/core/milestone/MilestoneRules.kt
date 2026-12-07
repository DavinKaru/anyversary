/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import io.github.davinkaru.anyversary.core.moment.Moment

/** How months are counted when they're on: by the calendar, or by real full moons. Never both. */
enum class MonthsBy { CALENDAR, FULL_MOONS }

/**
 * Which milestones a moment has, beyond what's always counted (years and anniversaries, and the
 * round numbers: the 1-2-5 series up to 1,000 days or 100 of any other unit, then every further
 * 1,000 days or 100).
 *
 * @property units the units counted besides years: days, weeks, and months, which are either
 *   [CountingUnit.MONTHS] (by the calendar) or [CountingUnit.FULL_MOONS] (by full moons), never
 *   both. Days are on by default.
 * @property extras repeating numbers and sequences, off by default.
 */
data class MilestoneRules(
    val units: Set<CountingUnit> = DEFAULT_UNITS,
    val extras: Set<MilestoneExtra> = emptySet(),
) {
    init {
        require(CountingUnit.YEARS !in units) { "Years are always counted; they aren't a choice." }
        require(!(CountingUnit.MONTHS in units && CountingUnit.FULL_MOONS in units)) {
            "Months are counted by the calendar or by full moons, never both."
        }
    }

    /** Every unit counted, years included. */
    val countingIn: Set<CountingUnit> get() = units + CountingUnit.YEARS

    /** Whether months are counted at all, either way. */
    val months: Boolean get() = CountingUnit.MONTHS in units || CountingUnit.FULL_MOONS in units

    /** How months are counted (the calendar unless full moons are chosen). */
    val monthsBy: MonthsBy get() = if (CountingUnit.FULL_MOONS in units) MonthsBy.FULL_MOONS else MonthsBy.CALENDAR

    val fullMoons: Boolean get() = CountingUnit.FULL_MOONS in units
    val repeating: Boolean get() = MilestoneExtra.REPEATING in extras
    val sequences: Boolean get() = MilestoneExtra.SEQUENCES in extras

    /** These rules with [unit] (days or weeks) switched on or off. */
    fun withUnit(unit: CountingUnit, on: Boolean): MilestoneRules {
        require(unit == CountingUnit.DAYS || unit == CountingUnit.WEEKS) { "Use withMonths for months." }
        return copy(units = if (on) units + unit else units - unit)
    }

    /** These rules with months switched on (counted [by] the calendar or full moons) or off. */
    fun withMonths(on: Boolean, by: MonthsBy = monthsBy): MilestoneRules {
        val without = units - CountingUnit.MONTHS - CountingUnit.FULL_MOONS
        return copy(units = if (!on) without else without + (if (by == MonthsBy.FULL_MOONS) CountingUnit.FULL_MOONS else CountingUnit.MONTHS))
    }

    /** These rules with [extra] switched on or off. */
    fun withExtra(extra: MilestoneExtra, on: Boolean): MilestoneRules =
        copy(extras = if (on) extras + extra else extras - extra)

    companion object {
        /** Days on; weeks and months off. */
        val DEFAULT_UNITS: Set<CountingUnit> = setOf(CountingUnit.DAYS)

        /** The app's defaults before anyone changes them. */
        val DEFAULTS = MilestoneRules()

        /**
         * Units as they may come from a file or an older version: years dropped (always counted),
         * and full moons kept over calendar months when both are there.
         */
        fun cleanUnits(units: Set<CountingUnit>): Set<CountingUnit> {
            val withoutYears = units - CountingUnit.YEARS
            return if (CountingUnit.FULL_MOONS in withoutYears) withoutYears - CountingUnit.MONTHS else withoutYears
        }

        /**
         * The rules for [moment]: its own units ([Moment.countingIn], months-by included) and extras
         * ([Moment.milestoneExtras]) where it has them, the [defaults] for the rest.
         */
        fun forMoment(moment: Moment, defaults: MilestoneRules): MilestoneRules = MilestoneRules(
            units = moment.countingIn?.let(::cleanUnits) ?: defaults.units,
            extras = moment.milestoneExtras ?: defaults.extras,
        )
    }
}
