/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import io.github.davinkaru.anyversary.ui.haptics.LocalHaptics
import io.github.davinkaru.anyversary.ui.haptics.HapticEvent
import io.github.davinkaru.anyversary.ui.haptics.tickingSelectable
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.datetime.minus
import kotlinx.datetime.DateTimeUnit
import io.github.davinkaru.anyversary.ui.launch.LocalLaunch
import io.github.davinkaru.anyversary.ui.launch.LaunchSequence
import io.github.davinkaru.anyversary.ui.launch.LaunchKind
import io.github.davinkaru.anyversary.ui.launch.LaunchEasing
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import io.github.davinkaru.anyversary.core.home.TimelineSections
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.home.HomeTiles
import io.github.davinkaru.anyversary.core.home.HomeTimeline
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.add_a_moment
import io.github.davinkaru.anyversary.resources.app_name
import io.github.davinkaru.anyversary.resources.kind_achieved
import io.github.davinkaru.anyversary.resources.kind_anniversary
import io.github.davinkaru.anyversary.resources.kind_birthday
import io.github.davinkaru.anyversary.resources.kind_other
import io.github.davinkaru.anyversary.resources.kind_remembrance
import io.github.davinkaru.anyversary.resources.kind_started
import io.github.davinkaru.anyversary.resources.settings
import io.github.davinkaru.anyversary.resources.tab_tiles
import io.github.davinkaru.anyversary.resources.tab_timeline
import io.github.davinkaru.anyversary.ui.MomentsState
import io.github.davinkaru.anyversary.ui.components.IconButton
import io.github.davinkaru.anyversary.ui.components.PlusGlyph
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.SettingsGlyph
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.components.frostedBackdrop
import io.github.davinkaru.anyversary.ui.components.rememberFrostedBars
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.theme.frauncesDisplay
import io.github.davinkaru.anyversary.ui.theme.frauncesItalic
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Home: the Timeline and Tiles tabs under a frosted header, with "Add a moment" in a soft fog at
 * the bottom. The page runs under both, blurred where it passes beneath them.
 */
@Composable
fun HomeScreen(
    selectedTab: Screen,
    onSelectTab: (Screen) -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    val services = LocalAppServices.current
    val reminders = services.reminders
    val waiting by reminders.waitingCelebrations.collectAsState()
    val deleted by services.deletion.pending.collectAsState()
    val moments by rememberMoments(services.moments)
    val settings by services.preferences.settings.collectAsState()
    val today = rememberToday { reminders.today() }
    val scope = rememberCoroutineScope()
    val bars = rememberFrostedBars()
    val density = LocalDensity.current

    val loaded = (moments as? MomentsState.Loaded)?.moments
    val engine = reminders.milestones
    // The milestone defaults are a key: changing them in settings redraws home on the way back.
    // The timeline starts a year ahead and reaches further each time it's scrolled near the top.
    // Built off the main thread: a century of milestones for every moment is real work.
    var horizonDays by rememberSaveable { mutableIntStateOf(HomeTimeline.HORIZON_DAYS) }
    // Kept with the reach it was built for, so a wider one is asked for only once the last has arrived.
    val built by produceState<Pair<Int, TimelineSections>?>(null, loaded, today, settings.milestones, horizonDays) {
        val moments = loaded ?: return@produceState
        val reach = horizonDays
        value = reach to withContext(Dispatchers.Default) { HomeTimeline.build(moments, engine, today, reach) }
    }
    val timeline = built?.second
    val builtReach = built?.first ?: horizonDays
    val tiles = remember(loaded, today, settings.milestones) { loaded?.let { HomeTiles.build(it, engine, today) } }

    // The splash holds until the tab it opens on can be drawn, then the launch plays over it.
    val launch = LocalLaunch.current
    val showing = loaded != null && (loaded.isEmpty() || if (selectedTab.isTiles) tiles != null else timeline != null)
    LaunchedEffect(showing) { if (showing) launch.ready() }
    // Where today's moment lands: the Today marker on the page in view, if it has one.
    val landOnToday: (Offset) -> Unit = { at -> if (!launch.started) launch.todayTarget = at }

    // The pager follows the tab chosen (a tap slides to it, at once when nothing may move), and a
    // swipe that settles on the other page chooses that tab.
    val reducedMotion = LocalReducedMotion.current
    val pager = rememberPagerState(initialPage = selectedTab.page) { 2 }
    LaunchedEffect(selectedTab) {
        if (pager.currentPage != selectedTab.page) {
            if (reducedMotion) pager.scrollToPage(selectedTab.page) else pager.animateScrollToPage(selectedTab.page)
        }
    }
    LaunchedEffect(pager.settledPage) {
        val settled = if (pager.settledPage == TILES_PAGE) Screen.Tiles else Screen.Timeline
        if (settled != selectedTab) onSelectTab(settled)
    }
    // A tick as a swipe passes halfway to the other tab. A tapped tab ticked on the tap, so the
    // slide it starts doesn't tick again.
    val haptics = LocalHaptics.current
    var tappedPage by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(pager) {
        var shown = pager.currentPage
        snapshotFlow { pager.currentPage }.collect { page ->
            if (page != shown && page != tappedPage) haptics.play(HapticEvent.TICK)
            shown = page
        }
    }
    LaunchedEffect(pager.settledPage) { if (pager.settledPage == tappedPage) tappedPage = null }
    // Tapping Timeline while on the timeline glides back to today, as "Back to today" does.
    var backToToday by remember { mutableIntStateOf(0) }
    // Which side Today is on while it's out of view, as the timeline reports it.
    var todayAway by remember { mutableStateOf<TodayAway?>(null) }
    val selectTab: (Screen) -> Unit = { tab ->
        if (tab.page != pager.targetPage) tappedPage = tab.page else if (!tab.isTiles) backToToday++
        onSelectTab(tab)
    }

    Box(Modifier.fillMaxSize().background(palette.background)) {
        // Room for the bars, so the first and last things on the page can scroll clear of them.
        val padding = with(density) {
            PaddingValues(top = bars.headerBottom.toDp(), bottom = (bars.pageHeight - bars.fogTop).coerceAtLeast(0f).toDp())
        }
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { bars.pageHeight = it.height.toFloat() }
                .frostedBackdrop(bars),
        ) {
            // Timeline and Tiles side by side: a tab tap slides to the other, and a swipe moves between them.
            HorizontalPager(
                state = pager,
                // With nothing added yet there's only the empty timeline, so there's nowhere to swipe.
                userScrollEnabled = !loaded.isNullOrEmpty(),
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { pageIndex ->
                val onTiles = pageIndex == TILES_PAGE
                when {
                    loaded == null -> Unit
                    loaded.isEmpty() -> EmptyTimeline(
                        today,
                        padding,
                        onAdd = { kind -> onNavigate(Screen.AddMoment(kind)) },
                        onTodayPlaced = landOnToday.takeIf { pageIndex == pager.currentPage },
                    )
                    onTiles -> tiles?.let {
                        TilesTab(
                            tiles = it,
                            padding = padding,
                            onOpenMoment = { id -> onNavigate(Screen.Moment(id)) },
                            onCelebrate = { id -> onNavigate(Screen.Celebration(id)) },
                            shared = pageIndex == pager.currentPage,
                        )
                    }
                    else -> timeline?.let {
                        TimelineTab(
                            timeline = it,
                            today = today,
                            bars = bars,
                            reach = builtReach,
                            onNearTop = {
                                if (builtReach == horizonDays) HomeTimeline.widerHorizon(horizonDays)?.let { wider -> horizonDays = wider }
                            },
                            waiting = waiting.size,
                            onOpenMoment = { id -> onNavigate(Screen.Moment(id)) },
                            onCelebrate = { id -> onNavigate(Screen.Celebration(id)) },
                            onOpenWaiting = {
                                onNavigate(Screen.Celebration())
                                scope.launch { reminders.markCelebrationsSeen() }
                            },
                            shared = pageIndex == pager.currentPage,
                            onTodayPlaced = landOnToday.takeIf { pageIndex == pager.currentPage },
                            backToToday = backToToday,
                            onTodayAway = { todayAway = it },
                        )
                    }
                }
            }
        }
        HomeHeader(
            // The tab lights up as soon as a swipe heads for it.
            selectedTab = if (pager.targetPage == TILES_PAGE) Screen.Tiles else Screen.Timeline,
            today = MomentWording.headerDate(today),
            yesterday = MomentWording.headerDate(today.minus(1, DateTimeUnit.DAY)),
            onSelectTab = selectTab,
            onSettings = { onNavigate(Screen.Settings) },
            modifier = Modifier.align(Alignment.TopCenter).onSizeChanged { bars.headerBottom = it.height.toFloat() },
        )
        HomeFog(
            deleted = deleted != null,
            onUndo = { scope.launch { services.deletion.undo() } },
            onAddMoment = { onNavigate(Screen.AddMoment()) },
            modifier = Modifier.align(Alignment.BottomCenter).onGloballyPositioned { bars.fogTop = it.positionInParent().y },
        )
        // Last, so it sits above the header and the fog and neither fades or covers it. Only on the
        // timeline (it goes as a swipe heads for the tiles).
        BackToToday(
            away = todayAway.takeIf { pager.targetPage != TILES_PAGE && !loaded.isNullOrEmpty() },
            bars = bars,
            onClick = { backToToday++ },
        )
    }
}

/** The fog's clear top, above what it holds: the page shows through here, and nothing sits in it. */
internal val FogClearTop = 64.dp

/** Which page of home's pager a tab is: the timeline first, then the tiles. */
private const val TILES_PAGE = 1
private val Screen.isTiles: Boolean get() = this == Screen.Tiles
private val Screen.page: Int get() = if (this == Screen.Tiles) TILES_PAGE else 0

/**
 * The frosted header: the wordmark and settings, then the two tabs and today's date. The glass
 * deepens toward the tabs (about 50% at the top edge to 85% at the bottom), so they stay readable
 * over bright cards passing beneath.
 */
@Composable
private fun HomeHeader(
    selectedTab: Screen,
    today: String,
    yesterday: String,
    onSelectTab: (Screen) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = palette.headerGlass
    val edge = palette.text.copy(alpha = 0.09f)
    val launch = LocalLaunch.current
    Column(
        modifier
            .fillMaxWidth()
            // The glass takes every touch on it, so a tap on the header never opens a card that has
            // scrolled beneath it. (A touch reaches only the topmost thing that handles touches.)
            .pointerInput(Unit) { }
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(glass.copy(alpha = 0.5f), glass.copy(alpha = 0.85f))))
                // A faint edge where the glass ends.
                drawLine(edge, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
            }
            .statusBarsPadding()
            .padding(start = 20.dp, end = 18.dp, top = 6.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.app_name),
                style = TextStyle(fontFamily = frauncesItalic(), fontStyle = FontStyle.Italic, fontSize = 22.sp, lineHeight = 28.sp),
                color = palette.text,
                modifier = Modifier.weight(1f).dropsIn(launch, 100f),
            )
            IconButton(stringResource(Res.string.settings), onSettings, Modifier.dropsIn(launch, 180f), circle = true) {
                SettingsGlyph(color = palette.text, background = glass, modifier = Modifier.size(20.dp))
            }
        }
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(end = 2.dp)) {
            // The tabs' own padding sits outside the text, so the first title lines up with the wordmark.
            Row(Modifier.weight(1f).offset(x = (-6).dp).dropsIn(launch, 240f).selectableGroup(), verticalAlignment = Alignment.Bottom) {
                HomeTab(stringResource(Res.string.tab_timeline), selected = !selectedTab.isTiles) { onSelectTab(Screen.Timeline) }
                Spacer(Modifier.width(4.dp))
                HomeTab(stringResource(Res.string.tab_tiles), selected = selectedTab.isTiles) { onSelectTab(Screen.Tiles) }
            }
            RollingDate(today, yesterday, launch, Modifier.padding(bottom = 10.dp, start = 8.dp))
        }
    }
}

/** On opening, drops 10 dp into place with a fade, over 0.45 s from [start] ms. */
private fun Modifier.dropsIn(launch: LaunchSequence, start: Float): Modifier = graphicsLayer {
    val drop = launch.progress(LaunchKind.HOME, start, 450f, LaunchEasing.Settle)
    translationY = -10.dp.toPx() * (1f - drop)
    alpha = drop.coerceIn(0f, 1f)
}

/**
 * Today's date in the header. On opening it rolls over from yesterday's (0.45 s from 0.35 s):
 * yesterday's slides up and out as today's comes up into its place. Only today's is read out.
 */
@Composable
private fun RollingDate(today: String, yesterday: String, launch: LaunchSequence, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp)
    Box(modifier.clipToBounds(), contentAlignment = Alignment.CenterEnd) {
        Text(
            yesterday,
            style = style,
            color = palette.textOnTint,
            modifier = Modifier
                .graphicsLayer {
                    val roll = launch.progress(LaunchKind.HOME, 350f, 450f, LaunchEasing.Settle)
                    translationY = -size.height * roll
                    alpha = 1f - roll
                }
                .clearAndSetSemantics { },
        )
        Text(
            today,
            style = style,
            color = palette.textOnTint,
            modifier = Modifier.graphicsLayer {
                val roll = launch.progress(LaunchKind.HOME, 350f, 450f, LaunchEasing.Settle)
                translationY = size.height * (1f - roll)
                alpha = roll
            },
        )
    }
}

/** A tab: a large Fraunces title, cream when selected and grey when not, with no underline. */
@Composable
private fun HomeTab(title: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = title,
        style = TextStyle(fontFamily = frauncesDisplay(), fontSize = 28.sp, lineHeight = 32.sp),
        color = if (selected) palette.text else palette.textSecondary,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .focusRing(10.dp)
            .clip(RoundedCornerShape(10.dp))
            .tickingSelectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/**
 * The bottom bar as a soft fog, not a panel: no edge, the background fading in from clear at the
 * top to nearly solid behind the button (the blur beneath fades in the same way).
 */
@Composable
private fun HomeFog(deleted: Boolean, onUndo: () -> Unit, onAddMoment: () -> Unit, modifier: Modifier = Modifier) {
    val background = palette.background
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(Brush.verticalGradient(0f to background.copy(alpha = 0f), 0.45f to background.copy(alpha = 0.72f), 1f to background.copy(alpha = 0.94f)))
            }
            .padding(top = FogClearTop)
            // Below the clear top of the fog, it takes every touch, so a tap beside or under the
            // button never opens a card faintly visible beneath. Cards above it stay tappable.
            .pointerInput(Unit) { }
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
    ) {
        // Just after "Delete all moments": the 10-second Undo, above "Add a moment".
        if (deleted) {
            DeletedMessage(onUndo = onUndo)
            Spacer(Modifier.height(28.dp))
        }
        // On opening, it rises 28 dp from 96% with a small spring, and its plus turns into place.
        val launch = LocalLaunch.current
        PrimaryButton(
            text = stringResource(Res.string.add_a_moment),
            onClick = onAddMoment,
            modifier = Modifier.graphicsLayer {
                val rise = launch.progress(LaunchKind.HOME, 200f, 550f, LaunchEasing.Spring)
                translationY = 28.dp.toPx() * (1f - rise)
                scaleX = 0.96f + 0.04f * rise
                scaleY = scaleX
                alpha = launch.progress(LaunchKind.HOME, 200f, 250f)
            },
            leading = {
                PlusGlyph(
                    palette.background,
                    Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = -90f * (1f - launch.progress(LaunchKind.HOME, 450f, 500f, LaunchEasing.Settle)) }
                        .clearAndSetSemantics { },
                    strokeWidth = 2.2.dp,
                )
            },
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
