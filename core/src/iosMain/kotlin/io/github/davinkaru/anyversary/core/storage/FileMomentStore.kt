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
import platform.Foundation.NSData
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.dataWithContentsOfURL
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
 * never go to cloud backup. The export file is the person's own backup.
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
            val data = NSData.dataWithContentsOfURL(url, options = 0u, error = error.ptr)
                ?: throw MomentStoreException("Couldn't read the moments file: ${error.value?.localizedDescription}")
            // Bytes that aren't text are a damaged file, as Android reads them, so they can be set aside.
            NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
                ?: throw MomentsFileException(MomentsFileException.Problem.DAMAGED, "The moments file isn't UTF-8 text.")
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

    /**
     * A move within the moments file's own folder, which on one volume is an atomic rename and
     * never replaces another file. The file set aside stays out of backups, as the moments file is.
     */
    override suspend fun setAside(baseName: String): String {
        val manager = NSFileManager.defaultManager
        val folder = url.URLByDeletingLastPathComponent ?: throw MomentStoreException("The moments file has no folder.")
        val path = url.path
        if (path == null || !manager.fileExistsAtPath(path)) throw MomentStoreException("There's no moments file to set aside.")
        val name = setAsideName(baseName) { candidate -> folder.URLByAppendingPathComponent(candidate)?.path?.let { manager.fileExistsAtPath(it) } ?: false }
        val target = folder.URLByAppendingPathComponent(name) ?: throw MomentStoreException("Couldn't name the file set aside.")
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            if (!manager.moveItemAtURL(url, toURL = target, error = error.ptr)) {
                throw MomentStoreException("Couldn't set the moments file aside: ${error.value?.localizedDescription}")
            }
        }
        target.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
        return name
    }

    override suspend fun putBack(name: String) {
        val folder = url.URLByDeletingLastPathComponent ?: throw MomentStoreException("The moments file has no folder.")
        val aside = folder.URLByAppendingPathComponent(name) ?: throw MomentStoreException("Couldn't find $name.")
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            // Fails rather than replacing, if a moments file has appeared in the meantime.
            if (!NSFileManager.defaultManager.moveItemAtURL(aside, toURL = url, error = error.ptr)) {
                throw MomentStoreException("Couldn't put $name back: ${error.value?.localizedDescription}")
            }
        }
        url.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
    }
}
