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
}
