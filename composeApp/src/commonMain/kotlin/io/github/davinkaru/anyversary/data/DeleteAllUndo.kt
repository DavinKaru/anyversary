/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.data

import io.github.davinkaru.anyversary.core.storage.PendingDeletion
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
 * cancelled at once); a copy is kept until the Undo expires, and only then purged. While assistive
 * technology is on, the Undo is [hold]-ed: someone moving through the screen one item at a time
 * can't be held to 10 seconds (WCAG 2.2.1), so it waits until they [release] it by leaving home.
 * [scope] and [wait] are for tests.
 */
class DeleteAllUndo(
    private val deletion: PendingDeletion,
    private val undoMillis: Long = UNDO_MILLIS,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val wait: suspend (Long) -> Unit = { delay(it) },
) {
    private var expiry: Job? = null
    private val _pending = MutableStateFlow<Int?>(null)

    /** How many moments were just deleted while the Undo lasts; null otherwise. */
    val pending: StateFlow<Int?> = _pending.asStateFlow()

    /** Deletes every moment and starts the Undo's 10 seconds. */
    suspend fun deleteAll() {
        val count = deletion.deleteAll()
        _pending.value = count
        startExpiry()
    }

    /** Stops the Undo running out, while assistive technology is on. */
    fun hold() {
        if (_pending.value == null) return
        expiry?.cancel()
        expiry = null
    }

    /** Lets a held Undo run out again, with its full time from now. Nothing if it isn't held. */
    fun release() {
        if (_pending.value == null || expiry != null) return
        startExpiry()
    }

    private fun startExpiry() {
        expiry?.cancel()
        expiry = scope.launch {
            wait(undoMillis)
            deletion.purge()
            _pending.value = null
        }
    }

    /** Brings every moment back. */
    suspend fun undo() {
        expiry?.cancel()
        deletion.undo()
        _pending.value = null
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
