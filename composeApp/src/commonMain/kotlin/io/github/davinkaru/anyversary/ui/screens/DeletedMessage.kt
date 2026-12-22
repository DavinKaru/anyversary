/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.ui.haptics.LocalHaptics
import io.github.davinkaru.anyversary.ui.haptics.HapticEvent
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.data.DeleteAllUndo
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.deleted_message
import io.github.davinkaru.anyversary.resources.deleted_undo
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.palette
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * "All moments deleted" ("Moment deleted" when there was one) with Undo, for the 10 seconds the
 * moments can still come back: a cream message with a thin ink line along its bottom that drains
 * in three stages, each slower (half in 3.5 s, a quarter in 3 s, the last quarter in 3.5 s). With
 * reduced motion the line stays still.
 * Announced to screen readers.
 */
@Composable
internal fun DeletedMessage(onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val haptics = LocalHaptics.current
    // How many were deleted. Home shows this only while there's a count, so it's always there.
    val deletedCount = LocalAppServices.current.deletion.pending.collectAsState().value ?: 0
    val left = remember { Animatable(1f) }
    LaunchedEffect(reduced) {
        if (reduced) return@LaunchedEffect
        left.animateTo(
            0f,
            keyframes {
                durationMillis = DeleteAllUndo.UNDO_MILLIS.toInt()
                0.5f at 3_500 using LinearEasing
                0.25f at 6_500 using LinearEasing
                0f at 10_000 using LinearEasing
            },
        )
    }
    val ink = palette.background
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.text)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BinGlyph(ink, Modifier.size(20.dp).clearAndSetSemantics { })
            Spacer(Modifier.width(12.dp))
            Text(
                // "Moment deleted" when it was the only one, as the confirmation counted it.
                pluralStringResource(Res.plurals.deleted_message, deletedCount),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
                color = ink,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            // Undo is the one thing to do here, so it's a filled ink button on the cream message.
            val undoShape = RoundedCornerShape(14.dp)
            Box(
                Modifier
                    .heightIn(min = MinTouchTarget)
                    .focusRing(14.dp, colour = ink)
                    .clip(undoShape)
                    .background(ink)
                    .clickable(role = Role.Button) {
                        haptics.play(HapticEvent.TAP)
                        onUndo()
                    }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(Res.string.deleted_undo),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
                    color = palette.text,
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(3.dp).clearAndSetSemantics { }) {
            Box(Modifier.fillMaxWidth(left.value).height(3.dp).background(ink))
        }
    }
}

/** A bin: deleted. Decorative beside its words. */
@Composable
private fun BinGlyph(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val stroke = 1.75.dp.toPx()
        val w = size.width
        val h = size.height
        drawLine(color, Offset(w * 0.15f, h * 0.25f), Offset(w * 0.85f, h * 0.25f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.4f, h * 0.12f), Offset(w * 0.6f, h * 0.12f), stroke, StrokeCap.Round)
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.25f, h * 0.3f)
            lineTo(w * 0.3f, h * 0.88f)
            lineTo(w * 0.7f, h * 0.88f)
            lineTo(w * 0.75f, h * 0.3f)
        }
        drawPath(body, color, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}
