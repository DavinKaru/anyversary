/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

import kotlinx.datetime.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.Test

class MomentTest {

    private fun piano(
        title: String = "Learning the piano",
        phrase: String = "learning the piano",
        kind: MomentKind = MomentKind.STARTED,
        countingIn: Set<CountingUnit> = setOf(CountingUnit.DAYS, CountingUnit.YEARS),
        owner: Owner = Owner.Mine,
    ) = Moment(
        id = MomentId("piano"),
        title = title,
        phrase = phrase,
        date = LocalDate(2025, 9, 14),
        kind = kind,
        owner = owner,
        countingIn = countingIn,
        headsUp = HeadsUp.DAY_BEFORE,
    )

    @Test
    fun `a valid moment keeps what it was given`() {
        val moment = piano()

        assertEquals(MomentId("piano"), moment.id)
        assertEquals("Learning the piano", moment.title)
        assertEquals("learning the piano", moment.phrase)
        assertEquals(LocalDate(2025, 9, 14), moment.date)
        assertEquals(Owner.Mine, moment.owner)
        assertEquals(setOf(CountingUnit.DAYS, CountingUnit.YEARS), moment.countingIn)
        assertEquals(HeadsUp.DAY_BEFORE, moment.headsUp)
    }

    @Test
    fun `colour defaults to the colour of the kind`() {
        assertEquals(MomentColour.AMBER, piano(kind = MomentKind.STARTED).colour)
        assertEquals(MomentColour.ROSE, piano(kind = MomentKind.BIRTHDAY).colour)
    }

    @Test
    fun `an explicit colour overrides the kind's default`() {
        assertEquals(MomentColour.SKY, piano().copy(colour = MomentColour.SKY).colour)
    }

    @Test
    fun `a blank title is rejected`() {
        assertFailsWith<IllegalArgumentException> { piano(title = "") }
        assertFailsWith<IllegalArgumentException> { piano(title = "   ") }
    }

    @Test
    fun `a blank phrase is rejected`() {
        assertFailsWith<IllegalArgumentException> { piano(phrase = " ") }
    }

    @Test
    fun `a moment must be counted in at least one unit`() {
        assertFailsWith<IllegalArgumentException> { piano(countingIn = emptySet()) }
    }

    @Test
    fun `copy is validated too`() {
        assertFailsWith<IllegalArgumentException> { piano().copy(title = "") }
    }

    @Test
    fun `a blank id is rejected`() {
        assertFailsWith<IllegalArgumentException> { MomentId(" ") }
    }

    @Test
    fun `owners with a name need a name`() {
        assertEquals("Sam", Owner.Someone("Sam").name)
        assertEquals("Alex", Owner.Ours(withName = "Alex").withName)
        assertFailsWith<IllegalArgumentException> { Owner.Someone("") }
        assertFailsWith<IllegalArgumentException> { Owner.Ours(withName = " ") }
    }

    @Test
    fun `moments without a sentence have no phrase`() {
        assertEquals(null, piano().copy(phrase = null).phrase)
    }

    @Test
    fun `illustration defaults to the kind's and can be removed`() {
        assertEquals("sprout", piano().illustrationId)
        assertEquals(null, piano().copy(illustrationId = null).illustrationId)
        assertFailsWith<IllegalArgumentException> { piano().copy(illustrationId = " ") }
    }

    @Test
    fun `a month-only date counts from the 1st`() {
        val firstOfMonth = piano().copy(date = LocalDate(2025, 9, 1), datePrecision = DatePrecision.MONTH)
        assertEquals(DatePrecision.MONTH, firstOfMonth.datePrecision)
        assertFailsWith<IllegalArgumentException> { piano().copy(datePrecision = DatePrecision.MONTH) }
    }

    @Test
    fun `only a birthday can leave out the year`() {
        piano(kind = MomentKind.BIRTHDAY).copy(datePrecision = DatePrecision.NO_YEAR)
        assertFailsWith<IllegalArgumentException> { piano().copy(datePrecision = DatePrecision.NO_YEAR) }
    }

    @Test
    fun `occasions belong to anniversaries and quotes to remembrances`() {
        piano(kind = MomentKind.ANNIVERSARY).copy(anniversaryOf = AnniversaryOccasion.WEDDING)
        assertFailsWith<IllegalArgumentException> { piano().copy(anniversaryOf = AnniversaryOccasion.WEDDING) }

        val nana = piano(kind = MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana")).copy(remembranceQuotes = true)
        assertEquals(true, nana.remembranceQuotes)
        assertFailsWith<IllegalArgumentException> { piano().copy(remembranceQuotes = true) }
    }

    @Test
    fun `a remembrance names the person remembered`() {
        val nana = piano(kind = MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana"))
        assertFailsWith<IllegalArgumentException> { nana.copy(owner = Owner.Mine) }
        assertFailsWith<IllegalArgumentException> { nana.copy(owner = Owner.Ours("Alex")) }
    }
}
