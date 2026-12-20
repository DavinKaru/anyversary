/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.Foundation.NSAttributedString
import platform.Foundation.NSProcessInfo
import platform.Foundation.create
import platform.Foundation.NSURL
import platform.UIKit.UIAccessibilityAnnouncementNotification
import platform.UIKit.UIAccessibilityPostNotification
import platform.UIKit.UIAccessibilitySpeechAttributeQueueAnnouncement
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.UIKit.UIPasteboard
import platform.posix.uname
import platform.posix.utsname

/**
 * The model identifier ("iPhone17,3"; Apple offers no marketing name) and "iOS 27.2". On the
 * simulator, the model it simulates.
 */
@OptIn(ExperimentalForeignApi::class)
internal actual fun deviceDetails(): DeviceDetails {
    val device = UIDevice.currentDevice
    val simulated = NSProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"] as? String
    val model = simulated ?: memScoped {
        val system = alloc<utsname>()
        uname(system.ptr)
        system.machine.toKString()
    }
    return DeviceDetails(model.ifEmpty { device.model }, "${device.systemName} ${device.systemVersion}")
}

/**
 * A VoiceOver announcement, queued so whatever VoiceOver is saying (such as the button that changed
 * as it was tapped) doesn't cut it short. Nothing happens without VoiceOver.
 */
@Composable
internal actual fun rememberAnnouncer(): (String) -> Unit = remember {
    { text ->
        val queued = NSAttributedString.create(
            string = text,
            attributes = mapOf<Any?, Any?>(UIAccessibilitySpeechAttributeQueueAnnouncement to true),
        )
        UIAccessibilityPostNotification(UIAccessibilityAnnouncementNotification, queued)
    }
}

/** The general pasteboard. */
@Composable
internal actual fun rememberTextCopier(): (String) -> Unit = remember {
    { text -> UIPasteboard.generalPasteboard.string = text }
}

internal actual val storeReviewLink: String? = Feedback.APP_STORE_REVIEW

/**
 * The `mailto:` link through `UIApplication.openURL`, which opens Mail or the person's default mail
 * app. Its completion handler runs on the main queue and says whether anything took the link: with
 * no mail app, nothing does. No entitlement is needed, and none is added.
 */
@Composable
internal actual fun rememberMailOpener(): MailOpener = remember {
    MailOpener { draft, onNoMailApp ->
        val url = NSURL.URLWithString(draft.toMailto())
        if (url == null) {
            onNoMailApp()
            return@MailOpener
        }
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any?>()) { opened ->
            if (!opened) onNoMailApp()
        }
    }
}
