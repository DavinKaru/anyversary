/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import kotlinx.coroutines.awaitCancellation

/** The saved moments as screens see them. */
sealed interface MomentsState {
    /** Still reading the file. */
    data object Loading : MomentsState

    /** Every saved moment. */
    data class Loaded(val moments: List<Moment>) : MomentsState

    /** The file on the phone couldn't be read. It has been left untouched. */
    data class Unreadable(val problem: MomentsFileException.Problem) : MomentsState
}

/** Follows every saved moment in [repository], updating whenever they change. */
@Composable
fun rememberMoments(repository: MomentRepository): State<MomentsState> {
    val state = remember(repository) { mutableStateOf<MomentsState>(MomentsState.Loading) }
    LaunchedEffect(repository) {
        // If the file can't be read, it says so and keeps listening, so a restore brings the
        // moments back without reopening the app.
        val subscription = repository.follow(
            listener = { moments -> state.value = MomentsState.Loaded(moments) },
            onUnreadable = { e -> state.value = MomentsState.Unreadable(e.problem) },
        )
        try {
            awaitCancellation()
        } finally {
            subscription.cancel()
        }
    }
    return state
}
