package io.github.davinkaru.anyversary.core.moment

/**
 * The sort of moment being remembered.
 *
 * The kind shapes copy and suggests a colour; the user can still pick any [MomentColour].
 *
 * @property defaultColour the colour a new moment of this kind starts with.
 */
enum class MomentKind(val defaultColour: MomentColour) {
    /** Someone's birthday. */
    BIRTHDAY(MomentColour.ROSE),

    /** An anniversary shared with someone, such as a wedding or the day you met. */
    ANNIVERSARY(MomentColour.LILAC),

    /** Something that was started, such as learning the piano or a new job. */
    STARTED(MomentColour.AMBER),

    /** Something that was achieved, such as a graduation or a first marathon. */
    ACHIEVED(MomentColour.SAGE),

    /** Someone or something being remembered. */
    REMEMBRANCE(MomentColour.SAND),

    /** Any other moment. */
    OTHER(MomentColour.SKY),
}
