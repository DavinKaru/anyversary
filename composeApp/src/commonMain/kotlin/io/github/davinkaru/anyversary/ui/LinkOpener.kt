/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable

/**
 * Opens a fact's or a quote's source in the system browser. Anyversary itself never connects to the
 * internet; the browser does, and only when the person taps "Learn more on Wikipedia" or "View
 * source on Wikiquote".
 */
fun interface LinkOpener {
    /** Opens [url] (https only). Returns false if nothing on the phone can open it. */
    fun open(url: String): Boolean
}

/** Only web links to the sources the app ships with, never anything else. */
internal fun isOpenableLink(url: String): Boolean = url.startsWith("https://")

/**
 * Platform seam: the system browser. Android: a view intent, so the person's default browser
 * opens it. iOS: `UIApplication.openURL`, which opens Safari or the default browser.
 */
@Composable
internal expect fun rememberLinkOpener(): LinkOpener
