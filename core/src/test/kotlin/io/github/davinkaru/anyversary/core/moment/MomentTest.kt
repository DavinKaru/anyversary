package io.github.davinkaru.anyversary.core.moment

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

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

    @Test
    fun `moments without a sentence have no phrase`() {
        assertEquals(null, piano().copy(phrase = null).phrase)
    }

    @Test
    fun `illustration defaults to the kind's and can be removed`() {
        assertEquals("sprout", piano().illustrationId)
        assertEquals(null, piano().copy(illustrationId = null).illustrationId)
        assertThrows(IllegalArgumentException::class.java) { piano().copy(illustrationId = " ") }
    }

    @Test
    fun `a month-only date counts from the 1st`() {
        val firstOfMonth = piano().copy(date = LocalDate(2025, 9, 1), datePrecision = DatePrecision.MONTH)
        assertEquals(DatePrecision.MONTH, firstOfMonth.datePrecision)
        assertThrows(IllegalArgumentException::class.java) { piano().copy(datePrecision = DatePrecision.MONTH) }
    }

    @Test
    fun `only a birthday can leave out the year`() {
        piano(kind = MomentKind.BIRTHDAY).copy(datePrecision = DatePrecision.NO_YEAR)
        assertThrows(IllegalArgumentException::class.java) { piano().copy(datePrecision = DatePrecision.NO_YEAR) }
    }

    @Test
    fun `occasions belong to anniversaries and quotes to remembrances`() {
        piano(kind = MomentKind.ANNIVERSARY).copy(anniversaryOf = AnniversaryOccasion.WEDDING)
        assertThrows(IllegalArgumentException::class.java) { piano().copy(anniversaryOf = AnniversaryOccasion.WEDDING) }

        val nana = piano(kind = MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana")).copy(remembranceQuotes = true)
        assertEquals(true, nana.remembranceQuotes)
        assertThrows(IllegalArgumentException::class.java) { piano().copy(remembranceQuotes = true) }
    }

    @Test
    fun `a remembrance names the person remembered`() {
        val nana = piano(kind = MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana"))
        assertThrows(IllegalArgumentException::class.java) { nana.copy(owner = Owner.Mine) }
        assertThrows(IllegalArgumentException::class.java) { nana.copy(owner = Owner.Ours("Alex")) }
    }

    @Test
    fun `default illustrations match the kind defaults in art-motifs-json`() {
        // Gradle runs tests from the module folder, so the repository's art/ is one level up.
        val motifs = Json.parseToJsonElement(File("../art/motifs.json").readText()).jsonObject
        val kindDefaults = motifs.getValue("kindDefaults").jsonObject
        val artName = mapOf(
            MomentKind.BIRTHDAY to "birthday",
            MomentKind.ANNIVERSARY to "anniversary",
            MomentKind.STARTED to "started",
            MomentKind.ACHIEVED to "achieved",
            MomentKind.REMEMBRANCE to "remembrance",
            MomentKind.OTHER to "other",
        )
        MomentKind.entries.forEach { kind ->
            assertEquals(kind.name, kind.defaultIllustrationId, kindDefaults.getValue(artName.getValue(kind)).jsonPrimitive.content)
        }
    }
}
