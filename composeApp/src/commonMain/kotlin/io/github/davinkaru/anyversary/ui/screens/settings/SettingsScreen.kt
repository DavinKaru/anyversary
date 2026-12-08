/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.perspective.MeasurementSystem
import io.github.davinkaru.anyversary.core.settings.MotionPreference
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_done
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
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.RowDivider
import io.github.davinkaru.anyversary.ui.components.SwitchRow
import io.github.davinkaru.anyversary.ui.regionDistances
import io.github.davinkaru.anyversary.ui.screens.moment.milestonesSummary
import io.github.davinkaru.anyversary.ui.screens.setup.RadioCard
import io.github.davinkaru.anyversary.ui.screens.setup.clockTime
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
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
    val time by produceState<String?>(null) { value = clockTime(reminders.settings().deliveryTime) }
    val allowed by produceState<Boolean?>(null) { value = runCatching { reminders.notificationsEnabled() }.getOrNull() }
    var choosingDistances by rememberSaveable { mutableStateOf(false) }

    SettingsPage(stringResource(Res.string.settings), onBack) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(palette.raised).padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PrivacyGlyph(PrivacyGlyphKind.NO_INTERNET, palette.text, Modifier.size(22.dp).clearAndSetSemantics { })
            Spacer(Modifier.width(16.dp))
            Text(stringResource(Res.string.settings_privacy), style = MaterialTheme.typography.bodyLarge, color = palette.text)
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
        }

        GroupLabel(stringResource(Res.string.settings_group_facts))
        ChoicesCard {
            SwitchRow(stringResource(Res.string.settings_facts), stringResource(Res.string.settings_facts_sub), settings.showFacts) { on ->
                scope.launch { preferences.update { it.copy(showFacts = on) } }
            }
            RowDivider()
            NavRow(stringResource(Res.string.settings_distances), value = stringResource(distanceName(settings.distances ?: regionDistances())), onClick = { choosingDistances = true })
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

    if (choosingDistances) {
        val current = settings.distances ?: regionDistances()
        AlertDialog(
            onDismissRequest = { choosingDistances = false },
            containerColor = palette.raised,
            title = { Text(stringResource(Res.string.settings_distances), style = MaterialTheme.typography.headlineSmall, color = palette.text) },
            text = {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MeasurementSystem.entries.forEach { system ->
                        RadioCard(stringResource(distanceName(system)), "", system == current, palette.text) {
                            scope.launch { preferences.update { it.copy(distances = system) } }
                            choosingDistances = false
                        }
                    }
                }
            },
            confirmButton = { QuietButton(stringResource(Res.string.action_done), onClick = { choosingDistances = false }) },
        )
    }
}

internal fun motionName(motion: MotionPreference) = when (motion) {
    MotionPreference.FOLLOW_PHONE -> Res.string.motion_follow
    MotionPreference.GENTLE -> Res.string.motion_gentle
    MotionPreference.STILL -> Res.string.motion_still
}

private fun distanceName(system: MeasurementSystem) = when (system) {
    MeasurementSystem.METRIC -> Res.string.settings_kilometres
    MeasurementSystem.IMPERIAL -> Res.string.settings_miles
}
