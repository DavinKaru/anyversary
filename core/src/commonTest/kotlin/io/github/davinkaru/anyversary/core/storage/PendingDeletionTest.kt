/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.storage

import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.testing.suspendTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

class PendingDeletionTest {
    private fun moment(id: String) = Moment(
        id = MomentId(id),
        title = id.replaceFirstChar { it.uppercaseChar() },
        phrase = id,
        date = LocalDate(2024, 3, 11),
        kind = MomentKind.STARTED,
        owner = Owner.Mine,
        headsUp = HeadsUp.NONE,
    )

    private val all = listOf(moment("running"), moment("piano"), moment("pottery"))

    @Test
    fun `undo brings every moment back`() = suspendTest {
        val repository = StoredMomentRepository(InMemoryMomentStore())
        repository.saveAll(all)
        val deletion = PendingDeletion(repository, InMemoryMomentStore())
        assertEquals(3, deletion.deleteAll())
        assertEquals(emptyList(), repository.list())
        assertTrue(deletion.hasCopy())
        assertEquals(3, deletion.undo())
        assertEquals(all.map { it.id }.toSet(), repository.list().map { it.id }.toSet())
        assertFalse(deletion.hasCopy())
    }

    @Test
    fun `once purged they're gone for good`() = suspendTest {
        val repository = StoredMomentRepository(InMemoryMomentStore())
        repository.saveAll(all)
        val deletion = PendingDeletion(repository, InMemoryMomentStore())
        deletion.deleteAll()
        deletion.purge()
        assertFalse(deletion.hasCopy())
        assertEquals(0, deletion.undo())
        assertEquals(emptyList(), repository.list())
    }

    /** A moments file whose [failOn]th save from now fails, as on a full disk. */
    private class FailingStore(var text: String? = null) : MomentStore {
        private var saves = 0
        var failOn = 0
            set(value) {
                field = value
                saves = 0 // Counted from now.
            }
        override suspend fun read(): String? = text
        override suspend fun write(text: String) {
            saves++
            if (saves == failOn) throw MomentStoreException("Couldn't save the moments file: the disk is full.")
            this.text = text
        }
    }

    @Test
    fun `a delete all that fails to save deletes all or nothing`() = suspendTest {
        for (failOn in 1..all.size) {
            val store = FailingStore()
            StoredMomentRepository(store).saveAll(all)
            store.failOn = failOn
            val copy = InMemoryMomentStore()
            try {
                PendingDeletion(StoredMomentRepository(store), copy).deleteAll()
            } catch (e: MomentStoreException) {
                // The failure itself is the caller's to report.
            }
            // What's on disk, read afresh: every moment, or none with every one in the copy.
            val left = StoredMomentRepository(store).list()
            when {
                left.size == all.size -> Unit
                left.isEmpty() -> assertEquals(all.map { it.id }.toSet(), MomentsFile.decode(copy.text!!).map { it.id }.toSet())
                else -> fail("Save $failOn failed and left ${left.size} of ${all.size} moments.")
            }
        }
    }

    @Test
    fun `the copy isn't thrown away while its moments are still here`() = suspendTest {
        val store = FailingStore()
        val repository = StoredMomentRepository(store)
        repository.saveAll(all)
        store.failOn = 1
        val deletion = PendingDeletion(repository, InMemoryMomentStore())
        try {
            deletion.deleteAll()
        } catch (e: MomentStoreException) {
        }
        // As at the next launch: the copy is left over, and the moments weren't deleted.
        deletion.purge()
        assertTrue(deletion.hasCopy())
        assertEquals(all.map { it.id }, StoredMomentRepository(store).list().map { it.id })
    }
}
