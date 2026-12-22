/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.reminders

import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.milestone.MilestoneSize
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.reminder.NotificationKind
import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** The notification icon takes its moment's colour; a remembrance's is always quiet sand. */
class NotificationColourTest {
    private fun planned(kind: MomentKind, colour: MomentColour, notification: NotificationKind): PlannedNotification {
        val moment = Moment(
            id = MomentId("m"),
            title = "A moment",
            phrase = null,
            date = LocalDate(2024, 3, 11),
            kind = kind,
            owner = if (kind == MomentKind.REMEMBRANCE) Owner.Someone("Nana") else Owner.Mine,
            colour = colour,
            headsUp = HeadsUp.NONE,
        )
        val milestone = Milestone(moment, LocalDate(2026, 3, 11), CountingUnit.YEARS, 2, MilestoneSize.BIG)
        return PlannedNotification("id", moment.id, notification, milestone, LocalDateTime(2026, 3, 11, 9, 0), "Title", "Body")
    }

    @Test
    fun `the icon takes the moment's colour, opaque`() {
        MomentColour.entries.forEach { colour ->
            val icon = planned(MomentKind.STARTED, colour, NotificationKind.CELEBRATION).iconColour
            assertEquals("FF" + colour.hex.drop(1), icon.toUInt().toString(16).uppercase())
        }
    }

    @Test
    fun `a remembrance is sand whatever its colour, its heads-up too`() {
        val sand = planned(MomentKind.STARTED, MomentColour.SAND, NotificationKind.CELEBRATION).iconColour
        listOf(NotificationKind.REMEMBRANCE, NotificationKind.HEADS_UP).forEach {
            assertEquals(sand, planned(MomentKind.REMEMBRANCE, MomentColour.ROSE, it).iconColour)
        }
    }
}
