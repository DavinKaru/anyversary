/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit

/**
 * Which counts are milestones, and how big each one is, under a moment's [MilestoneRules].
 *
 * Always counted:
 * - **Round numbers** in every unit: the 1-2-5 series up to 1,000 days (1, 2, 5, 10, 20, 50, 100,
 *   200, 500, 1,000), then every further 1,000 days (2,000; 3,000; 4,000 …); for weeks, months and
 *   full moons the series runs up to 100, then every further 100 (200, 300, 400 …).
 * - **Every anniversary**: every count in [CountingUnit.YEARS].
 *
 * When switched on:
 * - **Repeating numbers**: repeated digits, four or more (1,111; 7,777; 11,111). Never all nines
 *   (9,999), because the round number arrives the next day.
 * - **Sequences**: counting runs from 1, four or more digits (1,234; 12,345).
 *
 * Palindromes (1,001) are never milestones.
 *
 * **Size:** [MilestoneSize.BIG] for powers of ten from 100, every anniversary, and repeating numbers
 * and sequences (only ever counted when switched on); [MilestoneSize.SMALL] for everything else,
 * the other round numbers included. Which of them notify is the person's choice
 * ([io.github.davinkaru.anyversary.core.reminder.NotifyLevel]); Big ones by default.
 */
object MilestoneCadence {

    /** Repeating numbers and sequences need at least this many digits, so 111 or 123 are not. */
    const val MIN_PATTERN_DIGITS: Int = 4

    /** Whether reaching [count] in [unit] is a milestone under [rules]. */
    fun isMilestone(unit: CountingUnit, count: Long, rules: MilestoneRules = MilestoneRules.DEFAULTS): Boolean =
        count >= 1 && (
            unit == CountingUnit.YEARS ||
                isOneTwoFive(count) ||
                isRound(unit, count) ||
                (rules.repeating && isRepeating(count)) ||
                (rules.sequences && isSequence(count))
            )

    /** How big a milestone [count] in [unit] is. Only meaningful when [isMilestone] is true. */
    fun sizeOf(unit: CountingUnit, count: Long): MilestoneSize =
        if (unit == CountingUnit.YEARS || isPowerOfTenFrom100(count) || isRepeating(count) || isSequence(count)) {
            MilestoneSize.BIG
        } else {
            MilestoneSize.SMALL
        }

    /** The smallest milestone count in [unit] that is greater than [count]. */
    fun nextAfter(unit: CountingUnit, count: Long, rules: MilestoneRules = MilestoneRules.DEFAULTS): Long {
        val from = maxOf(count, 0)
        if (unit == CountingUnit.YEARS) return from + 1
        return listOfNotNull(
            nextOneTwoFive(from),
            nextRound(unit, from),
            if (rules.repeating) repeatingNumbers().first { it > from } else null,
            if (rules.sequences) sequences().first { it > from } else null,
        ).min()
    }

    /** The largest milestone count in [unit] that is at most [count], or `null` if there is none. */
    fun previousAtOrBefore(unit: CountingUnit, count: Long, rules: MilestoneRules = MilestoneRules.DEFAULTS): Long? {
        if (count < 1) return null
        if (unit == CountingUnit.YEARS) return count
        return listOfNotNull(
            previousOneTwoFive(count),
            previousRound(unit, count),
            if (rules.repeating) repeatingNumbers().takeWhile { it <= count }.lastOrNull() else null,
            if (rules.sequences) sequences().takeWhile { it <= count }.lastOrNull() else null,
        ).maxOrNull()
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

    /** The step between round numbers: 1,000 days, or 100 weeks, months or full moons. */
    fun roundStep(unit: CountingUnit): Long = if (unit == CountingUnit.DAYS) 1_000 else 100

    /** A round number: a multiple of the [roundStep] beyond the first (3,000 days; 300 weeks). */
    fun isRound(unit: CountingUnit, count: Long): Boolean {
        if (unit == CountingUnit.YEARS) return false
        val step = roundStep(unit)
        return count > step && count % step == 0L
    }

    /** Repeated digits, at least four, never all nines: 1,111; 7,777; 11,111. */
    fun isRepeating(count: Long): Boolean {
        val digits = count.toString()
        return count >= 1 && digits.length >= MIN_PATTERN_DIGITS && digits.all { it == digits[0] } && digits[0] != '9'
    }

    /** A counting run from 1, at least four digits: 1,234; 12,345. */
    fun isSequence(count: Long): Boolean {
        val digits = count.toString()
        return count >= 1 && digits.length >= MIN_PATTERN_DIGITS && digits == COUNTING_RUN.take(digits.length)
    }

    private const val COUNTING_RUN = "123456789"

    private fun nextRound(unit: CountingUnit, after: Long): Long {
        val step = roundStep(unit)
        return maxOf((after / step + 1) * step, 2 * step)
    }

    private fun previousRound(unit: CountingUnit, atOrBefore: Long): Long? {
        val step = roundStep(unit)
        val candidate = atOrBefore / step * step
        return candidate.takeIf { it >= 2 * step }
    }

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

    /** Every repeating number in ascending order, up to 18 digits. */
    private fun repeatingNumbers(): Sequence<Long> = sequence {
        for (length in MIN_PATTERN_DIGITS..18) {
            for (digit in 1..8) yield(digit.toString().repeat(length).toLong())
        }
    }

    /** Every sequence in ascending order. */
    private fun sequences(): Sequence<Long> = sequence {
        for (length in MIN_PATTERN_DIGITS..COUNTING_RUN.length) yield(COUNTING_RUN.take(length).toLong())
        // Past nine digits there are no more runs; a huge sentinel keeps "first after" total.
        yield(Long.MAX_VALUE)
    }

    private val ONE_TWO_FIVE = longArrayOf(1, 2, 5)
}
