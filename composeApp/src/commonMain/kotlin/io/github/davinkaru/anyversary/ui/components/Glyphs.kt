/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// Small hand-drawn glyphs, so the app needs no icon library.

/** Two sliders: settings. */
@Composable
fun SettingsGlyph(color: Color, background: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val stroke = 1.75.dp.toPx()
        val inset = 3.dp.toPx()
        val knob = 3.dp.toPx()
        listOf(0.35f to 0.34f, 0.65f to 0.66f).forEach { (y, x) ->
            val lineY = size.height * y
            drawLine(color, Offset(inset, lineY), Offset(size.width - inset, lineY), stroke, StrokeCap.Round)
            val knobCentre = Offset(size.width * x, lineY)
            drawCircle(background, knob, knobCentre)
            drawCircle(color, knob, knobCentre, style = Stroke(stroke))
        }
    }
}
