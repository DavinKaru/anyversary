/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.haptics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UISelectionFeedbackGenerator

/**
 * iOS plays through the system's feedback generators, which stay silent when the phone's System
 * Haptics setting is off. Each is prepared just before it plays.
 */
@Composable
internal actual fun rememberHapticPlayer(): HapticPlayer = remember { IosHapticPlayer() }

private class IosHapticPlayer : HapticPlayer {
    private val selection by lazy { UISelectionFeedbackGenerator() }
    private val light by lazy { UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight) }
    private val soft by lazy { UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleSoft) }
    private val notification by lazy { UINotificationFeedbackGenerator() }

    override fun play(event: HapticEvent) {
        when (event) {
            HapticEvent.TICK -> selection.run { prepare(); selectionChanged() }
            // The selection tick has no strength of its own, so the fainter one is a light, weak impact.
            HapticEvent.FAINT_TICK -> light.run { prepare(); impactOccurredWithIntensity(FAINT) }
            HapticEvent.TAP -> light.run { prepare(); impactOccurred() }
            HapticEvent.THUD -> soft.run { prepare(); impactOccurred() }
            HapticEvent.SUCCESS -> notify(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
            HapticEvent.WARNING -> notify(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
            HapticEvent.ERROR -> notify(UINotificationFeedbackType.UINotificationFeedbackTypeError)
        }
    }

    private fun notify(type: UINotificationFeedbackType) = notification.run { prepare(); notificationOccurred(type) }

    private companion object {
        const val FAINT = 0.4
    }
}
