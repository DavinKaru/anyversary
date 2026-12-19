/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.data

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.storage.InMemoryMomentStore
import io.github.davinkaru.anyversary.core.storage.MomentStore
import io.github.davinkaru.anyversary.core.storage.MomentStoreException
import io.github.davinkaru.anyversary.core.storage.MomentsFile
import io.github.davinkaru.anyversary.core.storage.PendingDeletion
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import kotlinx.datetime.LocalDate
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** A full disk: deleting, undoing and resetting say they didn't work, and change nothing. */
class MomentSavesTest {
    /** A file that reads, and whose saves fail while [full] is set. */
    private class Disk(var text: String? = null, var full: Boolean = false) : MomentStore {
        override suspend fun read(): String? = text
        override suspend fun write(text: String) {
            if (full) throw MomentStoreException("Couldn't save the file: the disk is full.")
            this.text = text
        }
    }

    private val moment = Moment(
        id = MomentId("m"),
        title = "My first marathon",
        phrase = null,
        date = LocalDate(2016, 12, 20),
        kind = MomentKind.ACHIEVED,
        owner = Owner.Mine,
        countingIn = setOf(CountingUnit.DAYS, CountingUnit.YEARS),
        headsUp = HeadsUp.NONE,
    )

    /** Runs a block that never suspends: the files are in memory. */
    private fun runInMemory(block: suspend () -> Unit) {
        var result: Result<Unit>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        assertNotNull(result, "The block suspended.").getOrThrow()
    }

    @Test
    fun deleteAllOnAFullDiskSaysSoAndKeepsTheMoments() = runInMemory {
        val disk = Disk(MomentsFile.encode(listOf(moment)))
        val moments = StoredMomentRepository(disk)
        val copy = Disk(full = true)
        val deletion = DeleteAllUndo(PendingDeletion(moments, copy))

        assertFalse(deletion.deleteAll())
        assertEquals(listOf(moment), moments.list())
        assertNull(deletion.pending.value)
    }

    @Test
    fun undoOnAFullDiskSaysSo() = runInMemory {
        val disk = Disk()
        val moments = StoredMomentRepository(disk)
        val copy = InMemoryMomentStore(MomentsFile.encode(listOf(moment)))
        disk.full = true
        val deletion = DeleteAllUndo(PendingDeletion(moments, copy))

        assertFalse(deletion.undo())
        // The copy is kept, so the moments can still come back.
        assertEquals(MomentsFile.encode(listOf(moment)), copy.text)
    }

    @Test
    fun aResetOnAFullDiskSaysSoAndKeepsTheMoments() = runInMemory {
        val disk = Disk(MomentsFile.encode(listOf(moment)))
        val moments = StoredMomentRepository(disk)
        disk.full = true

        assertFalse(moments.trySaveAll(listOf(moment.copy(countingIn = null))))
        assertEquals(listOf(moment), moments.list())
    }
}
