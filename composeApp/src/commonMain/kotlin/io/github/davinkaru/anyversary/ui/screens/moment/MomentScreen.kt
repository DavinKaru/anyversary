/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import io.github.davinkaru.anyversary.ui.haptics.QuietHaptics
import io.github.davinkaru.anyversary.resources.moment_edit
import io.github.davinkaru.anyversary.resources.moment_back_home
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.IntSize
import io.github.davinkaru.anyversary.ui.components.LocalSharedTransitionScope
import io.github.davinkaru.anyversary.ui.components.frostedBackdrop
import io.github.davinkaru.anyversary.ui.components.rememberFrostedBars
import io.github.davinkaru.anyversary.resources.moment_remind_me
import io.github.davinkaru.anyversary.resources.moment_share
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.components.LocalScreenTransitionScope
import io.github.davinkaru.anyversary.ui.navigation.LocalPageChange
import io.github.davinkaru.anyversary.ui.navigation.Screen
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.home.HomeTiles
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_back
import io.github.davinkaru.anyversary.resources.action_done
import io.github.davinkaru.anyversary.resources.moment_next
import io.github.davinkaru.anyversary.resources.moment_position
import io.github.davinkaru.anyversary.resources.moment_position_short
import io.github.davinkaru.anyversary.resources.moment_previous
import io.github.davinkaru.anyversary.resources.moment_settings
import io.github.davinkaru.anyversary.resources.setup_headsup_day
import io.github.davinkaru.anyversary.resources.setup_headsup_day_sub
import io.github.davinkaru.anyversary.resources.setup_headsup_headline
import io.github.davinkaru.anyversary.resources.setup_headsup_none
import io.github.davinkaru.anyversary.resources.setup_headsup_none_sub
import io.github.davinkaru.anyversary.resources.setup_headsup_subline
import io.github.davinkaru.anyversary.resources.setup_headsup_week
import io.github.davinkaru.anyversary.resources.setup_headsup_week_sub
import io.github.davinkaru.anyversary.resources.setup_save_failed
import io.github.davinkaru.anyversary.ui.MomentsState
import io.github.davinkaru.anyversary.ui.components.BackGlyph
import io.github.davinkaru.anyversary.ui.components.EditGlyph
import io.github.davinkaru.anyversary.ui.components.ForwardGlyph
import io.github.davinkaru.anyversary.ui.components.IconButton
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import io.github.davinkaru.anyversary.ui.components.PageDots
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.screens.rememberToday
import io.github.davinkaru.anyversary.ui.screens.setup.RadioCard
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.motionSpec
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource

/** Up to this many moments, the deck shows a dot for each; beyond it, "3 of 12". */
private const val MAX_DOTS = 8

/**
 * A moment's card, in a deck of every moment: swipe, or use Previous and Next either side of the
 * dots ("Moment 3 of 6"). The deck runs in the order of Tiles (the closest milestone first) and
 * keeps its order while it's open, so a change made in settings doesn't move the page. Turning the
 * page tells [onTurnPage], so the back stack (and the edit button) follow the moment showing.
 */
@Composable
fun MomentScreen(
    screen: io.github.davinkaru.anyversary.ui.navigation.Screen.Moment,
    onBack: () -> Unit,
    onTurnPage: (MomentId) -> Unit,
    onEdit: (MomentId) -> Unit,
    onShare: (MomentId) -> Unit,
) {
    val services = LocalAppServices.current
    // Saving one moment hands every screen a whole new list. The deck reads it only through
    // lookups, so a save recomposes the one page showing that moment, not the whole screen.
    val moments = rememberMoments(services.moments)
    val settings by services.preferences.settings.collectAsState()
    val today = rememberToday { services.reminders.today() }
    val engine = services.reminders.milestones
    val isLoaded by remember(moments) { derivedStateOf { moments.value is MomentsState.Loaded } }
    val byId = remember(moments) { derivedStateOf { (moments.value as? MomentsState.Loaded)?.moments?.associateBy { it.id.value }.orEmpty() } }

    // The deck's order, set once it loads; later, deleted moments drop out and new ones join the end.
    var order by rememberSaveable { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(moments, engine) {
        snapshotFlow { (moments.value as? MomentsState.Loaded)?.moments }.collect { loaded ->
            if (loaded == null) return@collect
            val known = order
            val updated = if (known == null) {
                HomeTiles.build(loaded, engine, today).map { it.moment.id.value }
            } else {
                val present = loaded.map { it.id.value }.toSet()
                known.filter { it in present } + loaded.map { it.id.value }.filter { it !in known }
            }
            if (updated != known) order = updated
        }
    }
    val ids = order
    val start = ids?.indexOf(screen.id.value) ?: -1

    if (!isLoaded || ids == null) {
        Box(Modifier.fillMaxSize().background(palette.background))
        return
    }
    if (start < 0 || ids.isEmpty()) {
        // The moment is gone (deleted, or a notification for one that no longer exists).
        LaunchedEffect(Unit) { onBack() }
        Box(Modifier.fillMaxSize().background(palette.background))
        return
    }

    val pager = rememberPagerState(initialPage = start) { ids.size }
    val scope = rememberCoroutineScope()
    val reduced = LocalReducedMotion.current
    var reminding by remember { mutableStateOf<MomentId?>(null) }

    LaunchedEffect(pager, ids) {
        snapshotFlow { pager.settledPage }.collect { page ->
            ids.getOrNull(page)?.let { onTurnPage(MomentId(it)) }
        }
    }

    // What the screen around the cards needs of the moment showing: not its count or its settings,
    // so saving it leaves the header, the tint and the bar alone.
    val current by remember(pager, ids) {
        derivedStateOf { byId.value[ids.getOrNull(pager.currentPage)]?.let { DeckLook(it.id, it.colour, it.kind) } }
    }
    val colour = current?.colour?.toColor() ?: palette.text
    val background by animateColorAsState(
        targetValue = if (current?.kind == MomentKind.REMEMBRANCE) palette.remembranceBackground else palette.tinted(colour),
        animationSpec = motionSpec(tween(300)),
        label = "deck background",
    )

    // The bar acts on the moment showing. Paging onto a remembrance, it fades out still showing
    // the last moment it served, so it never flashes another colour on the way.
    var lastShown by remember { mutableStateOf<DeckLook?>(null) }
    val barMoment = current?.takeIf { it.kind != MomentKind.REMEMBRANCE } ?: lastShown
    SideEffect { if (barMoment != lastShown) lastShown = barMoment }
    // The bar's height as last laid out (kept while it's hidden), read by each page as it's laid
    // out. Measured afresh when the text size changes.
    val fontScale = LocalDensity.current.fontScale
    val barHeight = remember(fontScale) { mutableIntStateOf(0) }
    val barRoom: () -> Int = remember(barHeight) { { barHeight.intValue } }
    // At the largest text sizes the bar would take more than a third of the screen: then the
    // buttons go back under the card and scroll with it.
    var deckHeight by remember { mutableIntStateOf(0) }
    val inline by remember(barHeight) { derivedStateOf { deckHeight > 0 && barHeight.intValue * 3 > deckHeight } }

    // The header is frosted glass over the deck, as on home: the card scrolls up under it, blurred.
    val frost = rememberFrostedBars()
    var underHeader by remember { mutableStateOf(false) }
    val headerRoom: () -> Int = remember(frost) { { frost.headerBottom.toInt() } }

    fun turnTo(page: Int) {
        scope.launch { if (reduced) pager.scrollToPage(page) else pager.animateScrollToPage(page) }
    }

    // The page runs to every edge. The cards scroll up under the header, frosted glass as on home,
    // and down under the bar, behind the home indicator or gesture bar; each card's scrolling
    // content keeps clear of both, so its first and last rows can always be read.
    // The header is measured first, in the same pass, so the cards start below it from the very first
    // frame (the card growing in from home takes its place from that frame).
    Layout(
        modifier = Modifier.fillMaxSize().background(background),
        content = {
        // Only the card scrolls: "Share moment" and "Remind me" sit in one bar for the whole deck,
        // fixed at the bottom, and the cards slide and scroll beneath it.
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .onSizeChanged { deckHeight = it.height }
                .frostedBackdrop(frost),
        ) {
            HorizontalPager(
                state = pager,
                key = { ids[it] },
                // The card is read first, then the bar.
                modifier = Modifier.fillMaxSize().semantics { isTraversalGroup = true },
                verticalAlignment = Alignment.Top,
            ) { page ->
                val id = ids[page]
                val shown by remember(id) { derivedStateOf { byId.value[id] } }
                val moment = shown
                // A remembrance's card is quiet: no haptics.
                if (moment != null) QuietHaptics(quiet = moment.kind == MomentKind.REMEMBRANCE) {
                    MomentCardPage(
                        moment = moment,
                        today = today,
                        engine = engine,
                        // The milestone defaults are a key, so the card follows a change in settings.
                        defaults = settings.milestones,
                        onRemindMe = { reminding = moment.id },
                        onShare = { onShare(moment.id) },
                        // Only the card on show takes the parts travelling in from home.
                        shared = page == pager.currentPage,
                        headerRoom = headerRoom,
                        // A remembrance has no buttons, so no bar to make room for.
                        barRoom = barRoom.takeIf { !inline && moment.kind != MomentKind.REMEMBRANCE },
                        // The page showing says whether its card has scrolled under the header.
                        onUnderHeader = if (page == pager.currentPage) { under -> underHeader = under } else null,
                    )
                }
            }
            if (!inline) MomentBar(
                look = barMoment,
                visible = current.let { it != null && it.kind != MomentKind.REMEMBRANCE },
                fog = { background },
                onShare = { barMoment?.let { onShare(it.id) } },
                onRemindMe = { reminding = barMoment?.id },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { if (it.height > 0) barHeight.intValue = it.height }
                    .semantics { isTraversalGroup = true },
            )
        }
        val glass = background
        val edge = palette.text.copy(alpha = 0.09f)
        // The glass's edge shows only while the card is under it: at rest the header is seamless.
        val edgeShows = animateFloatAsState(if (underHeader) 1f else 0f, motionSpec(tween(150)), label = "header edge")
        Row(
            Modifier
                .fillMaxWidth()
                // Read before the card.
                .semantics { isTraversalGroup = true; traversalIndex = -1f }
                // The glass takes every touch on it, so a tap on the header never reaches the card
                // scrolled beneath it.
                .pointerInput(Unit) { }
                // The page's own tint, deepening toward the header's edge as home's glass does.
                .drawBehind {
                    drawRect(Brush.verticalGradient(listOf(glass.copy(alpha = 0.5f), glass.copy(alpha = 0.85f))))
                    if (edgeShows.value > 0f) drawLine(edge.copy(alpha = edge.alpha * edgeShows.value), Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
                }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(stringResource(Res.string.moment_back_home), onBack, circle = true) { BackGlyph(palette.text, Modifier.size(20.dp)) }
            Spacer(Modifier.weight(1f))
            val page = pager.currentPage
            if (page > 0) {
                IconButton(stringResource(Res.string.moment_previous), { turnTo(page - 1) }) { BackGlyph(palette.text, Modifier.size(18.dp)) }
            } else {
                Spacer(Modifier.size(MinTouchTarget))
            }
            val position = stringResource(Res.string.moment_position, page + 1, ids.size)
            val dotsModifier = Modifier.padding(horizontal = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }
            if (ids.size <= MAX_DOTS) {
                PageDots(current = page, total = ids.size, colour = colour, label = position, modifier = dotsModifier)
            } else {
                Text(
                    stringResource(Res.string.moment_position_short, page + 1, ids.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.text,
                    modifier = dotsModifier.semantics { contentDescription = position },
                )
            }
            if (page < ids.lastIndex) {
                IconButton(stringResource(Res.string.moment_next), { turnTo(page + 1) }) { ForwardGlyph(palette.text, Modifier.size(18.dp)) }
            } else {
                Spacer(Modifier.size(MinTouchTarget))
            }
            Spacer(Modifier.weight(1f))
            val showing = ids.getOrNull(page)
            IconButton(stringResource(Res.string.moment_edit), { showing?.let { onEdit(MomentId(it)) } }, circle = true) { EditGlyph(palette.text, Modifier.size(18.dp)) }
        }
        },
    ) { (deck, header), constraints ->
        val headerPlaced = header.measure(constraints.copy(minHeight = 0))
        frost.headerBottom = headerPlaced.height.toFloat()
        val deckPlaced = deck.measure(constraints)
        layout(constraints.maxWidth, constraints.maxHeight) {
            deckPlaced.place(0, 0)
            // Over the deck: the glass the card scrolls under.
            headerPlaced.place(0, 0)
        }
    }

    reminding?.let { id -> Reminding(id, byId) { reminding = null } }
}

/** What the screen around the cards shows of the moment on show. */
private data class DeckLook(val id: MomentId, val colour: MomentColour, val kind: MomentKind)

/** "Remind me" for the moment [id], reading it here so a save recomposes only the sheet. */
@Composable
private fun Reminding(id: MomentId, byId: State<Map<String, Moment>>, onClose: () -> Unit) {
    val moment = byId.value[id.value] ?: return
    QuietHaptics(quiet = moment.kind == MomentKind.REMEMBRANCE) { RemindMeSheet(moment, onClose = onClose) }
}

/**
 * The deck's bar, fixed at the bottom: "Share moment" and "Remind me" for [moment], side by side as
 * they were under the card. No panel and no edge: the card scrolls under a fog of the page's own
 * colour ([fog], read as it's drawn, so a change of colour between moments only redraws it), clear
 * at its top and solid by the time it reaches the buttons, so the card fades into the page and
 * nothing shows through the outlined "Remind me". A plain fade rather than the home screen's blurred
 * glass: a blur here would be redrawn every frame the card scrolls, pages or plays its illustration.
 * The bar sits above the home indicator or gesture bar and runs behind it. It fades out for a
 * remembrance, which has no buttons.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MomentBar(
    look: DeckLook?,
    visible: Boolean,
    fog: () -> Color,
    onShare: () -> Unit,
    onRemindMe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = LocalReducedMotion.current
    val rise = with(LocalDensity.current) { BarRise.roundToPx() }
    // The button follows the moment's colour as the page's tint does.
    val colour by animateColorAsState(look?.colour?.toColor() ?: palette.text, motionSpec(tween(300)), label = "bar colour")
    // Opening a moment from home, the card grows from its tile above everything else on screen, so
    // the bar waits until it has landed (the change of page and any shared move both over) and then
    // fades in. Going back home it leaves first, so it's never under the shrinking card either; a
    // back swipe moves it as far as the finger has gone, so a cancelled swipe brings it back. To and
    // from any other page (settings, the share card) it slides with the page.
    val screen = LocalScreenTransitionScope.current
    val pages = LocalPageChange.current
    val growing = pages != null && betweenHomeAndMoment(pages.currentState, pages.targetState)
    val cardLanding = pages?.targetState is Screen.Moment &&
        (growing || LocalSharedTransitionScope.current?.isTransitionActive == true)
    val leaving = if (screen == null || reduced || !growing) {
        Modifier
    } else {
        with(screen) { Modifier.animateEnterExit(enter = EnterTransition.None, exit = fadeOut(tween(BAR_LEAVE_MILLIS))) }
    }
    AnimatedVisibility(
        visible = visible && look != null && !cardLanding,
        modifier = modifier.then(leaving),
        // Arriving, it fades in gently rather than snapping in after the card has settled.
        enter = if (reduced) EnterTransition.None else fadeIn(tween(BAR_ARRIVE_MILLIS, easing = LinearOutSlowInEasing)),
        exit = if (reduced) ExitTransition.None else fadeOut(tween(BAR_FADE_MILLIS)),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val fog = fog()
                    // Clear at the top, solid from where the buttons begin down to the screen's edge.
                    drawRect(
                        Brush.verticalGradient(
                            0f to fog.copy(alpha = 0f),
                            0.5f to fog.copy(alpha = 0.7f),
                            1f to fog,
                            startY = 0f,
                            endY = BarFade.toPx(),
                        ),
                    )
                },
        ) {
            // Beside and below the buttons, a tap never reaches the card hidden under the fog; a
            // swipe or scroll that starts there still turns the page or scrolls the card.
            Spacer(Modifier.matchParentSize().padding(top = BarFade).keepTapsOffTheCard())
            Column(
                Modifier
                    .fillMaxWidth()
                    // The buttons rise a little into place as the fog fades in under them.
                    .then(
                        if (reduced) {
                            Modifier
                        } else {
                            Modifier.animateEnterExit(
                                enter = slideInVertically(tween(BAR_ARRIVE_MILLIS, easing = LinearOutSlowInEasing)) { rise },
                                exit = ExitTransition.None,
                            )
                        },
                    )
                    .padding(top = BarFade)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    // While it fades out onto a remembrance, its buttons no longer act.
                    PrimaryButton(stringResource(Res.string.moment_share), onClick = { if (visible) onShare() }, colour = colour, modifier = Modifier.weight(1f))
                    SecondaryButton(stringResource(Res.string.moment_remind_me), onClick = { if (visible) onRemindMe() }, modifier = Modifier.width(IntrinsicSize.Max))
                }
            }
        }
    }
}

/** Whether a change of page is a moment opening from home (Timeline or Tiles), or going back there. */
private fun betweenHomeAndMoment(from: Any?, to: Any?): Boolean =
    (from as? Screen)?.isHomeTab == true && to is Screen.Moment || from is Screen.Moment && (to as? Screen)?.isHomeTab == true

/** How far the fog fades in above the buttons: clear at its top edge, solid at the buttons. */
private val BarFade = 36.dp
private const val BAR_FADE_MILLIS = 200

/** Arriving, the bar fades in over 360 ms and its buttons rise 16 dp, slowing as they land. */
private const val BAR_ARRIVE_MILLIS = 360
private val BarRise = 16.dp

/** Going back home, the bar is gone within the first 90 ms, well before the card shrinks onto its tile. */
private const val BAR_LEAVE_MILLIS = 90

/**
 * Takes the taps that land on it and lets everything else through: it shares each touch with the
 * card beneath, and when the finger lifts without having moved (a tap), it uses that up before the
 * card sees it. A drag goes on to the card untouched, so it still scrolls and pages.
 */
private fun Modifier.keepTapsOffTheCard(): Modifier = this then KeepTapsOffTheCard

private object KeepTapsOffTheCard : ModifierNodeElement<KeepTapsNode>() {
    override fun create() = KeepTapsNode()
    override fun update(node: KeepTapsNode) = Unit
    override fun hashCode(): Int = "KeepTapsOffTheCard".hashCode()
    override fun equals(other: Any?): Boolean = other === this
}

private class KeepTapsNode : Modifier.Node(), PointerInputModifierNode, CompositionLocalConsumerModifierNode {
    private var down: Offset? = null
    private var moved = false

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        // First, before the card underneath has its turn.
        if (pass != PointerEventPass.Initial) return
        val slop = currentValueOf(LocalViewConfiguration).touchSlop
        pointerEvent.changes.forEach { change ->
            when {
                change.changedToDownIgnoreConsumed() -> {
                    down = change.position
                    moved = false
                }
                change.changedToUpIgnoreConsumed() -> {
                    if (!moved) change.consume()
                    down = null
                }
                else -> down?.let { if ((change.position - it).getDistance() > slop) moved = true }
            }
        }
    }

    override fun onCancelPointerInput() {
        down = null
        moved = false
    }

    override fun sharePointerInputWithSiblings(): Boolean = true
}

/**
 * "Remind me": the moment's heads-up, changed and saved on the spot, so nothing picked is lost if
 * the app goes to the background. Every big milestone is always marked on the day; a heads-up adds
 * a note a day or a week before. Closing waits for the save to land first (see [closeRemindMe]);
 * with reduced motion the sheet closes at once, without sliding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemindMeSheet(moment: Moment, onClose: () -> Unit) {
    val services = LocalAppServices.current
    val scope = rememberCoroutineScope()
    val still = LocalReducedMotion.current
    val shown by rememberUpdatedState(moment)
    var failed by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf<Job?>(null) }
    var picked by remember { mutableStateOf<HeadsUp?>(null) }
    var closing by remember { mutableStateOf(false) }
    var sliding by remember { mutableStateOf(false) }
    val colour = if (moment.kind == MomentKind.REMEMBRANCE) palette.text else moment.colour.toColor()

    // Lets the sheet's state, made before [finish], ask it to close.
    val closer = remember { Closer() }
    // While a save is still in hand, any other way of closing (a tap outside the sheet, Android's
    // back, a swipe down let go) goes through [finish] too, so the save lands before the sheet
    // slides; a swipe then springs back a little before sliding down. Otherwise it closes as usual.
    val allowHide = remember {
        { target: SheetValue ->
            if (target == SheetValue.Hidden && !sliding && saving?.isActive == true && !closing) {
                closer.request()
                false
            } else {
                true
            }
        }
    }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = allowHide)

    // Done, or the sheet swiped or tapped away (then it has already slid down).
    fun finish(alreadyHidden: Boolean) {
        if (closing) return
        closing = true
        scope.launch {
            closeRemindMe(
                saving = saving,
                // Until the sheet's own moment shows the answer picked, so the screens have taken
                // the save in; then one frame more. A failed save never shows it: half a second at most.
                catchUp = {
                    withTimeoutOrNull(500) { snapshotFlow { shown.headsUp }.first { failed || it == picked } }
                    withFrameNanos { }
                },
                slideAway = {
                    if (!alreadyHidden && !still) {
                        sliding = true
                        sheet.hide()
                    }
                },
                close = onClose,
            )
        }
    }

    SideEffect { closer.request = { finish(alreadyHidden = false) } }

    ModalBottomSheet(
        onDismissRequest = { finish(alreadyHidden = true) },
        sheetState = sheet,
        containerColor = palette.raised,
        contentColor = palette.text,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        ) {
            Text(
                stringResource(Res.string.setup_headsup_headline),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.text,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(Res.string.setup_headsup_subline), style = MaterialTheme.typography.bodyLarge, color = palette.textOnTint)
            Spacer(Modifier.height(20.dp))
            HeadsUpChoices(selected = moment.headsUp, colour = colour) { choice ->
                // Closing waits for the save in hand; a pick from here on wouldn't be waited for.
                if (closing) return@HeadsUpChoices
                picked = choice
                val previous = saving
                saving = scope.launch {
                    previous?.join()
                    failed = try {
                        services.moments.update(moment.copy(headsUp = choice))
                        false
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        true
                    }
                }
            }
            if (failed) {
                Text(
                    stringResource(Res.string.setup_save_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.warning,
                    modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton(stringResource(Res.string.action_done), onClick = { finish(alreadyHidden = false) }, colour = colour)
        }
    }
}

/** Holds the latest way to close "Remind me", for the sheet state's callback made before it. */
private class Closer {
    var request: () -> Unit = {}
}

/**
 * Closes "Remind me" without skipping its slide. A save tells every screen that the moments
 * changed, and the work that follows on the main thread can outlast the slide: if it landed during
 * the slide, the slide was skipped and the sheet simply vanished (issue #28). So a save still in
 * hand is finished first, the screens get [catchUp] to take it in, and only then does the sheet
 * [slideAway]. It always ends with [close], even if the slide is cut short.
 */
internal suspend fun closeRemindMe(
    saving: Job?,
    catchUp: suspend () -> Unit,
    slideAway: suspend () -> Unit,
    close: () -> Unit,
) {
    try {
        if (saving != null) {
            saving.join()
            catchUp()
        }
        slideAway()
    } finally {
        // Even when the slide is cut short (a finger on the sheet stops it), so the sheet never
        // stays behind, invisible, catching touches.
        close()
    }
}

/** The three heads-up answers as radio cards, as in setup. */
@Composable
internal fun HeadsUpChoices(selected: HeadsUp, colour: androidx.compose.ui.graphics.Color, onSelect: (HeadsUp) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Triple(HeadsUp.NONE, Res.string.setup_headsup_none, Res.string.setup_headsup_none_sub),
            Triple(HeadsUp.DAY_BEFORE, Res.string.setup_headsup_day, Res.string.setup_headsup_day_sub),
            Triple(HeadsUp.WEEK_BEFORE, Res.string.setup_headsup_week, Res.string.setup_headsup_week_sub),
        ).forEach { (choice, title, subtitle) ->
            RadioCard(stringResource(title), stringResource(subtitle), selected == choice, colour) { onSelect(choice) }
        }
    }
}
