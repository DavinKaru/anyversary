/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.navigation

import io.github.davinkaru.anyversary.core.moment.MomentId

/**
 * Every screen in the app. Navigation is plain state: a back stack of these, held by
 * [Navigator]. No navigation library.
 */
sealed interface Screen {
    /** Home, on the Timeline tab. */
    data object Timeline : Screen

    /** Home, on the Tiles tab. */
    data object Tiles : Screen

    /** One moment, in detail. */
    data class Moment(val id: MomentId) : Screen

    /** Adding a new moment. */
    data object AddMoment : Screen

    /**
     * A milestone being celebrated, or a remembrance day.
     *
     * @property momentId the moment it's for, when known (a tapped notification).
     */
    data class Celebration(val momentId: MomentId? = null) : Screen

    /** Settings. */
    data object Settings : Screen

    /** Whether this screen is one of the home tabs. */
    val isHomeTab: Boolean get() = this == Timeline || this == Tiles
}

/** A string form of a [Screen], so the back stack survives process death. */
internal fun Screen.toRoute(): String = when (this) {
    Screen.Timeline -> "timeline"
    Screen.Tiles -> "tiles"
    is Screen.Moment -> "moment/${id.value}"
    Screen.AddMoment -> "add"
    is Screen.Celebration -> momentId?.let { "celebration/${it.value}" } ?: "celebration"
    Screen.Settings -> "settings"
}

/** The [Screen] for a route made by [toRoute]; unknown routes fall back to the timeline. */
internal fun screenFromRoute(route: String): Screen = when {
    route == "tiles" -> Screen.Tiles
    route.startsWith("moment/") -> Screen.Moment(MomentId(route.removePrefix("moment/")))
    route == "add" -> Screen.AddMoment
    route == "celebration" -> Screen.Celebration()
    route.startsWith("celebration/") -> Screen.Celebration(MomentId(route.removePrefix("celebration/")))
    route == "settings" -> Screen.Settings
    else -> Screen.Timeline
}
