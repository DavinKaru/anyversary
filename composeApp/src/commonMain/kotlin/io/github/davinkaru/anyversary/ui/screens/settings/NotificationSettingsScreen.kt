/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import io.github.davinkaru.anyversary.ui.haptics.LocalHaptics
import io.github.davinkaru.anyversary.ui.haptics.HapticEvent
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import io.github.davinkaru.anyversary.ui.components.PlusGlyph
import io.github.davinkaru.anyversary.ui.components.MinusGlyph
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.reminder.NotifyLevel
import io.github.davinkaru.anyversary.core.reminder.ReminderSettings
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_done
import io.github.davinkaru.anyversary.resources.headsup_none_short
import io.github.davinkaru.anyversary.resources.notify_anniversaries
import io.github.davinkaru.anyversary.resources.notify_anniversaries_sub
import io.github.davinkaru.anyversary.resources.notify_big
import io.github.davinkaru.anyversary.resources.notify_big_sub
import io.github.davinkaru.anyversary.resources.notify_every
import io.github.davinkaru.anyversary.resources.notify_every_sub
import io.github.davinkaru.anyversary.resources.notify_headsups
import io.github.davinkaru.anyversary.resources.notify_headsups_mine
import io.github.davinkaru.anyversary.resources.notify_headsups_note
import io.github.davinkaru.anyversary.resources.notify_headsups_ours
import io.github.davinkaru.anyversary.resources.notify_headsups_remembrance
import io.github.davinkaru.anyversary.resources.notify_headsups_remembrance_value
import io.github.davinkaru.anyversary.resources.notify_headsups_someone
import io.github.davinkaru.anyversary.resources.notify_me_for
import io.github.davinkaru.anyversary.resources.notify_quiet_note
import io.github.davinkaru.anyversary.resources.notify_time_note
import io.github.davinkaru.anyversary.resources.notify_when
import io.github.davinkaru.anyversary.resources.settings_group_notifications
import io.github.davinkaru.anyversary.resources.setup_headsup_day
import io.github.davinkaru.anyversary.resources.setup_headsup_earlier
import io.github.davinkaru.anyversary.resources.setup_headsup_later
import io.github.davinkaru.anyversary.resources.setup_headsup_week
import io.github.davinkaru.anyversary.ui.components.ChoicesCard
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.RowDivider
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.screens.moment.HeadsUpChoices
import io.github.davinkaru.anyversary.ui.screens.setup.RadioCard
import io.github.davinkaru.anyversary.ui.screens.setup.clockTime
import io.github.davinkaru.anyversary.ui.screens.setup.shifted
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Which owner's default heads-up is being changed. */
private enum class Owners { MINE, SOMEONE, OURS }

/**
 * Settings › Notifications: when reminders arrive (Earlier / Later in half hours, announced), what
 * notifies (big milestones, every one, anniversaries only), then the default heads-ups for new
 * moments by whose they are. Everything is saved as it changes, and reminders are planned again.
 */
@Composable
fun NotificationSettingsScreen(onBack: () -> Unit) {
    val reminders = LocalAppServices.current.reminders
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf<ReminderSettings?>(null) }
    var changing by remember { mutableStateOf<Owners?>(null) }
    LaunchedEffect(Unit) { settings = reminders.settings() }
    fun change(update: (ReminderSettings) -> ReminderSettings) {
        settings = settings?.let(update)
        scope.launch { reminders.updateSettings(update) }
    }
    val shown = settings

    SettingsPage(stringResource(Res.string.settings_group_notifications), onBack) {
        if (shown == null) return@SettingsPage
        GroupLabel(stringResource(Res.string.notify_when))
        // The time centred between round Earlier (−) and Later (+) buttons, half an hour a step.
        ChoicesCard {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                StepButton(stringResource(Res.string.setup_headsup_earlier), { MinusGlyph(palette.text) }) {
                    change { it.copy(deliveryTime = shifted(it.deliveryTime, -30)) }
                }
                Text(
                    clockTime(shown.deliveryTime),
                    style = TextStyle(fontFamily = frauncesText(), fontSize = 44.sp, lineHeight = 50.sp),
                    color = palette.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).widthIn(min = 150.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
                StepButton(stringResource(Res.string.setup_headsup_later), { PlusGlyph(palette.text) }) {
                    change { it.copy(deliveryTime = shifted(it.deliveryTime, 30)) }
                }
            }
        }
        Text(
            stringResource(Res.string.notify_time_note),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = palette.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
        )

        GroupLabel(stringResource(Res.string.notify_me_for))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(NotifyLevel.BIG, Res.string.notify_big, Res.string.notify_big_sub),
                Triple(NotifyLevel.EVERY, Res.string.notify_every, Res.string.notify_every_sub),
                Triple(NotifyLevel.ANNIVERSARIES, Res.string.notify_anniversaries, Res.string.notify_anniversaries_sub),
            ).forEach { (level, title, subtitle) ->
                RadioCard(stringResource(title), stringResource(subtitle), shown.notifyLevel == level, palette.text) {
                    change { it.copy(notifyLevel = level) }
                }
            }
        }
        Text(
            stringResource(Res.string.notify_quiet_note),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        )

        GroupLabel(stringResource(Res.string.notify_headsups))
        val defaults = shown.headsUpDefaults
        ChoicesCard {
            NavRow(stringResource(Res.string.notify_headsups_mine), value = stringResource(headsUpName(defaults.mine)), onClick = { changing = Owners.MINE })
            RowDivider()
            NavRow(stringResource(Res.string.notify_headsups_someone), value = stringResource(headsUpName(defaults.someone)), onClick = { changing = Owners.SOMEONE })
            RowDivider()
            NavRow(stringResource(Res.string.notify_headsups_ours), value = stringResource(headsUpName(defaults.ours)), onClick = { changing = Owners.OURS })
            RowDivider()
            ValueRow(stringResource(Res.string.notify_headsups_remembrance), stringResource(Res.string.notify_headsups_remembrance_value))
        }
        Text(
            stringResource(Res.string.notify_headsups_note),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
        )
    }

    val owner = changing
    if (owner != null && shown != null) {
        val current = when (owner) {
            Owners.MINE -> shown.headsUpDefaults.mine
            Owners.SOMEONE -> shown.headsUpDefaults.someone
            Owners.OURS -> shown.headsUpDefaults.ours
        }
        HeadsUpDefaultSheet(
            title = stringResource(
                when (owner) {
                    Owners.MINE -> Res.string.notify_headsups_mine
                    Owners.SOMEONE -> Res.string.notify_headsups_someone
                    Owners.OURS -> Res.string.notify_headsups_ours
                },
            ),
            current = current,
            onSelect = { choice ->
                change { settings ->
                    val d = settings.headsUpDefaults
                    settings.copy(
                        headsUpDefaults = when (owner) {
                            Owners.MINE -> d.copy(mine = choice)
                            Owners.SOMEONE -> d.copy(someone = choice)
                            Owners.OURS -> d.copy(ours = choice)
                        },
                    )
                }
            },
            onClose = { changing = null },
        )
    }
}

/** A round 48 dp button with a 2 dp edge, for stepping the time; named by [label]. Each step ticks. */
@Composable
private fun StepButton(label: String, glyph: @Composable () -> Unit, onClick: () -> Unit) {
    val haptics = LocalHaptics.current
    Box(
        Modifier
            .size(MinTouchTarget)
            .focusRing()
            .clip(CircleShape)
            .border(2.dp, palette.controlEdge, CircleShape)
            .clickable(role = Role.Button) {
                haptics.play(HapticEvent.TICK)
                onClick()
            }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { glyph() }
}

/** The default heads-up for one kind of owner, chosen in the same bottom sheet as a moment's "Remind me". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HeadsUpDefaultSheet(title: String, current: HeadsUp, onSelect: (HeadsUp) -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheet, containerColor = palette.raised, contentColor = palette.text) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = palette.text, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(20.dp))
            HeadsUpChoices(current, palette.text, onSelect)
            Spacer(Modifier.height(20.dp))
            PrimaryButton(stringResource(Res.string.action_done), onClick = {
                scope.launch { sheet.hide() }.invokeOnCompletion { onClose() }
            })
        }
    }
}

private fun headsUpName(headsUp: HeadsUp): StringResource = when (headsUp) {
    HeadsUp.NONE -> Res.string.headsup_none_short
    HeadsUp.DAY_BEFORE -> Res.string.setup_headsup_day
    HeadsUp.WEEK_BEFORE -> Res.string.setup_headsup_week
}

