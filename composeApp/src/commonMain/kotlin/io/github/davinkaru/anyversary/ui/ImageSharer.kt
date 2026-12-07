/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * Hands a share card to the rest of the phone. Nothing is sent anywhere by the app itself: the
 * person picks where it goes in the system's own share sheet.
 */
interface ImageSharer {
    /**
     * Opens the system share sheet with [png] and [text], the card's sentence, so people using
     * screen readers get the same words. Returns false if nothing on the phone can share.
     */
    fun share(png: ByteArray, text: String): Boolean

    /** Saves [png] to the phone's photos as [name]. Returns false where the app can't save it directly. */
    fun save(png: ByteArray, name: String): Boolean
}

/**
 * Platform seam: the share sheet and the photo library. Android: a send intent with the image from
 * the app's cache (through a FileProvider), and MediaStore on Android 10 and later. iOS:
 * `UIActivityViewController`, and the photo library (add only).
 */
@Composable
internal expect fun rememberImageSharer(): ImageSharer

/** This image as PNG bytes. */
internal expect fun ImageBitmap.encodePng(): ByteArray
