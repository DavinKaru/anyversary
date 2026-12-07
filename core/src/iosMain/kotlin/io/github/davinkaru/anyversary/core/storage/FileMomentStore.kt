/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.storage

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.writeToURL

/**
 * Keeps the moments file on an iPhone at [url]. Writes are atomic: Foundation writes a temporary
 * file and swaps it in, so an interrupted write leaves the previous file untouched.
 *
 * The file is excluded from iCloud and computer backups, matching the Android rule that moments
 * never go to cloud backup (docs/DECISIONS.md § 14). The export file is the person's own backup.
 *
 * Blocking; call from a background thread (the app wraps every call in a lock on a background dispatcher).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class FileMomentStore(private val url: NSURL) : MomentStore {

    override suspend fun read(): String? {
        val path = url.path ?: return null
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return null // Nothing saved yet.
        return memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            val text = NSString.create(contentsOfURL = url, encoding = NSUTF8StringEncoding, error = error.ptr)
                ?: throw MomentStoreException("Couldn't read the moments file: ${error.value?.localizedDescription}")
            text.toString()
        }
    }

    override suspend fun write(text: String) {
        val data = NSString.create(string = text).dataUsingEncoding(NSUTF8StringEncoding)
            ?: throw MomentStoreException("Couldn't encode the moments file.")
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            url.URLByDeletingLastPathComponent?.let { folder ->
                NSFileManager.defaultManager.createDirectoryAtURL(
                    folder,
                    withIntermediateDirectories = true,
                    attributes = null,
                    error = error.ptr,
                )
            }
            if (!data.writeToURL(url, options = NSDataWritingAtomic, error = error.ptr)) {
                throw MomentStoreException("Couldn't save the moments file: ${error.value?.localizedDescription}")
            }
            // An atomic write replaces the file, so set this again every time.
            url.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
        }
    }
}
