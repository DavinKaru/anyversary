/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.milestone.MilestoneDifferences
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.milestones_custom_count
import io.github.davinkaru.anyversary.resources.milestones_intro
import io.github.davinkaru.anyversary.resources.milestones_sample_coming_up
import io.github.davinkaru.anyversary.resources.milestones_title
import io.github.davinkaru.anyversary.ui.MomentsState
import io.github.davinkaru.anyversary.ui.components.ChoicesCard
import io.github.davinkaru.anyversary.ui.components.MilestoneChoices
import io.github.davinkaru.anyversary.ui.components.MilestonesComingUp
import io.github.davinkaru.anyversary.ui.components.milestoneHint
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.screens.rememberToday
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Settings › Milestones: what appears on the timeline for every moment that hasn't made its own
 * choices. The sticky "Coming up" card shows a sample moment under the choices as they change;
 * "N moments use custom settings" leads to those moments. Changes apply at once, and reminders are
 * planned again.
 */
@Composable
fun MilestoneSettingsScreen(onBack: () -> Unit, onOpenCustom: () -> Unit, onOpenNotifications: () -> Unit) {
    val services = LocalAppServices.current
    val scope = rememberCoroutineScope()
    val settings by services.preferences.settings.collectAsState()
    val moments by rememberMoments(services.moments)
    val engine = services.reminders.milestones
    val today = rememberToday { services.reminders.today() }
    val rules = settings.milestones
    // The sample: Sam, 9,988 days old today, so something is always about to arrive.
    val sample = remember(today) {
        Moment(
            id = MomentId("sample"),
            title = "Sam’s birthday",
            phrase = null,
            date = today.minus(9_988, DateTimeUnit.DAY),
            kind = MomentKind.BIRTHDAY,
            owner = Owner.Someone("Sam"),
            headsUp = HeadsUp.NONE,
        )
    }
    val custom = (moments as? MomentsState.Loaded)?.moments?.count { MilestoneDifferences.hasOwnChoices(it) } ?: 0
    // Opening Extras retires the reveal's tip about them for good.
    LaunchedEffect(Unit) {
        if (!services.preferences.settings.value.extrasTipDone) services.preferences.update { it.copy(extrasTipDone = true) }
    }
    val sticky = LocalDensity.current.fontScale < 1.5f

    @Composable
    fun ComingUp() = MilestonesComingUp(
        title = stringResource(Res.string.milestones_sample_coming_up),
        moment = sample,
        rules = rules,
        engine = engine,
        today = today,
        accent = palette.text,
        onOpenNotifications = onOpenNotifications,
    )

    Column(Modifier.fillMaxSize().background(palette.background).safeDrawingPadding()) {
        SettingsHeader(stringResource(Res.string.milestones_title), onBack)
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(Res.string.milestones_intro), style = MaterialTheme.typography.bodyLarge, color = palette.textOnTint)
            if (custom > 0) {
                Spacer(Modifier.height(8.dp))
                ChoicesCard {
                    NavRow(pluralStringResource(Res.plurals.milestones_custom_count, custom, custom), onClick = onOpenCustom)
                }
            }
            Spacer(Modifier.height(16.dp))
            if (sticky) ComingUp()
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            if (!sticky) ComingUp()
            MilestoneChoices(
                rules = rules,
                onChange = { changed ->
                    scope.launch {
                        services.preferences.update { it.copy(milestones = changed) }
                        services.reminders.refresh()
                    }
                },
                hint = { unit -> milestoneHint(sample, rules, engine, today, unit) },
            )
            Spacer(Modifier.height(40.dp))
        }
    }
}
