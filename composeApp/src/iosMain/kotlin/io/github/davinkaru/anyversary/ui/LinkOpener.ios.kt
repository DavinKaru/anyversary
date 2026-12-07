/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

/**
 * iOS: `UIApplication.openURL`, which hands the link to Safari or the person's default browser. No
 * network entitlement is needed, and none is added.
 */
@Composable
internal actual fun rememberLinkOpener(): LinkOpener = remember {
    LinkOpener { url ->
        if (!isOpenableLink(url)) return@LinkOpener false
        val nsUrl = NSURL.URLWithString(url) ?: return@LinkOpener false
        UIApplication.sharedApplication.openURL(nsUrl, options = emptyMap<Any?, Any?>(), completionHandler = null)
        true
    }
}
