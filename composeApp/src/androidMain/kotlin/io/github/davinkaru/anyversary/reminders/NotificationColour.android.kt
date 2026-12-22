/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.reminders

import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.reminder.PlannedNotification

/**
 * The colour of the notification's icon, as an opaque Android colour: its moment's own. Everything
 * about a remembrance stays in quiet sand, whichever colour the moment has.
 */
val PlannedNotification.iconColour: Int
    get() = OPAQUE or (if (quiet) MomentColour.SAND else milestone.moment.colour).rgb

private const val OPAQUE = 0xFF000000.toInt()
