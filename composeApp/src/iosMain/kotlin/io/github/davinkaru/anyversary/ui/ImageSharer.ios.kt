/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageWriteToSavedPhotosAlbum
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

@Composable
internal actual fun rememberImageSharer(): ImageSharer = remember { IosImageSharer }

@OptIn(ExperimentalForeignApi::class)
private object IosImageSharer : ImageSharer {
    override fun share(png: ByteArray, text: String): Boolean {
        val image = UIImage.imageWithData(png.toNSData()) ?: return false
        val presenter = topViewController() ?: return false
        val sheet = UIActivityViewController(activityItems = listOf(image, text), applicationActivities = null)
        // On iPad the sheet is a popover and needs somewhere to point.
        sheet.popoverPresentationController?.let { popover ->
            popover.sourceView = presenter.view
            presenter.view.bounds.useContents { popover.sourceRect = CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
        }
        presenter.presentViewController(sheet, animated = true, completion = null)
        return true
    }

    override fun save(png: ByteArray, name: String): Boolean {
        val image = UIImage.imageWithData(png.toNSData()) ?: return false
        // Add-only access to Photos (NSPhotoLibraryAddUsageDescription in Info.plist).
        UIImageWriteToSavedPhotosAlbum(image, null, null, null)
        return true
    }

    private fun topViewController(): UIViewController? {
        var top = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun ByteArray.toNSData(): NSData = usePinned { pinned ->
    NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
}

internal actual fun ImageBitmap.encodePng(): ByteArray =
    Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)?.bytes ?: ByteArray(0)
