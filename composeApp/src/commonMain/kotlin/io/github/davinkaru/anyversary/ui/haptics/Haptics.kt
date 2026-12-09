/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.haptics

import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.Role
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * The kinds of touch feedback the app plays. Each platform maps them to its own: on iOS the selection,
 * impact and notification generators, on Android the view's haptic constants.
 */
enum class HapticEvent {
    /** A detent: a choice made, a tab switched, Today crossing the middle of the timeline. */
    TICK,

    /** A lighter detent: the first row of a new year passing on the timeline. */
    FAINT_TICK,

    /** A light tap: a colour picked, a perspective card shuffled away, Undo. */
    TAP,

    /** A soft thud: a scroll back to today settling. */
    THUD,

    /** A moment saved, a celebration opening. */
    SUCCESS,

    /** Confirming something that can't easily be undone (Delete all). */
    WARNING,

    /** Continue tapped with something still missing; always alongside the written message. */
    ERROR,
}

/** One platform's way of playing [HapticEvent]s. It follows the phone's own touch-feedback setting. */
fun interface HapticPlayer {
    fun play(event: HapticEvent)
}

/**
 * The app's haptics: plays events through the platform's [player] while the Haptics switch is on.
 * Ticks are spaced at least [TICK_GAP_MILLIS] apart, so a fast fling or quick taps never buzz.
 * Haptics never carry meaning on their own: everything works the same with them off.
 */
@Stable
class Haptics internal constructor(
    private val player: HapticPlayer,
    private val time: TimeSource = TimeSource.Monotonic,
) {
    /** The Haptics switch, kept in step with the settings by [ProvideHaptics]. */
    var enabled: Boolean = true

    private var lastTick: TimeMark? = null

    fun play(event: HapticEvent) {
        if (!enabled) return
        if (event == HapticEvent.TICK || event == HapticEvent.FAINT_TICK) {
            if (lastTick?.let { it.elapsedNow() < TICK_GAP_MILLIS.milliseconds } == true) return
            lastTick = time.markNow()
        }
        player.play(event)
    }

    companion object {
        /** The shortest gap between two ticks. */
        const val TICK_GAP_MILLIS = 80L

        /** Plays nothing: for remembrance, and outside the app. */
        val None = Haptics(HapticPlayer { })
    }
}

/** The haptics for this part of the app; [Haptics.None] inside remembrance and outside the app. */
val LocalHaptics = staticCompositionLocalOf { Haptics.None }

/** The platform's player, which follows the phone's own touch-feedback or system-haptics setting. */
@Composable
internal expect fun rememberHapticPlayer(): HapticPlayer

/** Provides the app's [Haptics] to [content], playing only while the Haptics switch ([enabled]) is on. */
@Composable
fun ProvideHaptics(enabled: Boolean, content: @Composable () -> Unit) {
    val player = rememberHapticPlayer()
    val haptics = remember(player) { Haptics(player) }
    SideEffect { haptics.enabled = enabled }
    CompositionLocalProvider(LocalHaptics provides haptics, content = content)
}

/** Plays nothing inside [content]: remembrance moments, their screens and anything showing them. */
@Composable
fun QuietHaptics(quiet: Boolean = true, content: @Composable () -> Unit) {
    if (quiet) CompositionLocalProvider(LocalHaptics provides Haptics.None, content = content) else content()
}

/**
 * [selectable] that ticks when the choice changes (not when the chosen one is tapped again): for
 * chips, radio choices, segmented controls and tabs.
 */
fun Modifier.tickingSelectable(selected: Boolean, role: Role = Role.RadioButton, enabled: Boolean = true, onClick: () -> Unit): Modifier =
    composed {
        val haptics = LocalHaptics.current
        selectable(selected = selected, enabled = enabled, role = role) {
            if (!selected) haptics.play(HapticEvent.TICK)
            onClick()
        }
    }

/** [toggleable] as a switch that ticks each time it's flipped. */
fun Modifier.tickingSwitch(value: Boolean, enabled: Boolean = true, onValueChange: (Boolean) -> Unit): Modifier =
    composed {
        val haptics = LocalHaptics.current
        toggleable(value = value, enabled = enabled, role = Role.Switch) {
            haptics.play(HapticEvent.TICK)
            onValueChange(it)
        }
    }

/** Whether the optional soft thud as today lands in the launch animation plays. Off for now. */
internal const val LAUNCH_LANDING_THUD = false
