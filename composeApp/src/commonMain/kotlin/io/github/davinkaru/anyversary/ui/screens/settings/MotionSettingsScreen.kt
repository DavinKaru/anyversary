/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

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
import io.github.davinkaru.anyversary.resources.settings_group_display
import io.github.davinkaru.anyversary.resources.settings_higher_contrast
import io.github.davinkaru.anyversary.resources.settings_higher_contrast_long
import io.github.davinkaru.anyversary.resources.settings_motion
import io.github.davinkaru.anyversary.ui.components.ChoicesCard
import io.github.davinkaru.anyversary.ui.components.SwitchRow
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.illustration.IllustrationMode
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
 * Settings › Motion and display: a live preview (the running shoe, "1,000 days of running") that
 * moves as the choice says, the three motion choices, and Higher contrast.
 */
@Composable
fun MotionSettingsScreen(onBack: () -> Unit) {
    val preferences = LocalAppServices.current.preferences
    val settings by preferences.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val amber = MomentColour.AMBER.toColor()

    SettingsPage(stringResource(Res.string.settings_group_display), onBack) {
        val playback = IllustrationPlayback.resolve(settings.motion, rememberSystemReducedMotion())
        Box(
            Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(24.dp)).background(amber).clearAndSetSemantics { },
        ) {
            CompositionLocalProvider(LocalIllustrationPlayback provides playback) {
                // A new choice starts the preview afresh, so Gentle plays its two cycles again.
                key(settings.motion) {
                    Illustration("shoe", amber, Modifier.align(Alignment.CenterEnd).offset(x = 24.dp).size(150.dp), mode = IllustrationMode.POSTER)
                }
            }
            Text(
                stringResource(Res.string.motion_preview),
                style = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 28.sp),
                color = palette.background,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 18.dp, end = 150.dp),
            )
        }

        GroupLabel(stringResource(Res.string.settings_motion))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

        GroupLabel(stringResource(Res.string.settings_higher_contrast))
        ChoicesCard {
            SwitchRow(stringResource(Res.string.settings_higher_contrast), stringResource(Res.string.settings_higher_contrast_long), settings.higherContrast) { on ->
                scope.launch { preferences.update { it.copy(higherContrast = on) } }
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
