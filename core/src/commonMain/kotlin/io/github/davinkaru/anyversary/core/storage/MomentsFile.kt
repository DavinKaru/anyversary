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
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/**
 * The moments file: every moment as one version-stamped JSON document. The same format is used
 * on the phone and for export and import. The repository's README ("Your data") summarises it for
 * people reading their own export.
 *
 * The file's shape is defined by the serializable classes in `MomentsFileFormat.kt`, kept apart
 * from [Moment] so the domain model never depends on the file format. Values in the file use their
 * own stable names ("full_moons", "day_before"), never Kotlin names, so renaming code can't break
 * anyone's saved moments.
 */
object MomentsFile {
    /** Marks a file as Anyversary moments. */
    const val FORMAT: String = "anyversary-moments"

    /** The version this app writes. Older versions are migrated when read. */
    const val CURRENT_VERSION: Int = 3

    /**
     * Upgrades a document from version `n` to `n + 1`, keyed by `n`. There must be one for every
     * version from 1 up to [CURRENT_VERSION] − 1.
     */
    internal val migrations: Map<Int, (JsonObject) -> JsonObject> = mapOf(
        // 1 → 2: milestone kinds and extras arrive, null meaning "the app's defaults". Every moment
        // keeps the units it had (full moons included) as its own choice.
        1 to { document ->
            val moments = (document["moments"] as? JsonArray)?.map { moment ->
                val fields = (moment as? JsonObject) ?: return@map moment
                JsonObject(fields + mapOf("milestoneKinds" to JsonNull, "milestoneExtras" to JsonNull))
            }
            JsonObject(document + mapOf("version" to JsonPrimitive(2)) + (moments?.let { mapOf("moments" to JsonArray(it)) } ?: emptyMap()))
        },
        // 2 → 3: round numbers are always counted, so milestone kinds go. Months are counted by the
        // calendar or by full moons, never both: a moment that had both keeps full moons.
        2 to { document ->
            val moments = (document["moments"] as? JsonArray)?.map { moment ->
                val fields = (moment as? JsonObject) ?: return@map moment
                val units = (fields["countingIn"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                val cleaned = if (units != null && "months" in units && "full_moons" in units) {
                    mapOf("countingIn" to JsonArray(units.filter { it != "months" }.map(::JsonPrimitive)))
                } else {
                    emptyMap()
                }
                JsonObject(fields - "milestoneKinds" + cleaned)
            }
            JsonObject(document + mapOf("version" to JsonPrimitive(3)) + (moments?.let { mapOf("moments" to JsonArray(it)) } ?: emptyMap()))
        },
    )

    /**
     * How many moments in a file of an older version count months both by the calendar and by full
     * moons, and so will keep only full moons once read. For a note to the person after an import.
     */
    fun bothMonthsCount(text: String): Int = try {
        val root = json.parseToJsonElement(text) as? JsonObject
        (root?.get("moments") as? JsonArray).orEmpty().count { moment ->
            val units = ((moment as? JsonObject)?.get("countingIn") as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
            "months" in units && "full_moons" in units
        }
    } catch (e: SerializationException) {
        0
    }

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        prettyPrint = true
        prettyPrintIndent = "  "
        encodeDefaults = true // Write every field, including nulls, so the file is self-describing.
        explicitNulls = true
        ignoreUnknownKeys = true // Fields added later by a newer app are skipped, not fatal.
        classDiscriminator = "type"
    }

    /** Writes [moments] as a moments file. */
    fun encode(moments: List<Moment>): String {
        val file = MomentsFileV3(FORMAT, CURRENT_VERSION, moments.map { toFile(it) })
        return json.encodeToString(MomentsFileV3.serializer(), file) + "\n"
    }

    /**
     * Reads a moments file of any version up to [CURRENT_VERSION].
     *
     * @throws MomentsFileException if the text isn't a moments file, comes from a newer version of
     *   the app, or is damaged. Nothing is half-read: either every moment loads or none does.
     */
    fun decode(text: String): List<Moment> {
        val root = try {
            json.parseToJsonElement(text)
        } catch (e: SerializationException) {
            throw MomentsFileException(MomentsFileException.Problem.DAMAGED, "Not valid JSON: ${e.message}", e)
        }
        val format = ((root as? JsonObject)?.get("format") as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (root !is JsonObject || format != FORMAT) {
            throw MomentsFileException(MomentsFileException.Problem.NOT_A_MOMENTS_FILE, "Not an Anyversary moments file.")
        }
        val version = (root["version"] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
            ?: damaged("The file has no version.")
        if (version > CURRENT_VERSION) {
            throw MomentsFileException(
                MomentsFileException.Problem.NEWER_VERSION,
                "The file is version $version; this app reads up to version $CURRENT_VERSION.",
            )
        }
        if (version < 1) damaged("Unknown version $version.")

        var document: JsonObject = root
        for (from in version until CURRENT_VERSION) {
            val migrate = migrations[from] ?: damaged("No way to upgrade from version $from.")
            document = migrate(document)
        }

        // Read moment by moment so an error can say which one is damaged.
        val items = document["moments"] as? JsonArray ?: damaged("The file has no moments list.")
        val moments = items.mapIndexed { index, item ->
            try {
                fromFile(json.decodeFromJsonElement(MomentV3.serializer(), item))
            } catch (e: MomentsFileException) {
                throw MomentsFileException(e.problem, "Moment ${index + 1}: ${e.message}", e)
            } catch (e: IllegalArgumentException) {
                // SerializationException is an IllegalArgumentException, as are Moment's own checks.
                throw MomentsFileException(MomentsFileException.Problem.DAMAGED, "Moment ${index + 1}: ${e.message}", e)
            }
        }
        val duplicate = moments.groupBy { it.id }.entries.firstOrNull { it.value.size > 1 }?.key
        if (duplicate != null) damaged("Two moments share the id $duplicate.")
        return moments
    }

    private fun toFile(moment: Moment) = MomentV3(
        id = moment.id.value,
        title = moment.title,
        phrase = moment.phrase,
        date = moment.date.toString(),
        datePrecision = precisionName(moment.datePrecision),
        kind = kindName(moment.kind),
        owner = when (val owner = moment.owner) {
            Owner.Mine -> OwnerV1.Mine
            is Owner.Someone -> OwnerV1.Someone(owner.name)
            is Owner.Ours -> OwnerV1.Ours(owner.withName)
        },
        colour = colourName(moment.colour),
        illustration = moment.illustrationId,
        countingIn = moment.countingIn?.let { units -> CountingUnit.entries.filter { it in units }.map { unitName(it) } },
        headsUp = headsUpName(moment.headsUp),
        anniversaryOf = moment.anniversaryOf?.let { occasionName(it) },
        remembranceQuotes = moment.remembranceQuotes,
        milestoneExtras = moment.milestoneExtras?.let { extras -> MilestoneExtra.entries.filter { it in extras }.map { extraName(it) } },
    )

    private fun fromFile(file: MomentV3) = Moment(
        id = MomentId(file.id),
        title = file.title,
        phrase = file.phrase,
        date = parseDate(file.date),
        datePrecision = valueOf("datePrecision", file.datePrecision, DatePrecision.entries) { precisionName(it) },
        kind = valueOf("kind", file.kind, MomentKind.entries) { kindName(it) },
        owner = when (val owner = file.owner) {
            OwnerV1.Mine -> Owner.Mine
            is OwnerV1.Someone -> Owner.Someone(owner.name)
            is OwnerV1.Ours -> Owner.Ours(owner.with)
        },
        colour = valueOf("colour", file.colour, MomentColour.entries) { colourName(it) },
        illustrationId = file.illustration,
        countingIn = file.countingIn?.map { text -> valueOf("countingIn", text, CountingUnit.entries) { unitName(it) } }?.toSet()
            // Never both ways of counting months: full moons win, as in the migration.
            ?.let { units -> if (CountingUnit.FULL_MOONS in units) units - CountingUnit.MONTHS else units },
        headsUp = valueOf("headsUp", file.headsUp, HeadsUp.entries) { headsUpName(it) },
        anniversaryOf = file.anniversaryOf?.let { text ->
            valueOf("anniversaryOf", text, AnniversaryOccasion.entries) { occasionName(it) }
        },
        remembranceQuotes = file.remembranceQuotes,
        milestoneExtras = file.milestoneExtras?.map { text -> valueOf("milestoneExtras", text, MilestoneExtra.entries) { extraName(it) } }?.toSet(),
    )

    private fun parseDate(text: String): LocalDate = try {
        LocalDate.parse(text)
    } catch (e: IllegalArgumentException) {
        damaged("\"date\" isn't a date: \"$text\".")
    }

    private fun <E> valueOf(field: String, text: String, values: List<E>, name: (E) -> String): E =
        values.firstOrNull { name(it) == text } ?: damaged("Unknown $field \"$text\".")

    // Stable names used in the file. Each `when` is exhaustive, so a new value can't be forgotten.

    private fun precisionName(value: DatePrecision) = when (value) {
        DatePrecision.DAY -> "day"
        DatePrecision.MONTH -> "month"
        DatePrecision.NO_YEAR -> "no_year"
    }

    private fun kindName(value: MomentKind) = when (value) {
        MomentKind.BIRTHDAY -> "birthday"
        MomentKind.ANNIVERSARY -> "anniversary"
        MomentKind.STARTED -> "started"
        MomentKind.ACHIEVED -> "achieved"
        MomentKind.REMEMBRANCE -> "remembrance"
        MomentKind.OTHER -> "other"
    }

    private fun colourName(value: MomentColour) = when (value) {
        MomentColour.AMBER -> "amber"
        MomentColour.ROSE -> "rose"
        MomentColour.SKY -> "sky"
        MomentColour.LILAC -> "lilac"
        MomentColour.SAGE -> "sage"
        MomentColour.SAND -> "sand"
    }

    private fun unitName(value: CountingUnit) = when (value) {
        CountingUnit.DAYS -> "days"
        CountingUnit.WEEKS -> "weeks"
        CountingUnit.MONTHS -> "months"
        CountingUnit.YEARS -> "years"
        CountingUnit.FULL_MOONS -> "full_moons"
    }

    private fun extraName(value: MilestoneExtra) = when (value) {
        MilestoneExtra.REPEATING -> "repeating"
        MilestoneExtra.SEQUENCES -> "sequences"
    }

    private fun headsUpName(value: HeadsUp) = when (value) {
        HeadsUp.NONE -> "none"
        HeadsUp.DAY_BEFORE -> "day_before"
        HeadsUp.WEEK_BEFORE -> "week_before"
    }

    private fun occasionName(value: AnniversaryOccasion) = when (value) {
        AnniversaryOccasion.WEDDING -> "wedding"
        AnniversaryOccasion.GETTING_TOGETHER -> "getting_together"
        AnniversaryOccasion.ENGAGEMENT -> "engagement"
        AnniversaryOccasion.OTHER -> "other"
    }

    private fun damaged(message: String): Nothing =
        throw MomentsFileException(MomentsFileException.Problem.DAMAGED, message)
}

/** A moments file couldn't be read. Nothing was loaded. */
class MomentsFileException(
    val problem: Problem,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    /** What went wrong, for choosing what to tell the person. */
    enum class Problem {
        /** Valid JSON, but not an Anyversary moments file. */
        NOT_A_MOMENTS_FILE,

        /** Made by a newer version of Anyversary than this one. */
        NEWER_VERSION,

        /** Unreadable or incomplete. */
        DAMAGED,
    }
}
