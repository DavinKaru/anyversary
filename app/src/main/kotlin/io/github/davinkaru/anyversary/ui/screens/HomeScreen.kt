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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.R
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.ui.components.SettingsGlyph
import io.github.davinkaru.anyversary.ui.components.TimeMachineGlyph
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.theme.motionSpec
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.launch

/** Home: the Timeline and Tiles tabs, with the add-a-moment bar at the bottom. */
@Composable
fun HomeScreen(
    selectedTab: Screen,
    onSelectTab: (Screen) -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val timeMachineComing = stringResource(R.string.time_machine_coming)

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
            HomeBottomBar(
                onAddMoment = { onNavigate(Screen.AddMoment) },
                onTimeMachine = { scope.launch { snackbarHostState.showSnackbar(timeMachineComing) } },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Crossfade(
            targetState = selectedTab,
            animationSpec = motionSpec(tween(durationMillis = 200)),
            label = "tab",
        ) { tab ->
            when (tab) {
                Screen.Tiles -> TilesPlaceholder(padding)
                else -> TimelinePlaceholder(
                    padding = padding,
                    onOpenSample = { onNavigate(Screen.Moment(SampleMoments.piano.id)) },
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
        Tab(stringResource(R.string.tab_timeline), selectedTab == Screen.Timeline) { onSelectTab(Screen.Timeline) }
        Spacer(Modifier.width(24.dp))
        Tab(stringResource(R.string.tab_tiles), selectedTab == Screen.Tiles) { onSelectTab(Screen.Tiles) }
        Spacer(Modifier.weight(1f))
        val settings = stringResource(R.string.settings)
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

@Composable
private fun HomeBottomBar(onAddMoment: () -> Unit, onTimeMachine: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = onAddMoment,
            modifier = Modifier
                .weight(1f)
                .height(56.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(stringResource(R.string.add_a_moment), style = MaterialTheme.typography.titleMedium)
        }
        val timeMachine = stringResource(R.string.time_machine)
        Surface(
            onClick = onTimeMachine,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = timeMachine },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Box(contentAlignment = Alignment.Center) {
                TimeMachineGlyph(color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun TimelinePlaceholder(padding: PaddingValues, onOpenSample: () -> Unit) {
    val sample = SampleMoments.piano
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.timeline_placeholder),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            onClick = onOpenSample,
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(sample.colour.toColor()),
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = stringResource(R.string.sample_moment),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(text = sample.title, style = MaterialTheme.typography.titleLarge)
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
            text = stringResource(R.string.tiles_placeholder),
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

internal val MomentKind.label: Int
    get() = when (this) {
        MomentKind.BIRTHDAY -> R.string.kind_birthday
        MomentKind.ANNIVERSARY -> R.string.kind_anniversary
        MomentKind.STARTED -> R.string.kind_started
        MomentKind.ACHIEVED -> R.string.kind_achieved
        MomentKind.REMEMBRANCE -> R.string.kind_remembrance
        MomentKind.OTHER -> R.string.kind_other
    }
