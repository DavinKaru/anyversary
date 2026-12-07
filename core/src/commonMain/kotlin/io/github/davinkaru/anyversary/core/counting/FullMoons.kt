/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

@file:OptIn(ExperimentalTime::class)

package io.github.davinkaru.anyversary.core.counting

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Full moons since the moment, by the local calendar date of each full moon in [timeZone].
 *
 * A full moon counts when its local date is after the moment's date, so a moment that happens
 * on the day of a full moon starts counting from the next one. The time zone matters because a
 * full moon at 23:30 UTC is already the next day in Sydney.
 */
class FullMoonCounting(private val timeZone: TimeZone) : WayOfCounting {
    override val unit: CountingUnit = CountingUnit.FULL_MOONS

    override fun countAt(start: LocalDate, date: LocalDate): Long {
        if (date <= start) return 0
        val first = firstLunationAfter(start)
        // Estimate from the average lunation length, then correct against the real dates.
        var count = maxOf(((FullMoons.julianDay(date) - FullMoons.julianDay(start)) / FullMoons.SYNODIC_MONTH).toLong() - 1, 0)
        while (count > 0 && dateOfLunation(first + count - 1) > date) count--
        while (dateOfLunation(first + count) <= date) count++
        return count
    }

    override fun dateOf(start: LocalDate, count: Long): LocalDate {
        require(count >= 1) { "count must be at least 1, was $count" }
        return dateOfLunation(firstLunationAfter(start) + count - 1)
    }

    /** The index of the first full moon whose local date is after [start]. */
    private fun firstLunationAfter(start: LocalDate): Long {
        var index = FullMoons.lunationNear(start)
        while (dateOfLunation(index) <= start) index++
        while (dateOfLunation(index - 1) > start) index--
        return index
    }

    private fun dateOfLunation(index: Long): LocalDate = FullMoons.localDate(index, timeZone)
}

/**
 * Times of full moons, after Jean Meeus, *Astronomical Algorithms* (2nd ed., 1998), chapter 49
 * "Phases of the Moon", including the periodic terms for the full moon and the 14 additional
 * planetary corrections. Accurate to well under a minute for the years this app deals with,
 * which is far more than a calendar date needs.
 *
 * Full moons are numbered by lunation index: index 0 is the full moon of 21 January 2000
 * (Meeus's k = 0.5).
 */
object FullMoons {
    /** Mean length of a lunation in days. */
    const val SYNODIC_MONTH: Double = 29.530588861

    /** The local calendar date of full moon number [index] in [timeZone]. */
    fun localDate(index: Long, timeZone: TimeZone): LocalDate =
        instantOf(index).toLocalDateTime(timeZone).date

    /** The moment of full moon number [index]. Internal so `kotlin.time.Instant` stays out of the public API. */
    internal fun instantOf(index: Long): Instant {
        val jde = julianEphemerisDay(index)
        val year = 2000 + (index + 0.5) / 12.3685
        val julianDayUt = jde - deltaTSeconds(year) / SECONDS_PER_DAY
        val epochMillis = ((julianDayUt - UNIX_EPOCH_JULIAN_DAY) * MILLIS_PER_DAY).roundToLong()
        return Instant.fromEpochMilliseconds(epochMillis)
    }

    /** A full-moon index whose date is within a lunation or so of [date]. */
    fun lunationNear(date: LocalDate): Long =
        floor((julianDay(date) - MEAN_FULL_MOON_EPOCH) / SYNODIC_MONTH).toLong()

    /** The Julian Day at 00:00 UTC on [date]. */
    fun julianDay(date: LocalDate): Double = date.toEpochDays().toDouble() + UNIX_EPOCH_JULIAN_DAY

    /** Julian Ephemeris Day (Terrestrial Time) of full moon number [index]. Meeus (49.1) and (49.2). */
    fun julianEphemerisDay(index: Long): Double {
        val k = index + 0.5
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val t4 = t3 * t

        val meanPhase = 2451550.09766 + 29.530588861 * k +
            0.00015437 * t2 - 0.000000150 * t3 + 0.00000000073 * t4

        val e = 1 - 0.002516 * t - 0.0000074 * t2
        val m = degrees(2.5534 + 29.10535670 * k - 0.0000014 * t2 - 0.00000011 * t3)
        val mp = degrees(201.5643 + 385.81693528 * k + 0.0107582 * t2 + 0.00001238 * t3 - 0.000000058 * t4)
        val f = degrees(160.7108 + 390.67050284 * k - 0.0016118 * t2 - 0.00000227 * t3 + 0.000000011 * t4)
        val omega = degrees(124.7746 - 1.56375588 * k + 0.0020672 * t2 + 0.00000215 * t3)

        val periodic =
            -0.40614 * sin(mp) +
                0.17302 * e * sin(m) +
                0.01614 * sin(2 * mp) +
                0.01043 * sin(2 * f) +
                0.00734 * e * sin(mp - m) -
                0.00515 * e * sin(mp + m) +
                0.00209 * e * e * sin(2 * m) -
                0.00111 * sin(mp - 2 * f) -
                0.00057 * sin(mp + 2 * f) +
                0.00056 * e * sin(2 * mp + m) -
                0.00042 * sin(3 * mp) +
                0.00042 * e * sin(m + 2 * f) +
                0.00038 * e * sin(m - 2 * f) -
                0.00024 * e * sin(2 * mp - m) -
                0.00017 * sin(omega) -
                0.00007 * sin(mp + 2 * m) +
                0.00004 * sin(2 * mp - 2 * f) +
                0.00004 * sin(3 * m) +
                0.00003 * sin(mp + m - 2 * f) +
                0.00003 * sin(2 * mp + 2 * f) -
                0.00003 * sin(mp + m + 2 * f) +
                0.00003 * sin(mp - m + 2 * f) -
                0.00002 * sin(mp - m - 2 * f) -
                0.00002 * sin(3 * mp + m) +
                0.00002 * sin(4 * mp)

        val planetary =
            0.000325 * sin(degrees(299.77 + 0.107408 * k - 0.009173 * t2)) +
                0.000165 * sin(degrees(251.88 + 0.016321 * k)) +
                0.000164 * sin(degrees(251.83 + 26.651886 * k)) +
                0.000126 * sin(degrees(349.42 + 36.412478 * k)) +
                0.000110 * sin(degrees(84.66 + 18.206239 * k)) +
                0.000062 * sin(degrees(141.74 + 53.303771 * k)) +
                0.000060 * sin(degrees(207.14 + 2.453732 * k)) +
                0.000056 * sin(degrees(154.84 + 7.306860 * k)) +
                0.000047 * sin(degrees(34.52 + 27.261239 * k)) +
                0.000042 * sin(degrees(207.19 + 0.121824 * k)) +
                0.000040 * sin(degrees(291.34 + 1.844379 * k)) +
                0.000037 * sin(degrees(161.72 + 24.198154 * k)) +
                0.000035 * sin(degrees(239.56 + 25.513099 * k)) +
                0.000023 * sin(degrees(331.55 + 3.592518 * k))

        return meanPhase + periodic + planetary
    }

    /**
     * ΔT = TT − UT in seconds, from the polynomial expressions by Espenak and Meeus (NASA, "Five
     * Millennium Canon of Solar Eclipses", 2006). ΔT is about a minute in this era, so it only
     * moves a full moon across midnight in rare cases, but it costs nothing to include.
     */
    internal fun deltaTSeconds(year: Double): Double = when {
        year < 1900 -> {
            val u = (year - 1820) / 100
            -20 + 32 * u * u
        }
        year < 1920 -> {
            val t = year - 1900
            -2.79 + 1.494119 * t - 0.0598939 * t * t + 0.0061966 * t * t * t - 0.000197 * t * t * t * t
        }
        year < 1941 -> {
            val t = year - 1920
            21.20 + 0.84493 * t - 0.076100 * t * t + 0.0020936 * t * t * t
        }
        year < 1961 -> {
            val t = year - 1950
            29.07 + 0.407 * t - t * t / 233 + t * t * t / 2547
        }
        year < 1986 -> {
            val t = year - 1975
            45.45 + 1.067 * t - t * t / 260 - t * t * t / 718
        }
        year < 2005 -> {
            val t = year - 2000
            63.86 + 0.3345 * t - 0.060374 * t * t + 0.0017275 * t * t * t +
                0.000651814 * t * t * t * t + 0.00002373599 * t * t * t * t * t
        }
        year < 2050 -> {
            val t = year - 2000
            62.92 + 0.32217 * t + 0.005589 * t * t
        }
        year < 2150 -> {
            val u = (year - 1820) / 100
            -20 + 32 * u * u - 0.5628 * (2150 - year)
        }
        else -> {
            val u = (year - 1820) / 100
            -20 + 32 * u * u
        }
    }

    private fun degrees(value: Double): Double = value * PI / 180

    /** Meeus's mean full moon for k = 0.5 (21 January 2000), as a Julian Day. */
    private const val MEAN_FULL_MOON_EPOCH = 2451550.09766 + 29.530588861 * 0.5
    private const val UNIX_EPOCH_JULIAN_DAY = 2440587.5
    private const val SECONDS_PER_DAY = 86_400.0
    private const val MILLIS_PER_DAY = 86_400_000.0
}
