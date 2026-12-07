/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

/**
 * Whose moment it is. Shapes copy such as "since you started…", "Sam's birthday" or
 * "since you and Alex…".
 */
sealed interface Owner {
    /** The user's own moment. */
    data object Mine : Owner

    /**
     * Someone else's moment, such as a friend's birthday.
     *
     * @property name the person's name; must not be blank.
     */
    data class Someone(val name: String) : Owner {
        init {
            require(name.isNotBlank()) { "Someone's moment needs their name." }
        }
    }

    /**
     * A moment the user shares with someone, such as a wedding.
     *
     * @property withName the name of the person the moment is shared with; must not be blank.
     */
    data class Ours(val withName: String) : Owner {
        init {
            require(withName.isNotBlank()) { "A shared moment needs the other person's name." }
        }
    }
}
