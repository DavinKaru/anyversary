/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

/** A unit that milestones of a moment can be counted in. */
enum class CountingUnit {
    /** Whole days, for example 1,000 days. */
    DAYS,

    /** Whole weeks, for example 100 weeks. */
    WEEKS,

    /** Whole calendar months, for example 18 months. */
    MONTHS,

    /** Whole calendar years, for example 10 years. */
    YEARS,

    /** Full moons since the moment, for example 100 full moons. */
    FULL_MOONS,
}
