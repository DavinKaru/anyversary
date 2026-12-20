/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.storage

import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Keeps the moments file on the phone with Android's [AtomicFile]: a write either completes or
 * leaves the previous file untouched, even if the app is killed halfway.
 *
 * Blocking; call from a background thread (the app wraps every call in a lock on a background dispatcher).
 */
class AtomicFileMomentStore(private val file: File) : MomentStore {
    private val atomicFile = AtomicFile(file)

    override suspend fun read(): String? = try {
        atomicFile.readFully().decodeToString()
    } catch (e: FileNotFoundException) {
        null // Nothing saved yet.
    }

    override suspend fun write(text: String) {
        val out = atomicFile.startWrite()
        try {
            out.write(text.encodeToByteArray())
            atomicFile.finishWrite(out)
        } catch (e: IOException) {
            atomicFile.failWrite(out)
            throw e
        }
    }

    /**
     * A rename within the moments file's own folder: atomic. The name is checked as free first;
     * nothing else writes in this folder, and the app makes one call at a time, so it stays free.
     */
    override suspend fun setAside(baseName: String): String {
        val folder = file.parentFile ?: throw MomentStoreException("The moments file has no folder.")
        if (!file.exists()) throw MomentStoreException("There's no moments file to set aside.")
        val name = setAsideName(baseName) { File(folder, it).exists() }
        if (!file.renameTo(File(folder, name))) throw MomentStoreException("Couldn't set the moments file aside as $name.")
        return name
    }

    override suspend fun putBack(name: String) {
        val folder = file.parentFile ?: throw MomentStoreException("The moments file has no folder.")
        if (file.exists()) throw MomentStoreException("A moments file is in the way; not putting $name back over it.")
        if (!File(folder, name).renameTo(file)) throw MomentStoreException("Couldn't put $name back.")
    }
}
