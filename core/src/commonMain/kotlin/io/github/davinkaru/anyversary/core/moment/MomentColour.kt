/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

/**
 * The palette a moment can be shown in.
 *
 * Colours are stored as plain RGB so this module stays free of any UI toolkit; the app
 * converts them to its own colour type.
 *
 * @property rgb the colour as `0xRRGGBB`.
 */
enum class MomentColour(val rgb: Int) {
    /** Warm amber, `#F2B35C`. */
    AMBER(0xF2B35C),

    /** Soft rose, `#E98A9A`. */
    ROSE(0xE98A9A),

    /** Clear sky blue, `#8DB8E8`. */
    SKY(0x8DB8E8),

    /** Gentle lilac, `#B8A4E8`. */
    LILAC(0xB8A4E8),

    /** Calm sage green, `#9CC5A1`. */
    SAGE(0x9CC5A1),

    /** Quiet sand, `#D9C3A0`. */
    SAND(0xD9C3A0),
    ;

    /** The colour as an upper-case hex string, for example `#F2B35C`. */
    val hex: String
        get() = "#" + rgb.toString(16).uppercase().padStart(6, '0')
}
