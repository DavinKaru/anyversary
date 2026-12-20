/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import io.github.davinkaru.anyversary.resources.settings_miles_short
import io.github.davinkaru.anyversary.resources.settings_km_short
import io.github.davinkaru.anyversary.ui.components.Segmented
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.perspective.MeasurementSystem
import io.github.davinkaru.anyversary.core.settings.MotionPreference
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.motion_follow
import io.github.davinkaru.anyversary.resources.motion_gentle
import io.github.davinkaru.anyversary.resources.motion_still
import io.github.davinkaru.anyversary.resources.settings
import io.github.davinkaru.anyversary.resources.settings_about
import io.github.davinkaru.anyversary.resources.settings_backup
import io.github.davinkaru.anyversary.resources.settings_debug
import io.github.davinkaru.anyversary.resources.settings_distances
import io.github.davinkaru.anyversary.resources.settings_facts
import io.github.davinkaru.anyversary.resources.settings_facts_sub
import io.github.davinkaru.anyversary.resources.settings_group_about
import io.github.davinkaru.anyversary.resources.settings_group_display
import io.github.davinkaru.anyversary.resources.settings_group_facts
import io.github.davinkaru.anyversary.resources.settings_group_milestones
import io.github.davinkaru.anyversary.resources.settings_group_moments
import io.github.davinkaru.anyversary.resources.settings_group_notifications
import io.github.davinkaru.anyversary.resources.settings_higher_contrast
import io.github.davinkaru.anyversary.resources.settings_haptics
import io.github.davinkaru.anyversary.resources.settings_haptics_long
import io.github.davinkaru.anyversary.resources.settings_higher_contrast_long
import io.github.davinkaru.anyversary.resources.settings_kilometres
import io.github.davinkaru.anyversary.resources.settings_last_copy
import io.github.davinkaru.anyversary.resources.settings_last_copy_never
import io.github.davinkaru.anyversary.resources.settings_miles
import io.github.davinkaru.anyversary.resources.settings_milestones_subtitle
import io.github.davinkaru.anyversary.resources.settings_milestones_timeline
import io.github.davinkaru.anyversary.resources.settings_motion
import io.github.davinkaru.anyversary.resources.settings_notifications_allowed
import io.github.davinkaru.anyversary.resources.settings_notifications_off
import io.github.davinkaru.anyversary.resources.settings_notifications_row
import io.github.davinkaru.anyversary.resources.settings_notifications_status
import io.github.davinkaru.anyversary.resources.settings_notifications_turn_on
import io.github.davinkaru.anyversary.resources.settings_privacy
import io.github.davinkaru.anyversary.resources.settings_version
import io.github.davinkaru.anyversary.ui.components.ChoicesCard
import io.github.davinkaru.anyversary.ui.components.PrivacyGlyph
import io.github.davinkaru.anyversary.ui.components.PrivacyGlyphKind
import io.github.davinkaru.anyversary.ui.components.RowDivider
import io.github.davinkaru.anyversary.ui.components.SwitchRow
import io.github.davinkaru.anyversary.ui.regionDistances
import io.github.davinkaru.anyversary.ui.screens.moment.milestonesSummary
import io.github.davinkaru.anyversary.ui.screens.setup.clockTime
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.jetbrains.compose.resources.stringResource

/**
 * Settings: a privacy note, then Notifications, Milestones, Motion and display, Perspective facts,
 * Your moments and About, each a card of rows.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMilestones: () -> Unit,
    onOpenMotion: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val services = LocalAppServices.current
    val preferences = services.preferences
    val reminders = services.reminders
    val settings by preferences.settings.collectAsState()
    val scope = rememberCoroutineScope()
    // Shown at once as last known (read after launch, off the main thread), then read again in
    // case they changed, so the rows never open blank.
    val known by reminders.knownSettings.collectAsState()
    val allowed by reminders.notificationsAllowed.collectAsState()
    LaunchedEffect(reminders) { withContext(Dispatchers.Default) { reminders.readSettingsValues() } }
    val time = known?.let { clockTime(it.deliveryTime) }

    SettingsPage(stringResource(Res.string.settings), onBack) {
        // A quiet note: the wifi-off glyph on a small disc, then the line.
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.text.copy(alpha = 0.05f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(palette.raised), contentAlignment = Alignment.Center) {
                PrivacyGlyph(PrivacyGlyphKind.NO_INTERNET, palette.text, Modifier.size(18.dp).clearAndSetSemantics { })
            }
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(Res.string.settings_privacy),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = palette.textOnTint,
            )
        }

        GroupLabel(stringResource(Res.string.settings_group_notifications))
        ChoicesCard {
            NavRow(stringResource(Res.string.settings_notifications_row), value = time, onClick = onOpenNotifications)
            RowDivider()
            when (allowed) {
                false -> NavRow(
                    stringResource(Res.string.settings_notifications_status),
                    value = stringResource(Res.string.settings_notifications_off),
                    subtitle = stringResource(Res.string.settings_notifications_turn_on),
                    onClick = reminders::openNotificationSettings,
                )
                else -> ValueRow(
                    stringResource(Res.string.settings_notifications_status),
                    if (allowed == true) stringResource(Res.string.settings_notifications_allowed) else "",
                )
            }
        }

        GroupLabel(stringResource(Res.string.settings_group_milestones))
        ChoicesCard {
            NavRow(
                stringResource(Res.string.settings_milestones_timeline),
                value = milestonesSummary(settings.milestones),
                subtitle = stringResource(Res.string.settings_milestones_subtitle),
                onClick = onOpenMilestones,
            )
        }

        GroupLabel(stringResource(Res.string.settings_group_display))
        ChoicesCard {
            NavRow(stringResource(Res.string.settings_motion), value = stringResource(motionName(settings.motion)), onClick = onOpenMotion)
            RowDivider()
            SwitchRow(stringResource(Res.string.settings_higher_contrast), stringResource(Res.string.settings_higher_contrast_long), settings.higherContrast) { on ->
                scope.launch { preferences.update { it.copy(higherContrast = on) } }
            }
            RowDivider()
            SwitchRow(stringResource(Res.string.settings_haptics), stringResource(Res.string.settings_haptics_long), settings.haptics) { on ->
                scope.launch { preferences.update { it.copy(haptics = on) } }
            }
        }

        GroupLabel(stringResource(Res.string.settings_group_facts))
        ChoicesCard {
            SwitchRow(stringResource(Res.string.settings_facts), stringResource(Res.string.settings_facts_sub), settings.showFacts) { on ->
                scope.launch { preferences.update { it.copy(showFacts = on) } }
            }
            RowDivider()
            DistancesRow(settings.distances ?: regionDistances()) { system ->
                scope.launch { preferences.update { it.copy(distances = system) } }
            }
        }

        GroupLabel(stringResource(Res.string.settings_group_moments))
        ChoicesCard {
            NavRow(
                stringResource(Res.string.settings_backup),
                subtitle = settings.lastCopy?.let { stringResource(Res.string.settings_last_copy, io.github.davinkaru.anyversary.core.reminder.MomentWording.date(it)) }
                    ?: stringResource(Res.string.settings_last_copy_never),
                onClick = onOpenBackup,
            )
        }

        GroupLabel(stringResource(Res.string.settings_group_about))
        ChoicesCard {
            NavRow(stringResource(Res.string.settings_about), value = stringResource(Res.string.settings_version, services.version), onClick = onOpenAbout)
            // Debug builds only: the reminder test screen, the gallery and the perspective preview.
            services.openDebugTools?.let { open ->
                RowDivider()
                NavRow(stringResource(Res.string.settings_debug), onClick = open)
            }
        }
    }
}

internal fun motionName(motion: MotionPreference) = when (motion) {
    MotionPreference.FOLLOW_PHONE -> Res.string.motion_follow
    MotionPreference.GENTLE -> Res.string.motion_gentle
    MotionPreference.STILL -> Res.string.motion_still
}

/**
 * "Distances in" with a one-tap km | miles choice at the row's end, the chosen one filled cream. A
 * radio group named by the row, so screen readers say "Distances in: Kilometres, selected".
 */
@Composable
private fun DistancesRow(current: MeasurementSystem, onChange: (MeasurementSystem) -> Unit) {
    val title = stringResource(Res.string.settings_distances)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Read through the choices, which carry the row's name.
        Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.text, modifier = Modifier.weight(1f).clearAndSetSemantics { })
        Spacer(Modifier.width(12.dp))
        Segmented(
            options = listOf(
                MeasurementSystem.METRIC to stringResource(Res.string.settings_km_short),
                MeasurementSystem.IMPERIAL to stringResource(Res.string.settings_miles_short),
            ),
            selected = current,
            accent = palette.text,
            modifier = Modifier.width(IntrinsicSize.Max),
            label = title,
            spoken = mapOf(
                MeasurementSystem.METRIC to stringResource(Res.string.settings_kilometres),
                MeasurementSystem.IMPERIAL to stringResource(Res.string.settings_miles),
            ),
            onSelect = onChange,
        )
    }
}
