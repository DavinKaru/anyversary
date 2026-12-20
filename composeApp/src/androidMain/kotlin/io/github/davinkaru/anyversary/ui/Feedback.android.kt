/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/** "Google Pixel 9" and "Android 16". */
internal actual fun deviceDetails(): DeviceDetails {
    val maker = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercaseChar() }
    val model = Build.MODEL.orEmpty()
    val name = if (maker.isEmpty() || model.startsWith(maker, ignoreCase = true)) model else "$maker $model"
    return DeviceDetails(name, "Android ${Build.VERSION.RELEASE}")
}

/** The view's announcement, for TalkBack; nothing happens without it. */
@Composable
internal actual fun rememberAnnouncer(): (String) -> Unit {
    val view = LocalView.current
    return remember(view) {
        @Suppress("DEPRECATION") // Still the one way to announce something that isn't on screen as a change.
        { text -> view.announceForAccessibility(text) }
    }
}

/** The system clipboard (Android 13 and later say so themselves). */
@Composable
internal actual fun rememberTextCopier(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Anyversary", text))
        }
    }
}

/** Anyversary isn't in an Android store yet, so there's nowhere to rate it. */
internal actual val storeReviewLink: String? = null

/**
 * A `SENDTO` intent for the person's mail app: the address in the `mailto:` link, and the subject
 * and body both in the link and as extras, since mail apps read one or the other (the address only
 * once, or some apps show it twice). No `INTERNET` permission is needed, and none is added. If
 * nothing can take it, the person is told.
 */
@Composable
internal actual fun rememberMailOpener(): MailOpener {
    val context = LocalContext.current
    return remember(context) {
        MailOpener { draft, onNoMailApp ->
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(draft.toMailto()))
                .putExtra(Intent.EXTRA_SUBJECT, draft.subject)
                .putExtra(Intent.EXTRA_TEXT, draft.body)
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                onNoMailApp()
            } catch (_: SecurityException) {
                // A mail app that won't take it from us: as good as none.
                onNoMailApp()
            }
        }
    }
}
