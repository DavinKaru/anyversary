/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable

/**
 * Platform seam: whether someone is using assistive technology that moves one item at a time, now,
 * following it as it's turned on or off. Android: any accessibility service is on (TalkBack, Switch
 * Access, Voice Access…). iOS: VoiceOver or Switch Control. For the few places where time runs out,
 * such as the Undo after Delete all, which then waits for the person instead (WCAG 2.2.1).
 */
@Composable
internal expect fun rememberAssistiveTechOn(): Boolean
