package io.github.davinkaru.anyversary.core.moment

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MomentTest {

    private fun piano(
        title: String = "Learning the piano",
        phrase: String = "learning the piano",
        kind: MomentKind = MomentKind.STARTED,
        countingIn: Set<CountingUnit> = setOf(CountingUnit.DAYS, CountingUnit.YEARS),
    ) = Moment(
        id = MomentId("piano"),
        title = title,
        phrase = phrase,
        date = LocalDate(2025, 9, 14),
        kind = kind,
        owner = Owner.Mine,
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
        assertThrows(IllegalArgumentException::class.java) { piano(title = "") }
        assertThrows(IllegalArgumentException::class.java) { piano(title = "   ") }
    }

    @Test
    fun `a blank phrase is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { piano(phrase = " ") }
    }

    @Test
    fun `a moment must be counted in at least one unit`() {
        assertThrows(IllegalArgumentException::class.java) { piano(countingIn = emptySet()) }
    }

    @Test
    fun `copy is validated too`() {
        assertThrows(IllegalArgumentException::class.java) { piano().copy(title = "") }
    }

    @Test
    fun `a blank id is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { MomentId(" ") }
    }

    @Test
    fun `owners with a name need a name`() {
        assertEquals("Sam", Owner.Someone("Sam").name)
        assertEquals("Alex", Owner.Ours(withName = "Alex").withName)
        assertThrows(IllegalArgumentException::class.java) { Owner.Someone("") }
        assertThrows(IllegalArgumentException::class.java) { Owner.Ours(withName = " ") }
    }
}
