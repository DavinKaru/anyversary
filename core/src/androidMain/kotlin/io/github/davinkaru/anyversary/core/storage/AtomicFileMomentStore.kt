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
class AtomicFileMomentStore(file: File) : MomentStore {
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
}
