/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.data

import io.github.davinkaru.anyversary.core.storage.PendingDeletion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * "Delete all moments" and its 10-second Undo. The moments leave at once (so their reminders are
 * cancelled at once); a copy is kept until the Undo expires, and only then purged.
 */
class DeleteAllUndo(private val deletion: PendingDeletion) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var expiry: Job? = null
    private val _pending = MutableStateFlow<Int?>(null)

    /** How many moments were just deleted while the Undo lasts; null otherwise. */
    val pending: StateFlow<Int?> = _pending.asStateFlow()

    /**
     * Deletes every moment and starts the Undo's 10 seconds. Returns whether it worked: when a file
     * can't be saved (a full disk), it doesn't, and the moments are left as they were.
     */
    suspend fun deleteAll(): Boolean {
        val count = try {
            deletion.deleteAll()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Some moments may have gone before the failure: bring them back from the copy.
            try {
                deletion.undo()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Nothing more can be done now: the copy is kept until the next launch.
            }
            return false
        }
        _pending.value = count
        expiry?.cancel()
        expiry = scope.launch {
            delay(UNDO_MILLIS)
            // A copy that can't be thrown away now goes at the next launch (purgeLeftover).
            try {
                deletion.purge()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Kept until the next launch.
            }
            _pending.value = null
        }
        return true
    }

    /**
     * Brings every moment back. Returns whether it worked: when the moments can't be saved (a full
     * disk), the copy and the Undo stay, so it can be tried again until the Undo runs out.
     */
    suspend fun undo(): Boolean {
        try {
            deletion.undo()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return false
        }
        expiry?.cancel()
        _pending.value = null
        return true
    }

    /** At launch: a copy left by a run that ended during the Undo has expired, so it goes. */
    suspend fun purgeLeftover() {
        if (_pending.value == null) deletion.purge()
    }

    companion object {
        const val UNDO_MILLIS: Long = 10_000

        /** The file the copy is kept in while the Undo lasts. Never backed up. */
        const val FILE_NAME: String = "moments-deleted.json"
    }
}
