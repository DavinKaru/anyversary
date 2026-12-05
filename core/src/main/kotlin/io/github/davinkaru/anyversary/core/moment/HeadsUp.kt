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
