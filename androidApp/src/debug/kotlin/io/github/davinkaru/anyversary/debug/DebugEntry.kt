/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.debug

import android.content.Context
import android.content.Intent
import io.github.davinkaru.anyversary.debugLaunch

/**
 * Debug builds: Settings gets a "Developer tools" button that opens the reminder test screen, and
 * launch extras pick where the app opens.
 */
internal object DebugEntry {
    fun opener(context: Context): (() -> Unit) = {
        context.startActivity(Intent(context, ReminderTestActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /**
     * Reads the launch extras `StartTab` (tiles or timeline) and `OpenMoment` (a moment's id), the
     * same as iOS's launch arguments. They only reach a fresh launch, so stop the app first:
     * `adb shell am start -S -n com.davinkaru.anyversary/io.github.davinkaru.anyversary.MainActivity --es StartTab tiles`
     */
    fun readLaunchExtras(intent: Intent) = debugLaunch(
        startTab = intent.getStringExtra("StartTab"),
        openMoment = intent.getStringExtra("OpenMoment"),
    )
}
