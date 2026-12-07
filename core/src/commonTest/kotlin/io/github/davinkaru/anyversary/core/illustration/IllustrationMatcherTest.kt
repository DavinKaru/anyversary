/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.illustration

import io.github.davinkaru.anyversary.core.moment.MomentKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IllustrationMatcherTest {

    private val matcher = IllustrationMatcher()

    private fun best(kind: MomentKind, text: String) = matcher.best(kind, text).id

    @Test
    fun `phrases beat single words - the collisions in the motif library`() {
        // The motif library's rule: "Two-word phrases beat single words".
        assertEquals("housekeys", best(MomentKind.OTHER, "got the keys to our first home"))
        assertEquals("rocket", best(MomentKind.STARTED, "started running a business"))
        assertEquals("footprints", best(MomentKind.ACHIEVED, "first steps"))
        assertEquals("leaf", best(MomentKind.OTHER, "pot plant"))
        assertEquals("sparkle", best(MomentKind.OTHER, "my hot dog stand"))
        assertEquals("sprout", best(MomentKind.STARTED, "baby steps"))
    }

    @Test
    fun `exclusions rule an illustration out`() {
        assertTrue(matcher.suggest(MomentKind.OTHER, "hot dog stand").none { it.id == "dog" })
        assertTrue(matcher.suggest(MomentKind.STARTED, "running a company").none { it.id == "shoe" })
    }

    @Test
    fun `remembrance only ever gets quiet illustrations`() {
        for (text in listOf("Dad's favourite dog", "Mum's garden", "birthday party", "our wedding", "first steps", "")) {
            val suggestions = matcher.suggest(MomentKind.REMEMBRANCE, text)
            assertTrue(suggestions.all { it.use == IllustrationUse.QUIET }, "$text: ${suggestions.map { it.id }}")
        }
        assertEquals("candle", best(MomentKind.REMEMBRANCE, "in memory, a candle"))
    }

    @Test
    fun `nothing that matches well falls back to the kind default first`() {
        assertEquals("sprout", best(MomentKind.STARTED, "something lovely"))
        assertEquals("medal", best(MomentKind.ACHIEVED, "lost weight")) // The wellbeing guardrail: no body graphics.
        assertEquals("cake", best(MomentKind.BIRTHDAY, ""))
        assertEquals("rings", best(MomentKind.ANNIVERSARY, "Alex"))
    }

    @Test
    fun `five distinct suggestions that suit the kind`() {
        val suggestions = matcher.suggest(MomentKind.STARTED, "learning the piano")
        assertEquals(5, suggestions.size)
        assertEquals(5, suggestions.map { it.id }.toSet().size)
        assertEquals("keys", suggestions.first().id)
        assertTrue("sprout" in suggestions.map { it.id }, "the kind default is always offered")
    }

    @Test
    fun `kind leaning breaks a tie between equal words`() {
        assertEquals("hearts", best(MomentKind.ANNIVERSARY, "our first date"))
        assertEquals("cake", best(MomentKind.BIRTHDAY, "Sam's birthday"))
    }

    @Test
    fun `words are normalised and simply stemmed`() {
        assertEquals(listOf("run", "business"), IllustrationMatcher.words("Running a Business!"))
        assertEquals(listOf("sam", "birthday"), IllustrationMatcher.words("Sam’s birthday"))
        assertEquals(listOf("mov", "mov", "mov"), IllustrationMatcher.words("move moved moving"))
        assertEquals("key", IllustrationMatcher.stem("keys"))
        assertEquals("business", IllustrationMatcher.stem("business"))
        assertEquals("swim", IllustrationMatcher.stem("swimming"))
    }

    @Test
    fun `search finds only what the words match - with no defaults added`() {
        assertEquals(listOf("shoe"), matcher.search(MomentKind.OTHER, "jog").map { it.id })
        assertEquals("gradcap", matcher.search(MomentKind.ACHIEVED, "uni").first().id)
        assertEquals(emptyList(), matcher.search(MomentKind.OTHER, "  "))
    }

    @Test
    fun `search matches the start of a name while it's being typed`() {
        assertTrue(matcher.search(MomentKind.OTHER, "grad").any { it.id == "gradcap" })
        assertEquals(emptyList(), matcher.search(MomentKind.OTHER, "gr"))
    }

    @Test
    fun `a remembrance searches only the quiet illustrations`() {
        assertEquals(emptyList(), matcher.search(MomentKind.REMEMBRANCE, "cake"))
        val candles = matcher.search(MomentKind.REMEMBRANCE, "cand")
        assertTrue(candles.any { it.id == "candle" })
        assertTrue(candles.all { it.use == IllustrationUse.QUIET })
    }
}
