/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.Test

class MilestoneTest {

    private val wedding = Moment(
        id = MomentId("wedding"),
        title = "Our wedding",
        phrase = "got married",
        date = LocalDate(2020, 6, 20),
        kind = MomentKind.ANNIVERSARY,
        owner = Owner.Ours(withName = "Alex"),
        countingIn = setOf(CountingUnit.DAYS),
        headsUp = HeadsUp.WEEK_BEFORE,
    )

    @Test
    fun `a milestone keeps what it was given`() {
        val milestone = Milestone(wedding, LocalDate(2023, 3, 17), CountingUnit.DAYS, 1000, MilestoneSize.BIG)

        assertEquals(wedding, milestone.moment)
        assertEquals(LocalDate(2023, 3, 17), milestone.date)
        assertEquals(CountingUnit.DAYS, milestone.unit)
        assertEquals(1000L, milestone.value)
        assertEquals(MilestoneSize.BIG, milestone.size)
    }

    @Test
    fun `a milestone's value must be positive`() {
        assertFailsWith<IllegalArgumentException> {
            Milestone(wedding, wedding.date, CountingUnit.DAYS, 0, MilestoneSize.SMALL)
        }
    }
}
