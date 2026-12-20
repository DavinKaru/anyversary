/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable

/**
 * Feedback goes by email, written in the person's own mail app, or as a rating in the App Store.
 * Anyversary only fills the email in; the person sees all of it and sends it themselves, and it
 * never includes their moments. Nothing here connects to anything.
 */
internal object Feedback {
    /** Where the emails go. */
    const val ADDRESS = "davinkaru.postage556@simplelogin.com"

    /** The App Store's page for writing a review of Anyversary. */
    const val APP_STORE_REVIEW = "https://apps.apple.com/app/id6849059070?action=write-review"

    /**
     * "Report a problem": what happened and what was expected, then the app's version and the phone,
     * under a line saying the person may delete them.
     */
    fun problem(version: String, device: DeviceDetails): MailDraft = MailDraft(
        to = ADDRESS,
        subject = "A problem with Anyversary",
        body = "What happened?\n\n\nWhat did you expect to happen?\n\n\n—\n" +
            "These details help us find the problem. Delete any you’d rather not share.\n" +
            "Anyversary $version\n${device.model}\n${device.system}",
    )

    /**
     * "Send an idea", and "Suggest an illustration" in the pickers: no details about the phone.
     * With [searchedFor] (what the person searched the illustrations for), the idea starts with it.
     */
    fun idea(searchedFor: String = ""): MailDraft {
        val searched = searchedFor.trim()
        return MailDraft(
            to = ADDRESS,
            subject = "An idea for Anyversary",
            body = if (searched.isEmpty()) {
                "My idea:\n\n\nIf it’s an illustration, what would it show, and what kind of moment is it for?\n"
            } else {
                "My idea: an illustration of “$searched”.\n\nWhat would it show, and what kind of moment is it for?\n"
            },
        )
    }
}

/** An email for the person's mail app to open, ready for them to read, change and send. */
internal data class MailDraft(val to: String, val subject: String, val body: String) {
    /**
     * As a `mailto:` link (RFC 6068): the subject and body percent-encoded as UTF-8, with line
     * breaks as CRLF.
     */
    fun toMailto(): String =
        "mailto:$to?subject=${percentEncode(subject)}&body=${percentEncode(body.replace("\r\n", "\n").replace("\n", "\r\n"))}"
}

/** The phone, for "Report a problem": its model ("iPhone17,3", "Google Pixel 9") and system ("iOS 27.2"). */
internal data class DeviceDetails(val model: String, val system: String)

/** Platform seam: the phone's model and system version, read on the device only. */
internal expect fun deviceDetails(): DeviceDetails

/**
 * Platform seam: where "Rate Anyversary" goes, or null where the app isn't in a store yet (Android,
 * for now), and the row isn't shown.
 */
internal expect val storeReviewLink: String?

/** Hands an email to the person's mail app. */
internal fun interface MailOpener {
    /** Opens [draft] in the mail app; calls [onNoMailApp] (on the main thread) if there isn't one. */
    fun compose(draft: MailDraft, onNoMailApp: () -> Unit)
}

/**
 * Platform seam: the mail app. Android: a `SENDTO` intent with the draft's parts. iOS: the
 * `mailto:` link through `UIApplication.openURL`, which reports when nothing can take it.
 */
@Composable
internal expect fun rememberMailOpener(): MailOpener

/**
 * Platform seam: says [text] to the screen reader, if one is on ("Copied"). iOS: an accessibility
 * announcement. Android: the view's announcement.
 */
@Composable
internal expect fun rememberAnnouncer(): (String) -> Unit

/** Platform seam: puts plain text on the clipboard ("Copy the address"). */
@Composable
internal expect fun rememberTextCopier(): (String) -> Unit

/** Percent-encodes [text] for a link's query, as UTF-8: everything but letters, digits and `-._~`. */
internal fun percentEncode(text: String): String = buildString {
    for (byte in text.encodeToByteArray()) {
        val b = byte.toInt() and 0xFF
        val c = b.toChar()
        if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in "-._~") {
            append(c)
        } else {
            append('%')
            append(HEX[b shr 4])
            append(HEX[b and 0x0F])
        }
    }
}

private const val HEX = "0123456789ABCDEF"
