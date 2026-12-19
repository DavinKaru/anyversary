/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary

import io.github.davinkaru.anyversary.ui.haptics.ProvideHaptics
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.launch.LocalLaunch
import io.github.davinkaru.anyversary.ui.launch.LaunchSequence
import io.github.davinkaru.anyversary.ui.launch.LaunchOverlay
import io.github.davinkaru.anyversary.ui.launch.LaunchKind
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.ui.screens.HomeBuilds
import io.github.davinkaru.anyversary.core.perspective.FactLibrary
import io.github.davinkaru.anyversary.core.perspective.RemembranceQuotes
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.data.DeleteAllUndo
import io.github.davinkaru.anyversary.reminders.Reminders
import io.github.davinkaru.anyversary.settings.AppPreferences
import io.github.davinkaru.anyversary.ui.AnyversaryApp
import io.github.davinkaru.anyversary.ui.illustration.illustrationsLoaded
import io.github.davinkaru.anyversary.ui.illustration.preloadIllustrations
import io.github.davinkaru.anyversary.ui.theme.AnyversaryTheme
import io.github.davinkaru.anyversary.ui.theme.rememberSystemHigherContrast

/**
 * The app-wide objects, built once by each platform's entry point (Android's
 * `AnyversaryApplication`, iOS's `MainViewController`) and handed to [App]. Plain construction,
 * no dependency-injection framework.
 *
 * Seams still to come plug in here as more properties: the share sheet and haptics (Phase 6d).
 *
 * @property moments every saved moment, on this device only.
 * @property reminders milestone notifications, heads-ups and celebrations waiting to be seen.
 * @property preferences the person's app-wide settings (motion so far; the rest in Phase 6e).
 */
class AppServices(
    val moments: MomentRepository,
    val reminders: Reminders,
    val preferences: AppPreferences,
    /** "Delete all moments" and its Undo. */
    val deletion: DeleteAllUndo,
    /** The app's version, for About ("1.0"). */
    val version: String,
) {
    /** Home's tiles and timeline, kept built off the main thread ([keepHomeBuilt]). */
    val home: HomeBuilds = HomeBuilds()

    /**
     * Opens the reminder test screen. Set by debug builds only (Android's debug source set, iOS's
     * `#if DEBUG` Swift), so a release build never has it and Settings shows no way in.
     */
    var openDebugTools: (() -> Unit)? by mutableStateOf(null)
}

/**
 * Reads what the first screen needs (the illustration data and the settings), so nothing flashes
 * blank. Each platform calls it as the app process starts. A failure here is left for the first
 * screen, which reads them again and reports it.
 */
suspend fun AppServices.preloadForFirstScreen() {
    try {
        preloadIllustrations()
        preferences.load()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Read again, and reported, by App.
    }
}

/**
 * Keeps home's tiles and timeline built off the main thread, from launch until the app's process
 * ends, so home has them on its first frame and every time it comes back. Each platform starts it
 * as the app process starts, next to [preloadForFirstScreen]. If the moments can't be read, it
 * stops, and home shows why.
 */
suspend fun AppServices.keepHomeBuilt() {
    try {
        preferences.load() // Built with the person's own milestone settings from the start.
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // The defaults apply, as they do everywhere else.
    }
    val latest = MutableStateFlow<List<Moment>?>(null)
    val subscription = try {
        moments.observe { latest.value = it }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        return
    }
    try {
        home.keepBuilt(latest, preferences.settings.map { it.milestones }, today = { reminders.today() }, engine = { reminders.milestones })
    } finally {
        subscription.cancel()
    }
}

/** The [AppServices] for the running app. */
val LocalAppServices = staticCompositionLocalOf<AppServices> {
    error("No AppServices: wrap the UI in App(services).")
}

/**
 * The whole app, shared by Android and iOS. The first screen waits until the illustration data and
 * the settings have been read (each platform starts both as the app launches, so this is usually
 * already done), so no illustration flashes blank and motion starts as the person chose.
 */
@Composable
fun App(services: AppServices) {
    // Celebrations that arrived while the app was closed wait for the next open.
    LaunchedEffect(services) {
        services.reminders.checkWaitingCelebrations()
        runCatching { services.deletion.purgeLeftover() }
    }
    // The perspective facts and quotes are read and checked once, off the main thread, so the first
    // moment opened doesn't stall while they load. A failure is left for the screen that shows them.
    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) {
            try {
                FactLibrary.bundled
                RemembranceQuotes.bundled
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Read again, and reported, where they're shown.
            }
        }
    }
    val ready by produceState(initialValue = illustrationsLoaded() && services.preferences.isLoaded, services) {
        preloadIllustrations()
        services.preferences.load()
        value = true
    }
    val settings by services.preferences.settings.collectAsState()
    // Played once per launch: not again when the window is rebuilt (a rotation, say).
    var launchPlayed by rememberSaveable { mutableStateOf(false) }
    CompositionLocalProvider(LocalAppServices provides services) {
        AnyversaryTheme(motion = settings.motion, higherContrast = settings.higherContrast || rememberSystemHigherContrast()) {
            val reduced = LocalReducedMotion.current
            ProvideHaptics(enabled = settings.haptics) { Box(Modifier.fillMaxSize()) {
                if (ready) {
                    // Chosen once the settings are read: what plays as the splash hands over.
                    val launch = remember {
                        val kind = when {
                            reduced || services.reminders.taps.value != null -> LaunchKind.PLAIN
                            !services.preferences.settings.value.onboardingSeen -> LaunchKind.WELCOME
                            else -> LaunchKind.HOME
                        }
                        LaunchSequence(kind, played = launchPlayed)
                    }
                    LaunchedEffect(launch) {
                        launch.play()
                        launchPlayed = true
                    }
                    CompositionLocalProvider(LocalLaunch provides launch) { AnyversaryApp() }
                    // The splash over the first screen until it hands over, then whatever lands from it.
                    LaunchOverlay(launch, Modifier.onGloballyPositioned { launch.splashCentre = it.boundsInRoot().center })
                } else {
                    // The splash, exactly as the system draws it, while the data is read.
                    LaunchOverlay(remember { LaunchSequence(LaunchKind.PLAIN, played = false) })
                }
            } }
        }
    }
}
