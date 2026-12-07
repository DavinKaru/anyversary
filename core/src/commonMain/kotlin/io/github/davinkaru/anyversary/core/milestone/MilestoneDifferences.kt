/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import io.github.davinkaru.anyversary.core.moment.Moment

/** One way a moment's own milestone choices differ from the defaults. */
sealed interface MilestoneDifference {
    /** Days or weeks switched [on] (or off) for this moment alone. */
    data class Unit(val unit: CountingUnit, val on: Boolean) : MilestoneDifference

    /** Months switched [on] (or off), counted [by] the calendar or full moons when on. */
    data class Months(val on: Boolean, val by: MonthsBy) : MilestoneDifference

    /** Months on in both, but counted [by] another way here. */
    data class MonthsCountedBy(val by: MonthsBy) : MilestoneDifference

    /** An extra switched [on] (or off). */
    data class Extra(val extra: MilestoneExtra, val on: Boolean) : MilestoneDifference
}

/** Which moments have their own milestone choices, and how they differ from the defaults. */
object MilestoneDifferences {
    /** Whether [moment] makes any milestone choice of its own. */
    fun hasOwnChoices(moment: Moment): Boolean = moment.countingIn != null || moment.milestoneExtras != null

    /**
     * How [moment]'s rules differ from [defaults], in the order they're shown: units, months, extras.
     * Empty when its own choices happen to match the defaults.
     */
    fun of(moment: Moment, defaults: MilestoneRules): List<MilestoneDifference> {
        val own = MilestoneRules.forMoment(moment, defaults)
        return buildList {
            for (unit in listOf(CountingUnit.DAYS, CountingUnit.WEEKS)) {
                val on = unit in own.units
                if (on != unit in defaults.units) add(MilestoneDifference.Unit(unit, on))
            }
            when {
                own.months != defaults.months -> add(MilestoneDifference.Months(own.months, own.monthsBy))
                own.months && own.monthsBy != defaults.monthsBy -> add(MilestoneDifference.MonthsCountedBy(own.monthsBy))
            }
            for (extra in MilestoneExtra.entries) {
                val on = extra in own.extras
                if (on != extra in defaults.extras) add(MilestoneDifference.Extra(extra, on))
            }
        }
    }
}
