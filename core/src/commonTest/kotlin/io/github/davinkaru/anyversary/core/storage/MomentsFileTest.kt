/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.storage

import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.Test

class MomentsFileTest {

    /** The moments in [GOLDEN_MOMENTS_FILE_V1], between them using every field. */
    private val v1Moments = listOf(
        Moment(
            id = MomentId("piano"),
            title = "Learning the piano",
            phrase = "learning the piano",
            date = LocalDate(2025, 9, 14),
            kind = MomentKind.STARTED,
            owner = Owner.Mine,
            illustrationId = "keys",
            countingIn = setOf(CountingUnit.DAYS, CountingUnit.YEARS),
            headsUp = HeadsUp.NONE,
        ),
        Moment(
            id = MomentId("sam"),
            title = "Sam’s birthday",
            phrase = null,
            date = LocalDate(2000, 8, 2),
            datePrecision = DatePrecision.NO_YEAR,
            kind = MomentKind.BIRTHDAY,
            owner = Owner.Someone("Sam"),
            countingIn = setOf(CountingUnit.YEARS),
            headsUp = HeadsUp.WEEK_BEFORE,
        ),
        Moment(
            id = MomentId("wedding"),
            title = "Our wedding",
            phrase = null,
            date = LocalDate(2020, 12, 12),
            kind = MomentKind.ANNIVERSARY,
            owner = Owner.Ours(withName = "Alex"),
            countingIn = CountingUnit.entries.toSet() - CountingUnit.MONTHS,
            headsUp = HeadsUp.DAY_BEFORE,
            anniversaryOf = AnniversaryOccasion.WEDDING,
        ),
        Moment(
            id = MomentId("nana"),
            title = "Remembering Nana",
            phrase = null,
            date = LocalDate(2015, 12, 1),
            datePrecision = DatePrecision.MONTH,
            kind = MomentKind.REMEMBRANCE,
            owner = Owner.Someone("Nana"),
            illustrationId = null,
            countingIn = setOf(CountingUnit.YEARS),
            headsUp = HeadsUp.NONE,
            remembranceQuotes = true,
        ),
    )

    /** A moment that follows the default units and makes its own choice of extras. */
    private val running = Moment(
        id = MomentId("running"),
        title = "Running",
        phrase = "running",
        date = LocalDate(2024, 3, 11),
        kind = MomentKind.STARTED,
        owner = Owner.Mine,
        illustrationId = "shoe",
        countingIn = null,
        headsUp = HeadsUp.NONE,
        milestoneExtras = setOf(MilestoneExtra.REPEATING, MilestoneExtra.SEQUENCES),
    )

    @Test
    fun `a version 1 file still reads as the same moments`() {
        // The golden file pins version 1; it must keep loading unchanged through the migrations.
        assertEquals(v1Moments, MomentsFile.decode(GOLDEN_MOMENTS_FILE_V1))
    }

    @Test
    fun `migrating version 1 keeps each moment's units as its own and leaves extras to the defaults`() {
        val migrated = MomentsFile.decode(GOLDEN_MOMENTS_FILE_V1)
        // Months both ways: full moons kept, calendar months dropped.
        assertEquals(CountingUnit.entries.toSet() - CountingUnit.MONTHS, migrated.single { it.id.value == "wedding" }.countingIn)
        assertEquals(setOf(CountingUnit.DAYS, CountingUnit.YEARS), migrated.single { it.id.value == "piano" }.countingIn)
        assertTrue(migrated.all { it.milestoneExtras == null })
    }

    @Test
    fun `migrating version 2 drops kinds and keeps full moons over calendar months`() {
        assertEquals(1, MomentsFile.bothMonthsCount(GOLDEN_MOMENTS_FILE_V2))
        assertEquals(0, MomentsFile.bothMonthsCount(GOLDEN_MOMENTS_FILE_V3))
        val migrated = MomentsFile.decode(GOLDEN_MOMENTS_FILE_V2)
        assertEquals(CountingUnit.entries.toSet() - CountingUnit.MONTHS, migrated.single { it.id.value == "wedding" }.countingIn)
        assertEquals(setOf(MilestoneExtra.REPEATING, MilestoneExtra.SEQUENCES), migrated.single { it.id.value == "running" }.milestoneExtras)
    }

    @Test
    fun `a version 2 file reads as the same moments`() {
        assertEquals(v1Moments + running, MomentsFile.decode(GOLDEN_MOMENTS_FILE_V2))
    }

    @Test
    fun `a version 3 file reads as the same moments`() {
        assertEquals(v1Moments + running, MomentsFile.decode(GOLDEN_MOMENTS_FILE_V3))
    }

    @Test
    fun `the current version writes exactly the version 3 format`() {
        // If this fails, the format changed: that needs a new version and a migration, not an edit here.
        assertEquals(3, MomentsFile.CURRENT_VERSION)
        assertEquals(GOLDEN_MOMENTS_FILE_V3, MomentsFile.encode(v1Moments + running))
    }

    @Test
    fun `every older version has a migration to the next`() {
        (1 until MomentsFile.CURRENT_VERSION).forEach { version ->
            assertTrue(version in MomentsFile.migrations, "No migration from version $version")
        }
    }

    @Test
    fun `moments survive a round trip with every value of every field`() {
        val everyCombination = buildList {
            addAll(v1Moments)
            add(running)
            MomentKind.entries.forEachIndexed { i, kind ->
                add(
                    Moment(
                        id = MomentId("kind-$i"),
                        title = "Café ☕ \"quoted\" \\ moment\nwith a new line",
                        phrase = if (kind == MomentKind.STARTED) "learning to swim 🏊" else null,
                        date = LocalDate(1990 + i, 1 + i, 1),
                        datePrecision = if (kind == MomentKind.BIRTHDAY) DatePrecision.NO_YEAR else DatePrecision.MONTH,
                        kind = kind,
                        owner = if (kind == MomentKind.REMEMBRANCE) Owner.Someone("Grandad") else Owner.Mine,
                        colour = MomentColour.entries[i % MomentColour.entries.size],
                        countingIn = setOf(CountingUnit.entries[i % CountingUnit.entries.size]),
                        headsUp = HeadsUp.entries[i % HeadsUp.entries.size],
                    ),
                )
            }
            AnniversaryOccasion.entries.forEach { occasion ->
                add(
                    Moment(
                        id = MomentId("occasion-${occasion.name}"),
                        title = "Anniversary",
                        phrase = if (occasion == AnniversaryOccasion.OTHER) "moved to the coast" else null,
                        date = LocalDate(2010, 6, 15),
                        kind = MomentKind.ANNIVERSARY,
                        owner = Owner.Someone("Mum and Dad"),
                        countingIn = setOf(CountingUnit.YEARS),
                        headsUp = HeadsUp.WEEK_BEFORE,
                        anniversaryOf = occasion,
                    ),
                )
            }
        }
        assertEquals(everyCombination, MomentsFile.decode(MomentsFile.encode(everyCombination)))
    }

    @Test
    fun `no moments is an empty file - not an error`() {
        assertEquals(emptyList<Moment>(), MomentsFile.decode(MomentsFile.encode(emptyList())))
    }

    @Test
    fun `file values use stable names - not Kotlin names`() {
        val text = MomentsFile.encode(v1Moments + running)
        assertTrue("\"repeating\"" in text && "\"sequences\"" in text)
        assertTrue("REPEATING" !in text)
        assertTrue("full_moons" in text)
        assertTrue("week_before" in text)
        assertTrue("no_year" in text)
        assertTrue("FULL_MOONS" !in text)
    }

    @Test
    fun `missing optional fields take their defaults`() {
        val text = """
            {"format": "anyversary-moments", "version": 1, "moments": [{
              "id": "a", "title": "A", "date": "2024-03-11", "kind": "achieved",
              "owner": {"type": "mine"}, "colour": "sage", "countingIn": ["days"], "headsUp": "none",
              "aFieldFromTheFuture": [1, 2, 3]
            }]}
        """.trimIndent()
        val moment = MomentsFile.decode(text).single()
        assertEquals(null, moment.phrase)
        assertEquals(DatePrecision.DAY, moment.datePrecision)
        assertEquals(null, moment.illustrationId) // absent means "No illustration", same as null
        assertEquals(null, moment.anniversaryOf)
        assertEquals(false, moment.remembranceQuotes)
    }

    @Test
    fun `something that isn't a moments file is refused`() {
        listOf("[]", "{}", """{"format": "something-else", "version": 1, "moments": []}""").forEach {
            assertProblem(MomentsFileException.Problem.NOT_A_MOMENTS_FILE, it)
        }
    }

    @Test
    fun `a file from a newer version is refused rather than misread`() {
        assertProblem(
            MomentsFileException.Problem.NEWER_VERSION,
            """{"format": "anyversary-moments", "version": 4, "moments": []}""",
        )
    }

    @Test
    fun `damaged files are refused whole`() {
        val good = MomentsFile.encode(v1Moments)
        val damaged = listOf(
            "not json at all",
            good.dropLast(20),
            """{"format": "anyversary-moments", "moments": []}""",
            """{"format": "anyversary-moments", "version": 0, "moments": []}""",
            """{"format": "anyversary-moments", "version": 1}""",
            good.replace("\"kind\": \"started\"", "\"kind\": \"party\""),
            good.replace("\"title\": \"Learning the piano\"", "\"title\": \"  \""),
            good.replace("\"date\": \"2025-09-14\"", "\"date\": \"2025-02-30\""),
            good.replace("\"type\": \"mine\"", "\"type\": \"theirs\""),
            good.replace("\"countingIn\": [\n        \"days\",\n        \"years\"\n      ]", "\"countingIn\": []"),
            good.replace("\"id\": \"sam\"", "\"id\": \"piano\""),
            good.replace("\"phrase\": \"learning the piano\"", "\"phrase\": 5"),
        )
        damaged.forEachIndexed { i, text -> assertProblem(MomentsFileException.Problem.DAMAGED, text, "case $i") }
    }

    @Test
    fun `errors say which moment is damaged`() {
        val text = MomentsFile.encode(v1Moments).replace("\"kind\": \"birthday\"", "\"kind\": \"party\"")
        val error = assertFailsWith<MomentsFileException> { MomentsFile.decode(text) }
        assertTrue(error.message!!.startsWith("Moment 2:"), error.message!!)
    }

    private fun assertProblem(expected: MomentsFileException.Problem, text: String, label: String = text) {
        val error = assertFailsWith<MomentsFileException>(label) { MomentsFile.decode(text) }
        assertEquals(expected, error.problem, label)
    }
}
