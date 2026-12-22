/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary

import io.github.davinkaru.anyversary.ui.DebugLaunch

/**
 * Debug builds only, before the app's UI is set: where the app opens, for screenshots and
 * recordings, as on iOS. [startTab] is "tiles" or "timeline"; [openMoment] is a moment's id, whose
 * card opens over home. Release builds never call it.
 */
fun debugLaunch(startTab: String?, openMoment: String?) {
    DebugLaunch.set(startTab, openMoment)
}
