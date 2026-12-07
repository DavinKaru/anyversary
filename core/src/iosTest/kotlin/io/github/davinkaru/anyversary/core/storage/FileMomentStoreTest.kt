/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

@file:OptIn(ExperimentalForeignApi::class)

package io.github.davinkaru.anyversary.core.storage

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.testing.suspendTest
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.datetime.LocalDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Runs on the iOS simulator against the real file system. */
class FileMomentStoreTest {

    private val folder = NSURL.fileURLWithPath(NSTemporaryDirectory()).URLByAppendingPathComponent("anyversary-test-${NSUUID().UUIDString}")!!
    private val file = folder.URLByAppendingPathComponent("Application Support/moments.json")!!
    private val store = FileMomentStore(file)

    @AfterTest
    fun cleanUp() {
        NSFileManager.defaultManager.removeItemAtURL(folder, error = null)
    }

    @Test
    fun nothingSavedYetReadsAsNull() = suspendTest {
        assertNull(store.read())
    }

    @Test
    fun writesCreateTheFolderAndReadBack() = suspendTest {
        val text = "{\"format\": \"anyversary-moments\", \"title\": \"Sam’s café 🎂\"}\n"
        store.write(text)
        assertEquals(text, store.read())
        assertEquals(text, FileMomentStore(file).read()) // A new store sees the same file.
    }

    @Test
    fun writesReplaceTheWholeFile() = suspendTest {
        store.write("a much longer first version of the file")
        store.write("short")
        assertEquals("short", store.read())
    }

    @Test
    fun savedMomentsSurviveARestart() = suspendTest {
        val piano = Moment(
            id = MomentId("piano"),
            title = "Learning the piano",
            phrase = "learning the piano",
            date = LocalDate(2025, 9, 14),
            kind = MomentKind.STARTED,
            owner = Owner.Mine,
            countingIn = setOf(CountingUnit.DAYS, CountingUnit.YEARS),
            headsUp = HeadsUp.NONE,
        )
        StoredMomentRepository(store).add(piano)
        assertEquals(listOf(piano), StoredMomentRepository(FileMomentStore(file)).list())
    }
}
