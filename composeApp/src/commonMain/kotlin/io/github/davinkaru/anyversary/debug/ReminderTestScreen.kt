/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.core.reminder.NotificationKind
import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import io.github.davinkaru.anyversary.ui.theme.AnyversaryTheme
import kotlinx.coroutines.launch

/**
 * The reminder test screen, in the app's theme. Debug builds only (see [ReminderTestTools]), so
 * its words are written here rather than in the translated resources.
 *
 * It closes itself when a notification is tapped, so the app's own screen for that tap shows.
 */
@Composable
fun ReminderTestApp(tools: ReminderTestTools, onClose: () -> Unit, startOnGallery: Boolean = false) {
    LaunchedEffect(tools) { tools.preferences.load() }
    val settings by tools.preferences.settings.collectAsState()
    AnyversaryTheme(motion = settings.motion) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            var page by remember { mutableStateOf(if (startOnGallery) Page.GALLERY else Page.TESTS) }
            when (page) {
                Page.GALLERY -> IllustrationGallery(tools.preferences, onBack = { page = Page.TESTS })
                Page.PERSPECTIVE -> PerspectivePreview(onBack = { page = Page.TESTS })
                Page.TESTS -> ReminderTestScreen(tools, onClose, onOpen = { page = it })
            }
        }
    }
}

private enum class Page { TESTS, GALLERY, PERSPECTIVE }

@Composable
private fun ReminderTestScreen(tools: ReminderTestTools, onClose: () -> Unit, onOpen: (Page) -> Unit) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("Start with “Add test moments”.") }

    val tap by tools.reminders.taps.collectAsState()
    LaunchedEffect(tap) { if (tap != null) onClose() }

    fun run(action: suspend () -> String) {
        scope.launch {
            status = "Working…"
            status = try {
                action()
            } catch (e: Exception) {
                "Didn’t work: ${e.message ?: e::class.simpleName}"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onClose) { Text("Close", style = MaterialTheme.typography.labelLarge) }
        Text("Reminder tests", style = MaterialTheme.typography.displaySmall)
        Action("Illustration gallery") { onOpen(Page.GALLERY) }
        Action("Perspective facts and quotes") { onOpen(Page.PERSPECTIVE) }
        Action("Show onboarding again") {
            run {
                tools.preferences.update { it.copy(onboardingSeen = false) }
                "Onboarding is reset. Close this screen: the app goes back to the welcome screens."
            }
        }
        Text(
            "Debug builds only. Notifications use the real wording and open the real screens when tapped.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Section("1 · Get ready")
        Action("Ask for notification permission") {
            run { if (tools.askForPermission()) "Notifications are allowed." else "Notifications are not allowed. Turn them on in the system settings." }
        }
        Action("Add test moments") {
            run {
                val added = tools.addTestMoments()
                "Added ${added.size} test moments: ${added.joinToString { it.title }}. " +
                    "Today: 1,000 days of running, 11 years since Nana, and heads-ups for the wedding (tomorrow), Grandad (tomorrow) and Sam (in a week)."
            }
        }
        Action("Remove test moments") { run { "Removed ${tools.removeTestMoments()} test moments." } }

        Section("2 · Send one in a minute")
        Action("Celebration in 1 minute") { run { sent(tools.sendInOneMinute(NotificationKind.CELEBRATION)) } }
        Action("Remembrance in 1 minute") { run { sent(tools.sendInOneMinute(NotificationKind.REMEMBRANCE)) } }
        Action("Heads-up in 1 minute") { run { sent(tools.sendInOneMinute(NotificationKind.HEADS_UP)) } }

        Section("3 · The daily check")
        Action("Run the daily check now") {
            run {
                val shown = tools.runDailyCheckNow()
                if (shown.isEmpty()) "Nothing is due today. Add the test moments first." else "Showed ${shown.size} now:\n" + shown.joinToString("\n") { describe(it) }
            }
        }

        if (tools.canListPending) {
            Section("4 · Scheduled by the system")
            Action("List pending notifications") {
                run {
                    val pending = tools.pending().orEmpty()
                    if (pending.isEmpty()) "Nothing is scheduled." else "${pending.size} scheduled:\n" + pending.joinToString("\n")
                }
            }
        }

        HorizontalDivider()
        Text(status, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun sent(planned: PlannedNotification?): String =
    if (planned == null) {
        "No moment has one of those coming up. Add the test moments first."
    } else {
        "Sending in about a minute:\n${describe(planned)}"
    }

private fun describe(planned: PlannedNotification) = "• ${planned.kind.name.lowercase()}: ${planned.title} — ${planned.body}"

@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun Action(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}
