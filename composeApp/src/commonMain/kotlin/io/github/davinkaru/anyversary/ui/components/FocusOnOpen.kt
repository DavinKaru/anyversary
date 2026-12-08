/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.foundation.focusable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

/**
 * For a page's title: when the page opens, focus moves here, and TalkBack and VoiceOver follow it,
 * so the first thing read is where the person has arrived rather than whatever was under their
 * finger. Keyboard focus starts here too. No focus ring is drawn, since nobody chose to put it there.
 */
fun Modifier.focusOnOpen(): Modifier = composed {
    val requester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try {
            requester.requestFocus()
        } catch (notAttached: IllegalStateException) {
            // Not yet attached when the page is torn down at once; nothing to move then.
        }
    }
    focusRequester(requester).focusable()
}
