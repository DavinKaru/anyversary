/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.illustration

import io.github.davinkaru.anyversary.core.moment.MomentKind
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Runs `data/matching-test-set.csv` (generated into Kotlin at build time) against the matcher, on
 * every platform. Prints the accuracy and every miss; any miss fails the build.
 */
class MatchingTestSetTest {

    @Test
    fun `the matching test set passes`() {
        val matcher = IllustrationMatcher()
        val misses = mutableListOf<String>()
        val rows = GeneratedMatchingTestSet.rows
        for ((kindName, typed, expected) in rows) {
            val kind = MomentKind.entries.first { it.name.equals(kindName, ignoreCase = true) }
            val suggestions = matcher.suggest(kind, typed)
            val best = suggestions.first()
            val ok = if (expected == QUIET_ANY) best.use == IllustrationUse.QUIET else best.id == expected
            if (!ok) misses += "  $kindName \"$typed\": expected $expected, got ${best.id} (then ${suggestions.drop(1).joinToString { it.id }})"
        }
        val passed = rows.size - misses.size
        val report = buildString {
            append("Matching test set: $passed of ${rows.size} (${passed * 100 / rows.size}%)")
            if (misses.isNotEmpty()) append("\nMisses:\n").append(misses.joinToString("\n"))
        }
        println(report)
        assertTrue(misses.isEmpty(), report)
    }

    private companion object {
        /** Any quiet illustration will do (a remembrance with no matching quiet words). */
        const val QUIET_ANY = "QUIET_ANY"
    }
}
