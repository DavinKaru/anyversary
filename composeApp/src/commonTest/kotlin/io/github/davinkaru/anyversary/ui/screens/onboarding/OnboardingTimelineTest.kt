/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.onboarding

import io.github.davinkaru.anyversary.core.illustration.IllustrationCatalog
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.onboarding_snippet_4
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OnboardingTimelineTest {

    @Test
    fun samsTenThousandDaysHasTheCake() {
        // "Sam turns 10,000 days old" is a birthday: the cake with its candles, as the welcome design draws it.
        assertEquals("cake", SNIPPET_ROWS.single { it.text == Res.string.onboarding_snippet_4 }.illustration)
    }

    @Test
    fun everyRowDrawsAnIllustrationThatExists() {
        val ids = IllustrationCatalog.all.map { it.id }.toSet()
        SNIPPET_ROWS.forEach { assertTrue(it.illustration in ids, "No illustration \"${it.illustration}\"") }
    }
}
