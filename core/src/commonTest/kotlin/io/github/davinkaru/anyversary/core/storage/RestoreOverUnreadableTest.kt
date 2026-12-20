/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.storage

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.testing.runSuspend
import io.github.davinkaru.anyversary.core.testing.suspendTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Restoring a saved copy when the moments here can't be read: the old file is kept, never overwritten. */
class RestoreOverUnreadableTest {
    private val damaged = "{\"format\": \"anyversary-moments\", \"version\": 1, \"moments\": [{\"id\": "
    private val today = LocalDate(2026, 12, 20)

    private fun moment(id: String) = Moment(
        id = MomentId(id),
        title = "Moment $id",
        phrase = null,
        date = LocalDate(2024, 3, 11),
        kind = MomentKind.OTHER,
        owner = Owner.Mine,
        countingIn = setOf(CountingUnit.DAYS, CountingUnit.YEARS),
        headsUp = HeadsUp.NONE,
    )

    @Test
    fun `a restore sets the unreadable file aside byte for byte - then the copy is the moments`() = suspendTest {
        val store = InMemoryMomentStore(damaged)
        val repository = StoredMomentRepository(store) { today }

        repository.saveAll(listOf(moment("a"), moment("b")))

        assertEquals(mapOf("moments.unreadable-2026-12-20.json" to damaged), store.asideFiles)
        assertEquals(listOf("a", "b"), StoredMomentRepository(store).list().map { it.id.value })
    }

    @Test
    fun `a second file set aside the same day gets a counter - never overwriting the first`() = suspendTest {
        val store = InMemoryMomentStore(damaged)
        store.asideFiles["moments.unreadable-2026-12-20.json"] = "an earlier one"
        StoredMomentRepository(store) { today }.saveAll(listOf(moment("a")))

        assertEquals("an earlier one", store.asideFiles["moments.unreadable-2026-12-20.json"])
        assertEquals(damaged, store.asideFiles["moments.unreadable-2026-12-20-2.json"])
    }

    @Test
    fun `if the file can't be set aside - the restore fails and nothing changes`() {
        val inner = InMemoryMomentStore(damaged)
        val store = object : MomentStore by inner {
            override suspend fun setAside(baseName: String): String = throw MomentStoreException("The rename failed.")
        }
        val repository = StoredMomentRepository(store) { today }

        assertFailsWith<MomentStoreException> { runSuspend { repository.saveAll(listOf(moment("a"))) } }
        assertEquals(damaged, inner.text)
        assertTrue(inner.asideFiles.isEmpty())
    }

    @Test
    fun `if the copy can't be written - the old file is put back and nothing changes`() {
        val inner = InMemoryMomentStore(damaged)
        val store = object : MomentStore by inner {
            override suspend fun write(text: String): Unit = throw MomentStoreException("The phone is full.")
        }
        val repository = StoredMomentRepository(store) { today }

        assertFailsWith<MomentStoreException> { runSuspend { repository.saveAll(listOf(moment("a"))) } }
        assertEquals(damaged, inner.text)
        assertTrue(inner.asideFiles.isEmpty())
    }

    @Test
    fun `a file from a newer version is left where it is - never set aside`() {
        val newer = "{\"format\": \"anyversary-moments\", \"version\": 99, \"moments\": []}"
        val store = InMemoryMomentStore(newer)
        val repository = StoredMomentRepository(store) { today }

        val problem = assertFailsWith<MomentsFileException> { runSuspend { repository.saveAll(listOf(moment("a"))) } }
        assertEquals(MomentsFileException.Problem.NEWER_VERSION, problem.problem)
        assertEquals(newer, store.text)
        assertTrue(store.asideFiles.isEmpty())
    }

    @Test
    fun `a readable file is merged into - nothing is set aside`() = suspendTest {
        val store = InMemoryMomentStore()
        val repository = StoredMomentRepository(store) { today }
        repository.add(moment("a"))
        repository.saveAll(listOf(moment("b")))

        assertTrue(store.asideFiles.isEmpty())
        assertEquals(listOf("a", "b"), repository.list().map { it.id.value })
    }

    @Test
    fun `following an unreadable file says so - then hears the moments once restored`() = suspendTest {
        val store = InMemoryMomentStore(damaged)
        val repository = StoredMomentRepository(store) { today }
        var heard: List<Moment>? = null
        var problem: MomentsFileException? = null

        repository.follow(listener = { heard = it }, onUnreadable = { problem = it })
        assertEquals(MomentsFileException.Problem.DAMAGED, problem?.problem)
        assertNull(heard)

        repository.saveAll(listOf(moment("a")))
        assertEquals(listOf("a"), heard?.map { it.id.value })
    }

    @Test
    fun `set-aside names count up from the plain one`() {
        assertEquals("x.json", setAsideName("x") { false })
        assertEquals("x-3.json", setAsideName("x") { it == "x.json" || it == "x-2.json" })
    }
}
