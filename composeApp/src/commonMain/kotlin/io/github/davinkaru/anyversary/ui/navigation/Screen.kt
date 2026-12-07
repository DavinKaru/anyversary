/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.navigation

import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import kotlinx.datetime.LocalDate

/**
 * Every screen in the app. Navigation is plain state: a back stack of these, held by
 * [Navigator]. No navigation library.
 */
sealed interface Screen {
    /** Home, on the Timeline tab. */
    data object Timeline : Screen

    /** Home, on the Tiles tab. */
    data object Tiles : Screen

    /** One moment's card, in the deck of every moment. */
    data class Moment(val id: MomentId) : Screen

    /** One moment's settings: its answers, illustration, heads-up, milestones and colour. */
    data class MomentSettings(val id: MomentId) : Screen

    /** The welcome screens, on first launch only. */
    data object Onboarding : Screen

    /**
     * Adding a new moment.
     *
     * @property kind the kind already chosen (a quick-start chip on the empty timeline), if any.
     */
    data class AddMoment(val kind: MomentKind? = null) : Screen

    /**
     * A milestone being celebrated, or a remembrance day.
     *
     * @property momentId the moment it's for, when known (a tapped notification).
     */
    data class Celebration(val momentId: MomentId? = null) : Screen

    /**
     * The share card for a moment: its milestone on [date], or, with no date, the count today.
     */
    data class Share(val momentId: MomentId, val date: LocalDate? = null) : Screen

    /** Settings. */
    data object Settings : Screen

    /** Settings › Milestones: the default milestone choices. */
    data object MilestoneSettings : Screen

    /** Whether this screen is one of the home tabs. */
    val isHomeTab: Boolean get() = this == Timeline || this == Tiles
}

/** A string form of a [Screen], so the back stack survives process death. */
internal fun Screen.toRoute(): String = when (this) {
    Screen.Timeline -> "timeline"
    Screen.Tiles -> "tiles"
    is Screen.Moment -> "moment/${id.value}"
    is Screen.MomentSettings -> "moment-settings/${id.value}"
    Screen.Onboarding -> "onboarding"
    is Screen.AddMoment -> kind?.let { "add/${it.name.lowercase()}" } ?: "add"
    is Screen.Celebration -> momentId?.let { "celebration/${it.value}" } ?: "celebration"
    is Screen.Share -> "share/${momentId.value}" + (date?.let { "/$it" } ?: "")
    Screen.Settings -> "settings"
    Screen.MilestoneSettings -> "settings/milestones"
}

/** The [Screen] for a route made by [toRoute]; unknown routes fall back to the timeline. */
internal fun screenFromRoute(route: String): Screen = when {
    route == "tiles" -> Screen.Tiles
    route.startsWith("moment/") -> Screen.Moment(MomentId(route.removePrefix("moment/")))
    route.startsWith("moment-settings/") -> Screen.MomentSettings(MomentId(route.removePrefix("moment-settings/")))
    route == "onboarding" -> Screen.Onboarding
    route == "add" -> Screen.AddMoment()
    route.startsWith("add/") -> Screen.AddMoment(MomentKind.entries.firstOrNull { it.name.lowercase() == route.removePrefix("add/") })
    route == "celebration" -> Screen.Celebration()
    route.startsWith("celebration/") -> Screen.Celebration(MomentId(route.removePrefix("celebration/")))
    route.startsWith("share/") -> route.removePrefix("share/").split("/").let { parts ->
        Screen.Share(MomentId(parts[0]), parts.getOrNull(1)?.let { runCatching { LocalDate.parse(it) }.getOrNull() })
    }
    route == "settings" -> Screen.Settings
    route == "settings/milestones" -> Screen.MilestoneSettings
    else -> Screen.Timeline
}
