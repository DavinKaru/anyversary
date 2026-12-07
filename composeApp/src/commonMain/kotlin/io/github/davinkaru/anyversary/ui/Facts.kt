/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.text.intl.Locale
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.perspective.MeasurementSystem

/** Regions whose distances are in miles. */
private val MILES_REGIONS = setOf("US", "GB", "LR", "MM")

/** Kilometres or miles from the phone's region (miles in the US, the UK, Liberia and Myanmar). */
internal fun regionDistances(): MeasurementSystem =
    if (Locale.current.region.uppercase() in MILES_REGIONS) MeasurementSystem.IMPERIAL else MeasurementSystem.METRIC

/**
 * The units perspective facts are worded in, or null when the person has switched facts off
 * (Settings › Perspective facts): then no deck or perspective line shows anywhere.
 */
@Composable
internal fun factUnits(): MeasurementSystem? {
    val settings = LocalAppServices.current.preferences.settings.collectAsState().value
    if (!settings.showFacts) return null
    return settings.distances ?: regionDistances()
}
