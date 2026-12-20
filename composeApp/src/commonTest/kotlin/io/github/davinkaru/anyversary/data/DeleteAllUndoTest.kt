/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.data

import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.storage.InMemoryMomentStore
import io.github.davinkaru.anyversary.core.storage.PendingDeletion
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The Undo after Delete all waits for someone using assistive technology: held, it doesn't run out;
 * released, it runs out after its full time again. Time is in the test's hands: each wait is a gate
 * the test opens ("the 10 seconds are up"), and everything runs at once, so nothing depends on timing.
 */
class DeleteAllUndoTest {
    private val repository = StoredMomentRepository(InMemoryMomentStore())
    private val deletion = PendingDeletion(repository, InMemoryMomentStore())

    /** The waits started so far, oldest first; completing one ends that wait. */
    private val waits = mutableListOf<CompletableDeferred<Unit>>()
    private val undo = DeleteAllUndo(
        deletion,
        scope = CoroutineScope(Dispatchers.Unconfined),
        wait = { CompletableDeferred<Unit>().also { waits += it }.await() },
    )

    private fun timeIsUp() {
        waits.last().complete(Unit)
    }

    private fun moment(id: String) = Moment(
        id = MomentId(id),
        title = id,
        phrase = id,
        date = LocalDate(2024, 3, 11),
        kind = MomentKind.STARTED,
        owner = Owner.Mine,
        headsUp = HeadsUp.NONE,
    )

    private suspend fun deleteTwo() {
        repository.saveAll(listOf(moment("running"), moment("piano")))
        undo.deleteAll()
        assertEquals(2, undo.pending.value)
    }

    @Test
    fun withoutAssistiveTechnologyTheUndoRunsOut() = runBlocking {
        deleteTwo()
        timeIsUp()
        assertNull(undo.pending.value)
        assertEquals(false, deletion.hasCopy())
    }

    @Test
    fun aHeldUndoDoesNotRunOut() = runBlocking {
        deleteTwo()
        undo.hold()
        timeIsUp()
        assertEquals(2, undo.pending.value, "still offered")
        assertTrue(deletion.hasCopy(), "the copy is kept")
        undo.undo()
        assertEquals(2, repository.list().size)
    }

    @Test
    fun aReleasedUndoRunsOutAfterAFreshFullTime() = runBlocking {
        deleteTwo()
        undo.hold()
        undo.release()
        assertEquals(2, waits.size, "a new wait, from the start")
        assertEquals(2, undo.pending.value)
        timeIsUp()
        assertNull(undo.pending.value)
        assertEquals(false, deletion.hasCopy())
    }
}
