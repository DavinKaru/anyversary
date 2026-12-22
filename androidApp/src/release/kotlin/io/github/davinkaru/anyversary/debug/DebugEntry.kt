/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.debug

import android.content.Context
import android.content.Intent

/** Release builds: no developer tools, so Settings shows no way in, and launch extras do nothing. */
internal object DebugEntry {
    @Suppress("UNUSED_PARAMETER")
    fun opener(context: Context): (() -> Unit)? = null

    @Suppress("UNUSED_PARAMETER")
    fun readLaunchExtras(intent: Intent) = Unit
}
