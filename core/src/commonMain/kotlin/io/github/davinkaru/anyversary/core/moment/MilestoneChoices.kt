/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

/** Kinds of milestone that can be switched on or off. Anniversaries are always on, so they aren't here. */
enum class MilestoneKind {
    /**
     * The extra round numbers: every further 1,000 days after 1,000 (3,000; 4,000; 6,000 …), and every
     * further 100 weeks, months or full moons after 100 (300, 400, 600 …). The 1-2-5 series always
     * counts, whatever this says.
     */
    ROUND,
}

/** Playful ways to mark time, off unless switched on. (Full moons, the third, is a unit.) */
enum class MilestoneExtra {
    /** Repeated digits, four or more: 1,111; 7,777; 11,111. Never all nines. */
    REPEATING,

    /** Counting runs from 1, four digits or more: 1,234; 12,345. */
    SEQUENCES,
}
