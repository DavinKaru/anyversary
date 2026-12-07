/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

/** Whether, and how early, to give the user a heads-up before a milestone arrives. */
enum class HeadsUp {
    /** No heads-up; only celebrate on the day. */
    NONE,

    /** A heads-up the day before the milestone. */
    DAY_BEFORE,

    /** A heads-up a week before the milestone. */
    WEEK_BEFORE,
}
