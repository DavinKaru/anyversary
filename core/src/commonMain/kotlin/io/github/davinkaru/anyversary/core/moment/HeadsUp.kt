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

/**
 * The heads-up new moments start with, by whose moment it is (Settings › Notifications). A
 * remembrance always starts with none: remembrance days are quiet.
 */
data class HeadsUpDefaults(
    val mine: HeadsUp = HeadsUp.NONE,
    val someone: HeadsUp = HeadsUp.WEEK_BEFORE,
    val ours: HeadsUp = HeadsUp.WEEK_BEFORE,
) {
    /** The default for a moment of [kind] owned like [owner]. */
    fun forMoment(kind: MomentKind, owner: Owner): HeadsUp = when {
        kind == MomentKind.REMEMBRANCE -> HeadsUp.NONE
        owner is Owner.Someone -> someone
        owner is Owner.Ours -> ours
        else -> mine
    }
}
