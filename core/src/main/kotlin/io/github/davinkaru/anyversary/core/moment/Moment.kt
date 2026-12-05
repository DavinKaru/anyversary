package io.github.davinkaru.anyversary.core.moment

import kotlinx.datetime.LocalDate

/**
 * A meaningful moment in someone's life that Anyversary counts up from.
 *
 * A moment is always anchored to a past (or present) [date]; Anyversary never counts down.
 * The milestones hiding in a moment (1,000 days, 100 weeks, 10 years, 100 full moons) are
 * found by a [io.github.davinkaru.anyversary.core.milestone.MilestoneEngine] in the units
 * listed in [countingIn].
 *
 * Construction validates the moment's own fields only. Whether [date] is in the past depends
 * on "today", so that check belongs to whoever creates the moment, not to this type.
 *
 * @property id stable identifier.
 * @property title display name, for example "Learning the piano". Must not be blank.
 * @property phrase the user's own sentence completion, for example "learning the piano",
 *   used to build natural copy such as "since you started learning the piano". Must not be blank.
 * @property date the day the moment happened.
 * @property kind what sort of moment this is; also picks the default [colour].
 * @property owner whose moment this is.
 * @property colour the colour the moment is shown in. Defaults to [MomentKind.defaultColour].
 * @property countingIn the units milestones are counted in. Must contain at least one unit.
 * @property headsUp whether, and how early, to give a heads-up before a milestone.
 */
data class Moment(
    val id: MomentId,
    val title: String,
    val phrase: String,
    val date: LocalDate,
    val kind: MomentKind,
    val owner: Owner,
    val colour: MomentColour = kind.defaultColour,
    val countingIn: Set<CountingUnit>,
    val headsUp: HeadsUp,
) {
    init {
        require(title.isNotBlank()) { "A moment needs a title." }
        require(phrase.isNotBlank()) { "A moment needs a phrase." }
        require(countingIn.isNotEmpty()) { "A moment must be counted in at least one unit." }
    }
}
