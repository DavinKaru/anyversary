/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * A back stack of [Screen]s held in Compose state. The last screen in the stack is the one showing.
 * The stack is never empty.
 */
@Stable
class Navigator(initial: List<Screen>) {
    private val stack = mutableStateListOf<Screen>().apply {
        addAll(initial.ifEmpty { listOf(Screen.Timeline) })
    }

    /** Which way the stack last moved, so the screen change can slide forward or back. */
    var lastMove: NavigationMove by mutableStateOf(NavigationMove.REPLACE)
        private set

    /** Every screen in the back stack, the one showing last. */
    val screens: List<Screen> get() = stack.toList()

    /** The screen currently showing. */
    val current: Screen get() = stack.last()

    /** Whether [back] has somewhere to go. */
    val canGoBack: Boolean get() = stack.size > 1

    /** Opens [screen] on top of the current one. */
    fun navigate(screen: Screen) {
        lastMove = NavigationMove.FORWARD
        stack.add(screen)
    }

    /** Switches between home tabs in place, without growing the back stack. */
    fun showTab(tab: Screen) {
        require(tab.isHomeTab) { "$tab is not a home tab." }
        lastMove = NavigationMove.REPLACE
        stack[stack.lastIndex] = tab
    }

    /** Swaps the screen showing for [screen] without growing the back stack, as when the moment deck turns a page. */
    fun replaceCurrent(screen: Screen) {
        lastMove = NavigationMove.REPLACE
        stack[stack.lastIndex] = screen
    }

    /** Goes back to the home tab under everything else, as after deleting a moment. */
    fun backToHome() {
        lastMove = NavigationMove.BACK
        while (stack.size > 1 && !stack.last().isHomeTab) stack.removeAt(stack.lastIndex)
        if (!stack.last().isHomeTab) resetTo(Screen.Timeline)
    }

    /** Replaces the whole back stack with [screen], such as the timeline after onboarding. */
    fun resetTo(screen: Screen) {
        lastMove = NavigationMove.REPLACE
        stack.clear()
        stack.add(screen)
    }

    /** Goes back one screen. Returns `false` if already at the root. */
    fun back(): Boolean {
        if (!canGoBack) return false
        lastMove = NavigationMove.BACK
        // removeAt rather than removeLast: List.removeLast is a Java 21 API missing before Android 15.
        stack.removeAt(stack.lastIndex)
        return true
    }

    companion object {
        /** Saves the stack as routes so it survives configuration changes and process death. */
        val Saver = listSaver<Navigator, String>(
            save = { navigator -> navigator.stack.map { it.toRoute() } },
            restore = { routes -> Navigator(routes.map(::screenFromRoute)) },
        )
    }
}

/** Remembers a [Navigator] that starts on [start] (the timeline, or onboarding on first launch). */
@Composable
fun rememberNavigator(start: Screen = Screen.Timeline): Navigator =
    rememberSaveable(saver = Navigator.Saver) { Navigator(listOf(start)) }
