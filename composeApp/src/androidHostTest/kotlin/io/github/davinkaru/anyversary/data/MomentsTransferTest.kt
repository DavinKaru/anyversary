/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.data

import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** What goes wrong in an export or import is told to the person, and never closes the app. */
class MomentsTransferTest {
    private fun failingWith(problem: Exception) = runBlocking { transferResult { throw problem } }

    @Test
    fun `anything the other app throws is a failed transfer`() {
        listOf(IOException(), SecurityException(), IllegalStateException(), UnsupportedOperationException()).forEach {
            assertEquals(TransferResult.Failed, failingWith(it))
        }
    }

    @Test
    fun `a damaged file says so`() {
        val damaged = MomentsFileException(MomentsFileException.Problem.DAMAGED, "Damaged.")
        assertEquals(TransferResult.Unreadable(MomentsFileException.Problem.DAMAGED), failingWith(damaged))
    }

    @Test
    fun `leaving the screen still cancels`() {
        assertFailsWith<CancellationException> { failingWith(CancellationException()) }
    }
}
