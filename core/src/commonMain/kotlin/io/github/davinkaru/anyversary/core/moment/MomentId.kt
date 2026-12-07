/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

import kotlin.jvm.JvmInline

/**
 * Stable identifier of a [Moment].
 *
 * Wrapping the raw string keeps moment ids from being mixed up with titles, phrases or
 * other strings. How ids are generated is decided by the storage layer.
 *
 * @property value the raw identifier; must not be blank.
 */
@JvmInline
value class MomentId(val value: String) {
    init {
        require(value.isNotBlank()) { "A moment id must not be blank." }
    }

    override fun toString(): String = value
}
