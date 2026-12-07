/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

/**
 * The sort of moment being remembered.
 *
 * The kind shapes copy and suggests a colour; the user can still pick any [MomentColour].
 *
 * @property defaultColour the colour a new moment of this kind starts with.
 * @property defaultIllustrationId the illustration a new moment of this kind starts with, matching
 *   `kindDefaults` in `art/motifs.json`.
 */
enum class MomentKind(val defaultColour: MomentColour, val defaultIllustrationId: String) {
    /** Someone's birthday. */
    BIRTHDAY(MomentColour.ROSE, "cake"),

    /** An anniversary shared with someone, such as a wedding or the day you met. */
    ANNIVERSARY(MomentColour.LILAC, "rings"),

    /** Something that was started, such as learning the piano or a new job. */
    STARTED(MomentColour.AMBER, "sprout"),

    /** Something that was achieved, such as a graduation or a first marathon. */
    ACHIEVED(MomentColour.SAGE, "medal"),

    /** Someone or something being remembered. */
    REMEMBRANCE(MomentColour.SAND, "sprig"),

    /** Any other moment. */
    OTHER(MomentColour.SKY, "sparkle"),
}
