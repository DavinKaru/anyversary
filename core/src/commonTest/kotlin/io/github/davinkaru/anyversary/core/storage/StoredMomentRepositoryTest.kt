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
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.Test

class StoredMomentRepositoryTest {

    private fun moment(id: String, title: String = "Moment $id") = Moment(
        id = MomentId(id),
        title = title,
        phrase = null,
        date = LocalDate(2024, 3, 11),
        kind = MomentKind.OTHER,
        owner = Owner.Mine,
        countingIn = setOf(CountingUnit.DAYS, CountingUnit.YEARS),
        headsUp = HeadsUp.NONE,
    )

    private val store = InMemoryMomentStore()
    private val repository = StoredMomentRepository(store)

    /** A fresh repository over the same store, as after the app restarts. */
    private fun reopened() = StoredMomentRepository(store)

    @Test
    fun `nothing saved yet means no moments - and nothing is written`() = suspendTest {
        assertEquals(emptyList<Moment>(), repository.list())
        assertNull(store.text)
    }

    @Test
    fun `added moments are saved and survive a restart - in order`() = suspendTest {
        repository.add(moment("a"))
        repository.add(moment("b"))

        assertEquals(listOf("a", "b"), reopened().list().map { it.id.value })
        assertEquals(moment("b"), reopened().get(MomentId("b")))
        assertNull(reopened().get(MomentId("c")))
    }

    @Test
    fun `adding an existing id fails and changes nothing`() = suspendTest {
        repository.add(moment("a"))
        val before = store.text
        assertFailsWith<IllegalArgumentException> { runSuspend { repository.add(moment("a", "Again")) } }
        assertEquals(before, store.text)
    }

    @Test
    fun `updates replace the moment in place`() = suspendTest {
        repository.add(moment("a"))
        repository.add(moment("b"))
        repository.update(moment("a", "Renamed"))

        assertEquals(listOf("Renamed", "Moment b"), reopened().list().map { it.title })
        assertFailsWith<IllegalArgumentException> { runSuspend { repository.update(moment("missing")) } }
    }

    @Test
    fun `deletes remove the moment`() = suspendTest {
        repository.add(moment("a"))
        repository.add(moment("b"))

        assertTrue(repository.delete(MomentId("a")))
        assertFalse(repository.delete(MomentId("a")))
        assertEquals(listOf("b"), reopened().list().map { it.id.value })
    }

    @Test
    fun `saving several adds new ones and replaces matching ids - deleting nothing`() = suspendTest {
        repository.add(moment("a"))
        repository.add(moment("b"))
        repository.saveAll(listOf(moment("b", "Imported b"), moment("c")))

        assertEquals(
            listOf("Moment a", "Imported b", "Moment c"),
            reopened().list().map { it.title },
        )
    }

    @Test
    fun `listeners hear the current moments - then every change - until cancelled`() = suspendTest {
        repository.add(moment("a"))
        val heard = mutableListOf<List<String>>()
        val subscription = repository.observe { moments -> heard += moments.map { it.id.value } }

        repository.add(moment("b"))
        repository.delete(MomentId("a"))
        subscription.cancel()
        repository.add(moment("c"))

        assertEquals(listOf(listOf("a"), listOf("a", "b"), listOf("b")), heard)
    }

    @Test
    fun `a damaged file is never overwritten`() {
        val damaged = "{\"format\": \"anyversary-moments\", \"version\": 1, \"moments\": [{\"id\": "
        val store = InMemoryMomentStore(damaged)
        val repository = StoredMomentRepository(store)

        assertFailsWith<MomentsFileException> { runSuspend { repository.list() } }
        assertFailsWith<MomentsFileException> { runSuspend { repository.add(moment("a")) } }
        assertFailsWith<MomentsFileException> { runSuspend { repository.observe { } } }
        assertEquals(damaged, store.text)
    }

    @Test
    fun `what is saved is a version-stamped moments file`() = suspendTest {
        repository.add(moment("a"))
        assertEquals(listOf(moment("a")), MomentsFile.decode(store.text!!))
        assertTrue(store.text!!.contains("\"version\": ${MomentsFile.CURRENT_VERSION}"))
    }
}
