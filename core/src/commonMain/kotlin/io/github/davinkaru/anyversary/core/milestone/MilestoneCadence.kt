/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit

/**
 * Which counts are milestones, and how big each one is (docs/DECISIONS.md § "Milestone engine").
 *
 * - **1-2-5 series** in every unit: 1, 2, 5, 10, 20, 50, 100, 200, 500, 1,000 …
 * - **Every yearly anniversary**: every count in [CountingUnit.YEARS].
 * - **Patterns** of four or more digits: repeated digits (1,111; 2,222; 11,111) and counting
 *   runs from 1 (1,234; 12,345; 123,456). All nines (9,999; 99,999) are not patterns, because
 *   the next round number lands the following day. Palindromes such as 1,001 or 1,221 are not
 *   milestones.
 *
 * **Size:** [MilestoneSize.BIG] for powers of ten from 100, every anniversary and every pattern;
 * [MilestoneSize.SMALL] for everything else.
 */
object MilestoneCadence {

    /** Patterns need at least this many digits, so 111 or 123 are not patterns. */
    const val MIN_PATTERN_DIGITS: Int = 4

    /** Whether reaching [count] in [unit] is a milestone. */
    fun isMilestone(unit: CountingUnit, count: Long): Boolean =
        count >= 1 && (unit == CountingUnit.YEARS || isOneTwoFive(count) || isPattern(count))

    /** How big a milestone [count] in [unit] is. Only meaningful when [isMilestone] is true. */
    fun sizeOf(unit: CountingUnit, count: Long): MilestoneSize =
        if (unit == CountingUnit.YEARS || isPowerOfTenFrom100(count) || isPattern(count)) {
            MilestoneSize.BIG
        } else {
            MilestoneSize.SMALL
        }

    /** The smallest milestone count in [unit] that is greater than [count]. */
    fun nextAfter(unit: CountingUnit, count: Long): Long {
        val from = maxOf(count, 0)
        if (unit == CountingUnit.YEARS) return from + 1
        return minOf(nextOneTwoFive(from), nextPattern(from))
    }

    /** The largest milestone count in [unit] that is at most [count], or `null` if there is none. */
    fun previousAtOrBefore(unit: CountingUnit, count: Long): Long? {
        if (count < 1) return null
        if (unit == CountingUnit.YEARS) return count
        val oneTwoFive = previousOneTwoFive(count)
        val pattern = previousPattern(count)
        return listOfNotNull(oneTwoFive, pattern).maxOrNull()
    }

    /** 1, 2, 5, 10, 20, 50, 100 … */
    fun isOneTwoFive(count: Long): Boolean {
        if (count < 1) return false
        var n = count
        while (n % 10 == 0L) n /= 10
        return n == 1L || n == 2L || n == 5L
    }

    /** 100, 1,000, 10,000 … */
    fun isPowerOfTenFrom100(count: Long): Boolean {
        if (count < 100) return false
        var n = count
        while (n % 10 == 0L) n /= 10
        return n == 1L
    }

    /** Repeated digits (1,111) or a counting run from 1 (1,234), with at least four digits. */
    fun isPattern(count: Long): Boolean {
        val digits = count.toString()
        if (count < 1 || digits.length < MIN_PATTERN_DIGITS) return false
        // All nines (9,999) are left out: the round number arrives the very next day and leads.
        val repeated = digits.all { it == digits[0] } && digits[0] != '9'
        val run = digits == COUNTING_RUN.take(digits.length)
        return repeated || run
    }

    private const val COUNTING_RUN = "123456789"

    private fun nextOneTwoFive(after: Long): Long {
        var magnitude = 1L
        while (true) {
            for (step in ONE_TWO_FIVE) {
                val candidate = step * magnitude
                if (candidate > after) return candidate
            }
            magnitude *= 10
        }
    }

    private fun previousOneTwoFive(atOrBefore: Long): Long? {
        var best: Long? = null
        var magnitude = 1L
        while (magnitude <= atOrBefore) {
            for (step in ONE_TWO_FIVE) {
                val candidate = step * magnitude
                if (candidate <= atOrBefore) best = candidate
            }
            magnitude *= 10
        }
        return best
    }

    private fun nextPattern(after: Long): Long =
        patterns().first { it > after }

    private fun previousPattern(atOrBefore: Long): Long? =
        patterns().takeWhile { it <= atOrBefore }.lastOrNull()

    /** Every pattern in ascending order, up to 18 digits. */
    private fun patterns(): Sequence<Long> = sequence {
        for (length in MIN_PATTERN_DIGITS..18) {
            val ofLength = buildList {
                for (digit in 1..8) add(digit.toString().repeat(length).toLong())
                if (length <= COUNTING_RUN.length) add(COUNTING_RUN.take(length).toLong())
            }
            yieldAll(ofLength.sorted())
        }
    }

    private val ONE_TWO_FIVE = longArrayOf(1, 2, 5)
}
