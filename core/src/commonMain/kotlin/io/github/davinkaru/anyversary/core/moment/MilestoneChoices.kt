/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

/** Playful ways to mark time, off unless switched on: repeating numbers and sequences. */
enum class MilestoneExtra {
    /** Repeated digits, four or more: 1,111; 7,777; 11,111. Never all nines. */
    REPEATING,

    /** Counting runs from 1, four digits or more: 1,234; 12,345. */
    SEQUENCES,
}
