/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

@file:OptIn(ExperimentalForeignApi::class)

package io.github.davinkaru.anyversary.data

import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.storage.InMemoryMomentStore
import io.github.davinkaru.anyversary.core.storage.MomentsFile
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.posix.chmod
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fputs
import platform.posix.remove
import platform.posix.truncate
import kotlin.test.Test
import kotlin.test.assertEquals

/** Restoring from a file picked in Files: a large one is refused from its size, before it's opened. */
class ImportMomentsTest {
    private val moment = Moment(
        id = MomentId("m"),
        title = "My first marathon",
        phrase = null,
        date = LocalDate(2016, 12, 20),
        kind = MomentKind.ACHIEVED,
        owner = Owner.Mine,
        headsUp = HeadsUp.NONE,
    )

    private fun path(name: String) = NSTemporaryDirectory() + "import-test-$name"

    private fun write(path: String, text: String) {
        val file = fopen(path, "w") ?: error("Couldn't create $path")
        fputs(text, file)
        fclose(file)
    }

    @Test
    fun aFileOverTheLimitIsRefusedWithoutBeingOpened() {
        val path = path("large")
        write(path, "")
        truncate(path, 6L * 1024 * 1024) // Sparse: 6 MB long, nothing written.
        chmod(path, 0.toUShort()) // Can't be opened, so a refusal can only come from its size.
        try {
            val url = NSURL.fileURLWithPath(path)
            assertEquals(6L * 1024 * 1024, fileSize(url))
            val result = runBlocking { importMoments(url, StoredMomentRepository(InMemoryMomentStore())) }
            assertEquals(TransferResult.Unreadable(MomentsFileException.Problem.DAMAGED), result)
        } finally {
            chmod(path, 420.toUShort()) // 0644, so it can be removed.
            remove(path)
        }
    }

    @Test
    fun aMissingFileHasNoSize() {
        assertEquals(null, fileSize(NSURL.fileURLWithPath(path("missing"))))
    }

    @Test
    fun aMomentsFileUnderTheLimitIsImported() {
        val path = path("small.json")
        write(path, MomentsFile.encode(listOf(moment)))
        try {
            val repository = StoredMomentRepository(InMemoryMomentStore())
            val result = runBlocking { importMoments(NSURL.fileURLWithPath(path), repository) }
            assertEquals(TransferResult.Imported(1), result)
            assertEquals(listOf(moment.id), runBlocking { repository.list() }.map { it.id })
        } finally {
            remove(path)
        }
    }
}
