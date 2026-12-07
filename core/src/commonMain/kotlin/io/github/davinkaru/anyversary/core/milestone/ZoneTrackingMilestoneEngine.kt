/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.Moment
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/**
 * A [MilestoneEngine] that follows the device's time zone: full-moon dates depend on it, so when
 * [currentZone] changes the engine is rebuilt for the new zone before the next answer.
 *
 * @param currentZone the device's time zone right now (in the app, `TimeZone.currentSystemDefault()`).
 * @param build makes an engine for one time zone.
 */
class ZoneTrackingMilestoneEngine(
    private val currentZone: () -> TimeZone,
    private val build: (TimeZone) -> MilestoneEngine = { DefaultMilestoneEngine(it) },
) : MilestoneEngine {
    private var zone: TimeZone? = null
    private var engine: MilestoneEngine? = null

    /** The engine for the current zone, rebuilt if the zone has changed since the last call. */
    fun current(): MilestoneEngine {
        val now = currentZone()
        val cached = engine
        if (cached != null && now == zone) return cached
        return build(now).also {
            zone = now
            engine = it
        }
    }

    override fun rulesFor(moment: Moment) = current().rulesFor(moment)

    override fun milestonesIn(moment: Moment, range: ClosedRange<LocalDate>) = current().milestonesIn(moment, range)

    override fun countAt(moment: Moment, unit: CountingUnit, date: LocalDate) = current().countAt(moment, unit, date)

    override fun nextMilestone(moment: Moment, after: LocalDate, unit: CountingUnit?) =
        current().nextMilestone(moment, after, unit)

    override fun passedMilestones(moment: Moment, asOf: LocalDate) = current().passedMilestones(moment, asOf)

    override fun progress(moment: Moment, unit: CountingUnit, date: LocalDate) = current().progress(moment, unit, date)
}
