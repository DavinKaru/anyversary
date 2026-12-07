/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Android: a view intent for the person's default browser. No `INTERNET` permission is needed, and
 * none is added; the browser makes the connection. Some phones (F-Droid setups without a browser)
 * can't open links, so this reports false rather than crashing.
 */
@Composable
internal actual fun rememberLinkOpener(): LinkOpener {
    val context = LocalContext.current
    return remember(context) {
        LinkOpener { url ->
            if (!isOpenableLink(url)) return@LinkOpener false
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }
}
