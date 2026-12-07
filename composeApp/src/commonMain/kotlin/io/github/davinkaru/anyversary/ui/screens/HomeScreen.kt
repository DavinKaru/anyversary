/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.pluralStringResource
import kotlinx.coroutines.launch
import io.github.davinkaru.anyversary.LocalAppServices
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.Moment
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.resources.*
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.ui.components.SettingsGlyph
import io.github.davinkaru.anyversary.ui.MomentsState
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.theme.motionSpec
import io.github.davinkaru.anyversary.ui.theme.toColor

/** Home: the Timeline and Tiles tabs, with the add-a-moment bar at the bottom. */
@Composable
fun HomeScreen(
    selectedTab: Screen,
    onSelectTab: (Screen) -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    val services = LocalAppServices.current
    val reminders = services.reminders
    val waiting by reminders.waitingCelebrations.collectAsState()
    val moments by rememberMoments(services.moments)
    val today = rememberToday { reminders.today() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            HomeTabs(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                onSettings = { onNavigate(Screen.Settings) },
            )
        },
        bottomBar = {
            HomeBottomBar(onAddMoment = { onNavigate(Screen.AddMoment()) })
        },
    ) { padding ->
        Crossfade(
            targetState = selectedTab,
            animationSpec = motionSpec(tween(durationMillis = 200)),
            label = "tab",
        ) { tab ->
            when (tab) {
                Screen.Tiles -> TilesPlaceholder(padding)
                else -> if ((moments as? MomentsState.Loaded)?.moments?.isEmpty() == true) {
                    EmptyTimeline(today, padding, onAdd = { kind -> onNavigate(Screen.AddMoment(kind)) })
                } else TimelinePlaceholder(
                    padding = padding,
                    moments = (moments as? MomentsState.Loaded)?.moments.orEmpty(),
                    onOpenMoment = { id -> onNavigate(Screen.Moment(id)) },
                    waiting = waiting.size,
                    onOpenWaiting = {
                        onNavigate(Screen.Celebration())
                        scope.launch { reminders.markCelebrationsSeen() }
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeTabs(
    selectedTab: Screen,
    onSelectTab: (Screen) -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab(stringResource(Res.string.tab_timeline), selectedTab == Screen.Timeline) { onSelectTab(Screen.Timeline) }
        Spacer(Modifier.width(24.dp))
        Tab(stringResource(Res.string.tab_tiles), selectedTab == Screen.Tiles) { onSelectTab(Screen.Tiles) }
        Spacer(Modifier.weight(1f))
        val settings = stringResource(Res.string.settings)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onSettings)
                .semantics { contentDescription = settings },
            contentAlignment = Alignment.Center,
        ) {
            SettingsGlyph(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                background = MaterialTheme.colorScheme.background,
            )
        }
    }
}

@Composable
private fun Tab(title: String, selected: Boolean, onClick: () -> Unit) {
    val emphasis by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = motionSpec(tween(durationMillis = 180)),
        label = "tabEmphasis",
    )
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            Modifier
                .padding(top = 4.dp)
                .size(width = 20.dp, height = 3.dp)
                .alpha(emphasis)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

/** One full-width "Add a moment" button (cream, not the moment colour). */
@Composable
private fun HomeBottomBar(onAddMoment: () -> Unit) {
    Button(
        onClick = onAddMoment,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .height(56.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.onBackground,
            contentColor = MaterialTheme.colorScheme.background,
        ),
    ) {
        Text(stringResource(Res.string.add_a_moment), style = MaterialTheme.typography.titleMedium)
    }
}

/**
 * Until the timeline is built (Phase 6b): the moments added so far, oldest first, each opening its
 * moment screen, plus any celebrations waiting.
 */
@Composable
private fun TimelinePlaceholder(
    padding: PaddingValues,
    moments: List<Moment>,
    onOpenMoment: (MomentId) -> Unit,
    waiting: Int,
    onOpenWaiting: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(Res.string.timeline_placeholder),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Milestones that arrived while the app was closed (placeholder until Phase 6).
        if (waiting > 0) {
            Surface(
                onClick = onOpenWaiting,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Text(
                    text = pluralStringResource(Res.plurals.milestones_waiting, waiting, waiting),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
        moments.sortedBy { it.date }.forEach { moment ->
            Surface(
                onClick = { onOpenMoment(moment.id) },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(moment.colour.toColor()),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(text = moment.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = MomentWording.whenItHappened(moment) ?: stringResource(moment.kind.label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TilesPlaceholder(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(Res.string.tiles_placeholder),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MomentKind.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { kind -> KindTile(kind, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun KindTile(kind: MomentKind, modifier: Modifier = Modifier) {
    val colour: MomentColour = kind.defaultColour
    Box(
        modifier = modifier
            .height(88.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colour.toColor())
            .padding(16.dp),
        contentAlignment = Alignment.BottomStart,
    ) {
        Text(
            text = stringResource(kind.label),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.background,
        )
    }
}

internal val MomentKind.label: StringResource
    get() = when (this) {
        MomentKind.BIRTHDAY -> Res.string.kind_birthday
        MomentKind.ANNIVERSARY -> Res.string.kind_anniversary
        MomentKind.STARTED -> Res.string.kind_started
        MomentKind.ACHIEVED -> Res.string.kind_achieved
        MomentKind.REMEMBRANCE -> Res.string.kind_remembrance
        MomentKind.OTHER -> Res.string.kind_other
    }
