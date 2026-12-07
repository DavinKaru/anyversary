/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import io.github.davinkaru.anyversary.core.moment.MilestoneKind
import io.github.davinkaru.anyversary.core.moment.Moment

/**
 * Which milestones a moment has: the units it's counted in, the kinds and the extras. Years are
 * always counted, and the 1-2-5 series and every anniversary always count.
 *
 * @property units the units besides years: days, weeks, months, and full moons (an extra in Settings).
 */
data class MilestoneRules(
    val units: Set<CountingUnit> = DEFAULT_UNITS,
    val kinds: Set<MilestoneKind> = DEFAULT_KINDS,
    val extras: Set<MilestoneExtra> = emptySet(),
) {
    /** Every unit counted, years included. */
    val countingIn: Set<CountingUnit> get() = units + CountingUnit.YEARS

    val roundNumbers: Boolean get() = MilestoneKind.ROUND in kinds
    val repeating: Boolean get() = MilestoneExtra.REPEATING in extras
    val sequences: Boolean get() = MilestoneExtra.SEQUENCES in extras
    val fullMoons: Boolean get() = CountingUnit.FULL_MOONS in units

    companion object {
        /** Days on; weeks, months and full moons off. */
        val DEFAULT_UNITS: Set<CountingUnit> = setOf(CountingUnit.DAYS)

        /** Round numbers on. */
        val DEFAULT_KINDS: Set<MilestoneKind> = setOf(MilestoneKind.ROUND)

        /** The app's defaults before anyone changes them. */
        val DEFAULTS = MilestoneRules()

        /**
         * The rules for [moment]: each of its own choices where it has one ([Moment.countingIn],
         * [Moment.milestoneKinds], [Moment.milestoneExtras]), the [defaults] for the rest.
         */
        fun forMoment(moment: Moment, defaults: MilestoneRules): MilestoneRules = MilestoneRules(
            units = moment.countingIn?.minus(CountingUnit.YEARS) ?: defaults.units,
            kinds = moment.milestoneKinds ?: defaults.kinds,
            extras = moment.milestoneExtras ?: defaults.extras,
        )
    }
}
