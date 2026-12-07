/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.illustration

import io.github.davinkaru.anyversary.core.settings.MotionPreference
import io.github.davinkaru.anyversary.ui.theme.IllustrationPlayback
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GentleMotionTest {

    @Test
    fun thePhonesReducedMotionAlwaysWins() {
        for (preference in MotionPreference.entries) {
            assertEquals(IllustrationPlayback.STILL, IllustrationPlayback.resolve(preference, systemReducedMotion = true))
        }
    }

    @Test
    fun thePersonsChoiceAppliesOtherwise() {
        assertEquals(IllustrationPlayback.GENTLE, IllustrationPlayback.resolve(MotionPreference.GENTLE, false))
        assertEquals(IllustrationPlayback.STILL, IllustrationPlayback.resolve(MotionPreference.STILL, false))
        assertEquals(IllustrationPlayback.LOOP, IllustrationPlayback.resolve(MotionPreference.FOLLOW_PHONE, false))
    }

    @Test
    fun gentlePlaysTwiceAtThePaceOfTheLongestPart() {
        val flame = Motion(Primitive.FLICK, delay = 0.4f, duration = 0f, reverse = false, pivotX = 0f, pivotY = 0f)
        val glow = Motion(Primitive.GLOW, delay = 0f, duration = 0f, reverse = false, pivotX = 0f, pivotY = 0f)
        val drawing = Drawing(
            "cake", 160f, 160f,
            // Groups only, so the test needs no platform drawing objects.
            listOf(
                Group(null, null, null, listOf(Group(null, flame, null, emptyList()))),
                Group(null, glow, null, emptyList()),
                Group(null, null, null, emptyList()),
            ),
        )
        assertEquals(Primitive.GLOW.seconds, drawing.cycleSeconds)
        assertEquals(2 * Primitive.GLOW.seconds, GentlePlayback.seconds(drawing, GentlePlayback.PLAYS_ON_APPEAR))
        assertEquals(Primitive.GLOW.seconds, GentlePlayback.seconds(drawing, GentlePlayback.PLAYS_ON_TAP))
        // "About five seconds" for the common primitives.
        assertTrue(GentlePlayback.seconds(drawing, 2) in 4f..8f)
    }

    @Test
    fun gentleEasesInFromRestAndSettlesBackIntoIt() {
        val total = 5.2f
        assertEquals(0f, GentlePlayback.weight(0f, total))
        assertEquals(1f, GentlePlayback.weight(total / 2, total))
        assertEquals(0f, GentlePlayback.weight(total, total))
        assertEquals(0f, GentlePlayback.weight(total + 1f, total))
        // Rises steadily, without a jump.
        var previous = 0f
        var t = 0f
        while (t <= GentlePlayback.EASE_SECONDS) {
            val w = GentlePlayback.weight(t, total)
            assertTrue(w >= previous && w - previous < 0.1f, "at $t: $previous → $w")
            previous = w
            t += 0.02f
        }
    }

    @Test
    fun atRestAPartIsInItsStillPose() {
        val pose = Pose(translateX = 3f, translateY = -2f, rotate = 4f, scaleX = 1.05f, scaleY = 0.95f, alpha = 0.52f)
        val rest = pose.towardsRest(0f, stillAlpha = 0.43f)
        assertEquals(0f, rest.translateX)
        assertEquals(0f, rest.rotate)
        assertEquals(1f, rest.scaleX)
        assertEquals(0.43f, rest.alpha)
        val full = pose.towardsRest(1f, stillAlpha = 0.43f)
        assertEquals(4f, full.rotate)
        assertEquals(0.52f, full.alpha)
    }
}
