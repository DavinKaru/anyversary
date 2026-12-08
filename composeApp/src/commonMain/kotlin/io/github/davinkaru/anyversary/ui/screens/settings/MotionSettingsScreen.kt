/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import io.github.davinkaru.anyversary.resources.motion_preview_label
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.settings.MotionPreference
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.motion_follow
import io.github.davinkaru.anyversary.resources.motion_follow_sub
import io.github.davinkaru.anyversary.resources.motion_gentle
import io.github.davinkaru.anyversary.resources.motion_gentle_sub
import io.github.davinkaru.anyversary.resources.motion_note
import io.github.davinkaru.anyversary.resources.motion_preview
import io.github.davinkaru.anyversary.resources.motion_still
import io.github.davinkaru.anyversary.resources.motion_still_sub
import io.github.davinkaru.anyversary.resources.settings_motion
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.screens.setup.RadioCard
import io.github.davinkaru.anyversary.ui.theme.IllustrationPlayback
import io.github.davinkaru.anyversary.ui.theme.LocalIllustrationPlayback
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.rememberSystemReducedMotion
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Settings › Motion: a live preview (the running shoe, "1,000 days of running") that moves as the
 * choice says, and the three motion choices. Higher contrast lives on the settings home only.
 */
@Composable
fun MotionSettingsScreen(onBack: () -> Unit) {
    val preferences = LocalAppServices.current.preferences
    val settings by preferences.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val amber = MomentColour.AMBER.toColor()

    SettingsPage(stringResource(Res.string.settings_motion), onBack) {
        val playback = IllustrationPlayback.resolve(settings.motion, rememberSystemReducedMotion())
        // The preview: a card tinted amber, the running shoe in its own colours bleeding off the
        // top-right corner and moving as the choice says.
        val shape = RoundedCornerShape(22.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 150.dp)
                .clip(shape)
                .background(amber.copy(alpha = 0.12f).compositeOver(palette.background))
                .border(1.dp, amber.copy(alpha = 0.25f), shape)
                .clearAndSetSemantics { },
        ) {
            CompositionLocalProvider(LocalIllustrationPlayback provides playback) {
                // A new choice starts the preview afresh, so Gentle plays again.
                key(settings.motion) {
                    Illustration(
                        "shoe",
                        amber,
                        Modifier.align(Alignment.TopEnd).offset(x = 110.dp, y = (-30).dp).size(width = 259.dp, height = 200.dp).rotate(-8f),
                    )
                }
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 96.dp)) {
                Text(
                    stringResource(Res.string.motion_preview_label),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = palette.textOnTint,
                )
                Text(
                    stringResource(Res.string.motion_preview),
                    style = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 28.sp),
                    color = palette.text,
                )
            }
        }

        // The choices, named as a group.
        GroupLabel(stringResource(Res.string.settings_motion))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(MotionPreference.FOLLOW_PHONE, Res.string.motion_follow, Res.string.motion_follow_sub),
                Triple(MotionPreference.GENTLE, Res.string.motion_gentle, Res.string.motion_gentle_sub),
                Triple(MotionPreference.STILL, Res.string.motion_still, Res.string.motion_still_sub),
            ).forEach { (motion, title, subtitle) ->
                RadioCard(stringResource(title), stringResource(subtitle), settings.motion == motion, palette.text) {
                    scope.launch { preferences.update { it.copy(motion = motion) } }
                }
            }
        }

        Text(
            stringResource(Res.string.motion_note),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
        )
    }
}
