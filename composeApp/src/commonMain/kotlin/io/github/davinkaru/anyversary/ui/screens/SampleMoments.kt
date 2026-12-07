/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.LocalDate

/** Stand-in moments for the placeholder screens until storage arrives (phase 2). */
internal object SampleMoments {
    val piano = Moment(
        id = MomentId("sample-piano"),
        title = "Learning the piano",
        phrase = "learning the piano",
        date = LocalDate(2025, 9, 14),
        kind = MomentKind.STARTED,
        owner = Owner.Mine,
        countingIn = setOf(CountingUnit.DAYS, CountingUnit.WEEKS, CountingUnit.FULL_MOONS),
        headsUp = HeadsUp.DAY_BEFORE,
    )

    fun byId(id: MomentId): Moment? = listOf(piano).firstOrNull { it.id == id }
}
