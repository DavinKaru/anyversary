/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.ui.components.LocalScreenTransitionScope
import io.github.davinkaru.anyversary.ui.components.LocalSharedTransitionScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.navigation.pageSlide
import io.github.davinkaru.anyversary.ui.navigation.SwipeBackContent
import io.github.davinkaru.anyversary.ui.navigation.NavigationMove
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import io.github.davinkaru.anyversary.ui.navigation.toRoute
import kotlinx.coroutines.launch
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.reminder.NotificationKind
import androidx.compose.ui.Modifier
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.navigation.rememberNavigator
import io.github.davinkaru.anyversary.ui.screens.celebration.CelebrationScreen
import io.github.davinkaru.anyversary.ui.screens.celebration.ShareCardScreen
import io.github.davinkaru.anyversary.ui.screens.HomeScreen
import io.github.davinkaru.anyversary.ui.screens.moment.MomentScreen
import io.github.davinkaru.anyversary.ui.screens.moment.MomentSettingsScreen
import io.github.davinkaru.anyversary.ui.screens.settings.AboutScreen
import io.github.davinkaru.anyversary.ui.screens.settings.BackupScreen
import io.github.davinkaru.anyversary.ui.screens.settings.CustomMilestonesScreen
import io.github.davinkaru.anyversary.ui.screens.settings.MilestoneSettingsScreen
import io.github.davinkaru.anyversary.ui.screens.settings.MotionSettingsScreen
import io.github.davinkaru.anyversary.ui.screens.settings.NotificationSettingsScreen
import io.github.davinkaru.anyversary.ui.screens.settings.SettingsScreen
import io.github.davinkaru.anyversary.ui.screens.onboarding.OnboardingScreen
import io.github.davinkaru.anyversary.ui.screens.setup.AddMomentFlow
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion

/**
 * The app's root: holds the back stack and shows the current [Screen]. On first launch it opens on
 * the welcome screens.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AnyversaryApp() {
    val services = LocalAppServices.current
    val scope = rememberCoroutineScope()
    // The settings have been read before the first screen (App waits for them). Every launch opens
    // on the timeline, where the launch animation lands today's moment on the Today line; the tab
    // last shown isn't kept.
    val navigator = rememberNavigator(
        // A debug launch that names a tab skips the welcome screens (fresh simulators for screenshots).
        start = DebugLaunch.startTab ?: if (services.preferences.settings.value.onboardingSeen) Screen.Timeline else Screen.Onboarding,
    )
    val reducedMotion = LocalReducedMotion.current
    val saveable = rememberSaveableStateHolder()
    // A screen that has left the back stack forgets what it remembered, so it opens fresh next time.
    val stateKeys = navigator.screens.map { it.stateKey }.toSet()
    var keptKeys by remember { mutableStateOf(stateKeys) }
    LaunchedEffect(stateKeys) {
        (keptKeys - stateKeys).forEach(saveable::removeState)
        keptKeys = stateKeys
    }

    // Debug builds can open a moment at launch (see [DebugLaunch]); once.
    LaunchedEffect(Unit) {
        DebugLaunch.takeMoment()?.let { if (navigator.current != Screen.Onboarding) navigator.navigate(Screen.Moment(it)) }
    }

    // Back to the welcome screens whenever onboarding is reset (the debug builds' test screen).
    val onboardingSeen = services.preferences.settings.collectAsState().value.onboardingSeen
    LaunchedEffect(onboardingSeen) {
        if (!onboardingSeen && navigator.current != Screen.Onboarding && DebugLaunch.startTab == null) navigator.resetTo(Screen.Onboarding)
    }


    // A tapped notification opens its screen: the celebration (or remembrance day) on the day,
    // the moment itself for a heads-up. Placeholders until Phase 6.
    val reminders = services.reminders
    val tap by reminders.taps.collectAsState()
    LaunchedEffect(tap) {
        val opened = tap ?: return@LaunchedEffect
        navigator.navigate(
            when (opened.kind) {
                NotificationKind.HEADS_UP -> Screen.Moment(opened.momentId)
                NotificationKind.CELEBRATION, NotificationKind.REMEMBRANCE -> Screen.Celebration(opened.momentId)
            },
        )
        reminders.tapHandled()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
      // Lets a moment's title, number and illustration travel from home into its card and back.
      SharedTransitionLayout(Modifier.fillMaxSize()) {
      CompositionLocalProvider(LocalSharedTransitionScope provides this) {
        // The back stack's pages; a back swipe (iOS edge, Android predictive back) drags the top one away.
        SwipeBackContent(
            current = navigator.current,
            previous = navigator.screens.getOrNull(navigator.screens.lastIndex - 1),
            onBack = { navigator.back() },
            transitionSpec = { swipingBack ->
                when {
                    // Opening a moment from home (and going back): the pages cross-fade while the
                    // moment's parts travel between the tapped row or tile and the card.
                    initialState.opensMoment(targetState) || targetState.opensMoment(initialState) ->
                        if (reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            fadeIn(tween(durationMillis = MOMENT_OPEN_MILLIS)) togetherWith fadeOut(tween(durationMillis = MOMENT_OPEN_MILLIS))
                        }
                    swipingBack -> pageSlide(forward = false, still = reducedMotion, followFinger = true)
                    // Opening a screen slides it in; going back slides it away, as the phone's own pages do.
                    navigator.lastMove == NavigationMove.FORWARD -> pageSlide(forward = true, still = reducedMotion)
                    navigator.lastMove == NavigationMove.BACK -> pageSlide(forward = false, still = reducedMotion)
                    reducedMotion -> EnterTransition.None togetherWith ExitTransition.None
                    // A fresh start (after onboarding, after deleting everything) fades.
                    else -> fadeIn(tween(durationMillis = 220)) togetherWith fadeOut(tween(durationMillis = 160))
                }
            },
            // Both home tabs share one screen, so switching tabs doesn't fade the whole page.
            // Turning a page of the moment deck swaps the screen in place, so it doesn't fade either.
            contentKey = { screen ->
                when {
                    screen.isHomeTab -> "home"
                    screen is Screen.Moment -> "moment"
                    else -> screen
                }
            },
            label = "screen",
        ) { screen ->
            // Each screen keeps what it remembers while others open on top of it, and gets it back on return.
            CompositionLocalProvider(LocalScreenTransitionScope provides this) {
            saveable.SaveableStateProvider(screen.stateKey) {
            // An opaque page under every screen, so two pages sliding past each other never show through.
            Box(Modifier.fillMaxSize().background(palette.background)) {
            when (screen) {
                Screen.Timeline, Screen.Tiles -> HomeScreen(
                    selectedTab = screen,
                    onSelectTab = navigator::showTab,
                    onNavigate = navigator::navigate,
                )
                is Screen.Moment -> MomentScreen(
                    screen = screen,
                    onBack = { navigator.back() },
                    onTurnPage = { id -> if (navigator.current is Screen.Moment) navigator.replaceCurrent(Screen.Moment(id)) },
                    onEdit = { id -> navigator.navigate(Screen.MomentSettings(id)) },
                    onAddYear = { id -> navigator.navigate(Screen.MomentSettings(id, addYear = true)) },
                    onShare = { id -> navigator.navigate(Screen.Share(id)) },
                )
                is Screen.MomentSettings -> MomentSettingsScreen(
                    screen = screen,
                    onBack = { navigator.back() },
                    onDeleted = { navigator.backToHome() },
                    onOpenNotifications = { navigator.navigate(Screen.NotificationSettings) },
                )
                Screen.Onboarding -> OnboardingScreen(
                    onDone = { addFirst ->
                        scope.launch { services.preferences.update { it.copy(onboardingSeen = true) } }
                        navigator.resetTo(Screen.Timeline)
                        if (addFirst) navigator.navigate(Screen.AddMoment())
                    },
                )
                is Screen.AddMoment -> AddMomentFlow(
                    initialKind = screen.kind,
                    onClose = { navigator.back() },
                    onFinished = { navigator.resetTo(Screen.Timeline) },
                    onOpenMilestones = {
                        navigator.resetTo(Screen.Timeline)
                        navigator.navigate(Screen.MilestoneSettings)
                    },
                )
                is Screen.Celebration -> CelebrationScreen(
                    screen = screen,
                    onBack = { navigator.back() },
                    onShare = { id, date -> navigator.navigate(Screen.Share(id, date)) },
                )
                is Screen.Share -> ShareCardScreen(screen = screen, onBack = { navigator.back() })
                Screen.Settings -> SettingsScreen(
                    onBack = { navigator.back() },
                    onOpenNotifications = { navigator.navigate(Screen.NotificationSettings) },
                    onOpenMilestones = { navigator.navigate(Screen.MilestoneSettings) },
                    onOpenMotion = { navigator.navigate(Screen.MotionSettings) },
                    onOpenBackup = { navigator.navigate(Screen.Backup) },
                    onOpenAbout = { navigator.navigate(Screen.About) },
                )
                Screen.MilestoneSettings -> MilestoneSettingsScreen(
                    onBack = { navigator.back() },
                    onOpenCustom = { navigator.navigate(Screen.CustomMilestones) },
                    onOpenNotifications = { navigator.navigate(Screen.NotificationSettings) },
                )
                Screen.CustomMilestones -> CustomMilestonesScreen(
                    onBack = { navigator.back() },
                    onView = { id -> navigator.navigate(Screen.MomentSettings(id)) },
                )
                Screen.NotificationSettings -> NotificationSettingsScreen(onBack = { navigator.back() })
                Screen.MotionSettings -> MotionSettingsScreen(onBack = { navigator.back() })
                Screen.Backup -> BackupScreen(onBack = { navigator.back() }, onDeletedAll = { navigator.resetTo(Screen.Timeline) })
                Screen.About -> AboutScreen(onBack = { navigator.back() })
            }
            }
            }
            }
        }
      }
      }
    }
}

/** How long opening a moment from home takes. */
private const val MOMENT_OPEN_MILLIS = 380

/** Whether going from this screen to [other] opens a moment from home. */
private fun Screen.opensMoment(other: Screen): Boolean = isHomeTab && other is Screen.Moment

/** What a screen's remembered state is kept under: one for home's tabs, one for the moment deck. */
private val Screen.stateKey: String
    get() = when {
        isHomeTab -> "home"
        this is Screen.Moment -> "moment"
        else -> toRoute()
    }

/**
 * Where a debug build opens, from launch arguments (iOS: `-StartTab tiles|timeline` and
 * `-OpenMoment <id>`, read by `#if DEBUG` Swift). A named tab also skips the welcome screens, so a
 * fresh simulator opens straight on it (Tiles shows tiles once there are moments; load some first).
 * The arguments only reach a fresh launch: `xcrun simctl launch --terminate-running-process …`, as
 * launching an app that is already running just brings it to the front. An unknown moment id opens
 * nothing (the moment's screen goes straight back). Release builds never set it, so it stays empty and every
 * launch opens on the timeline (or the welcome screens, the first time).
 */
internal object DebugLaunch {
    var startTab: Screen? = null
        private set
    private var moment: MomentId? = null

    fun set(startTab: String?, openMoment: String?) {
        this.startTab = when (startTab) {
            "tiles" -> Screen.Tiles
            "timeline" -> Screen.Timeline
            else -> null
        }
        moment = openMoment?.takeIf { it.isNotBlank() }?.let(::MomentId)
    }

    /** The moment to open at launch, once. */
    fun takeMoment(): MomentId? = moment.also { moment = null }
}
