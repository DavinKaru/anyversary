/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.haptics

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Android plays through the window's view, so the phone's own "Touch feedback" and "Vibration and
 * haptics" settings decide: when they're off, nothing plays.
 */
@Composable
internal actual fun rememberHapticPlayer(): HapticPlayer {
    val view = LocalView.current
    return remember(view) { HapticPlayer { event -> view.performHapticFeedback(event.constant()) } }
}

/** Each event's constant, with the nearest older one where a phone predates it. */
private fun HapticEvent.constant(): Int {
    val sdk = Build.VERSION.SDK_INT
    return when (this) {
        HapticEvent.TICK ->
            if (sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK
        HapticEvent.FAINT_TICK -> when {
            sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            sdk >= Build.VERSION_CODES.O_MR1 -> HapticFeedbackConstants.TEXT_HANDLE_MOVE
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
        HapticEvent.TAP -> HapticFeedbackConstants.CONTEXT_CLICK
        HapticEvent.THUD ->
            if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.GESTURE_END else HapticFeedbackConstants.CONTEXT_CLICK
        HapticEvent.SUCCESS ->
            if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        HapticEvent.WARNING ->
            if (sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.LONG_PRESS
        HapticEvent.ERROR ->
            if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
    }
}
