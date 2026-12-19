/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Issue #28: "Remind me" slides away only once a save has landed and the screens have taken it in,
 * so the work a save sets off can't land during the slide and skip it.
 */
class RemindMeClosingTest {
    private val steps = mutableListOf<String>()

    private suspend fun close(saving: Job?) = closeRemindMe(
        saving = saving,
        catchUp = { steps += "screens catch up" },
        slideAway = { steps += "slide away" },
        close = { steps += "close" },
    )

    @Test
    fun aSaveInHandLandsBeforeTheSheetSlidesAway() = runBlocking(Dispatchers.Unconfined) {
        val saving = launch(start = CoroutineStart.LAZY) {
            yield()
            steps += "saved"
        }
        close(saving)
        assertEquals(listOf("saved", "screens catch up", "slide away", "close"), steps)
    }

    @Test
    fun withNothingSavedItSlidesAwayAtOnce() = runBlocking {
        close(saving = null)
        assertEquals(listOf("slide away", "close"), steps)
    }

    @Test
    fun aSaveThatAlreadyLandedStillLetsTheScreensCatchUp() = runBlocking {
        val saving = launch { steps += "saved" }
        saving.join()
        close(saving)
        assertEquals(listOf("saved", "screens catch up", "slide away", "close"), steps)
    }

    @Test
    fun aSlideCutShortStillCloses() = runBlocking {
        // A finger on the sheet stops the slide: the sheet must still go, not stay behind unseen.
        assertFailsWith<CancellationException> {
            closeRemindMe(
                saving = null,
                catchUp = {},
                slideAway = { throw CancellationException("a finger stopped the slide") },
                close = { steps += "close" },
            )
        }
        assertEquals(listOf("close"), steps)
    }
}
