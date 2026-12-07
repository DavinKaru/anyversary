/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MilestoneDifferencesTest {
    private val follows = Moment(
        id = MomentId("sam"),
        title = "Sam’s birthday",
        phrase = null,
        date = LocalDate(1999, 8, 2),
        kind = MomentKind.BIRTHDAY,
        owner = Owner.Someone("Sam"),
        headsUp = HeadsUp.WEEK_BEFORE,
    )
    private val defaults = MilestoneRules.DEFAULTS

    @Test
    fun `a moment that follows the defaults has nothing of its own`() {
        assertFalse(MilestoneDifferences.hasOwnChoices(follows))
        assertEquals(emptyList(), MilestoneDifferences.of(follows, defaults))
    }

    @Test
    fun `its own choices list only what differs`() {
        val moons = follows.copy(countingIn = setOf(CountingUnit.DAYS, CountingUnit.FULL_MOONS, CountingUnit.YEARS))
        assertTrue(MilestoneDifferences.hasOwnChoices(moons))
        assertEquals(listOf<MilestoneDifference>(MilestoneDifference.Months(true, MonthsBy.FULL_MOONS)), MilestoneDifferences.of(moons, defaults))

        val calendarDefaults = defaults.withMonths(true)
        assertEquals(listOf<MilestoneDifference>(MilestoneDifference.MonthsCountedBy(MonthsBy.FULL_MOONS)), MilestoneDifferences.of(moons, calendarDefaults))

        val quiet = follows.copy(countingIn = setOf(CountingUnit.WEEKS), milestoneExtras = setOf(MilestoneExtra.SEQUENCES))
        assertEquals(
            listOf(
                MilestoneDifference.Unit(CountingUnit.DAYS, false),
                MilestoneDifference.Unit(CountingUnit.WEEKS, true),
                MilestoneDifference.Extra(MilestoneExtra.SEQUENCES, true),
            ),
            MilestoneDifferences.of(quiet, defaults),
        )
    }
}
