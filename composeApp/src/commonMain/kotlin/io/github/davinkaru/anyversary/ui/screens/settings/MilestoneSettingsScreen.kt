/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.text.font.FontWeight
import io.github.davinkaru.anyversary.resources.milestones_moons_examples
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.resources.milestones_months_examples
import io.github.davinkaru.anyversary.resources.milestones_weeks_examples
import io.github.davinkaru.anyversary.resources.milestones_days_examples
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import kotlinx.datetime.plus
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import io.github.davinkaru.anyversary.ui.components.MilestoneChoices
import io.github.davinkaru.anyversary.ui.components.MilestonesComingUp
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.screens.rememberToday
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Settings › Milestones: what appears on the timeline for every moment that hasn't made its own
 * choices. The sticky "Coming up" card shows a sample moment under the choices as they change;
 * "N moments use custom settings" leads to those moments. Changes apply at once, and reminders are
 * planned again.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MilestoneSettingsScreen(onBack: () -> Unit, onOpenCustom: () -> Unit, onOpenNotifications: () -> Unit) {
    val services = LocalAppServices.current
    val scope = rememberCoroutineScope()
    val settings by services.preferences.settings.collectAsState()
    val moments by rememberMoments(services.moments)
    val engine = services.reminders.milestones
    val today = rememberToday { services.reminders.today() }
    val rules = settings.milestones
    val sample = remember(today) { milestoneSample(today) }
    val sampleMonth = remember(sample) { sampleMonth(sample) }
    val custom = (moments as? MomentsState.Loaded)?.moments?.count { MilestoneDifferences.hasOwnChoices(it) } ?: 0
    // Opening Extras retires the reveal's tip about them for good.
    LaunchedEffect(Unit) {
        if (!services.preferences.settings.value.extrasTipDone) services.preferences.update { it.copy(extrasTipDone = true) }
    }
    val sticky = LocalDensity.current.fontScale < 1.5f
    val examples = mapOf(
        CountingUnit.DAYS to stringResource(Res.string.milestones_days_examples),
        CountingUnit.WEEKS to stringResource(Res.string.milestones_weeks_examples),
        CountingUnit.MONTHS to stringResource(Res.string.milestones_months_examples),
        CountingUnit.FULL_MOONS to stringResource(Res.string.milestones_moons_examples),
    )

    @Composable
    fun ComingUp() = MilestonesComingUp(
        title = stringResource(Res.string.milestones_sample_coming_up, sampleMonth),
        moment = sample,
        rules = rules,
        engine = engine,
        today = today,
        accent = palette.text,
        onOpenNotifications = onOpenNotifications,
    )

    // Runs to the bottom edge, as the other settings pages do; the list keeps its end clear of it.
    Column(Modifier.fillMaxSize().background(palette.background).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
        SettingsHeader(stringResource(Res.string.milestones_title), onBack, titleSize = 24.sp)
        // The whole page scrolls; once the intro has gone, the Coming up card stays at the top
        // (unless the text is so large the card would crowd out the choices).
        val bottomInset = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp + bottomInset)) {
            item {
                // The intro, then (when some moments have their own choices) a link to them in the same line.
                val intro = stringResource(Res.string.milestones_intro)
                val customLink = if (custom > 0) pluralStringResource(Res.plurals.milestones_custom_count, custom, custom) else null
                Text(
                    buildAnnotatedString {
                        append(intro)
                        if (customLink != null) {
                            append(" ")
                            withLink(
                                LinkAnnotation.Clickable(
                                    tag = "custom",
                                    styles = TextLinkStyles(SpanStyle(color = palette.text, fontWeight = FontWeight.Medium, textDecoration = TextDecoration.Underline)),
                                ) { onOpenCustom() },
                            ) { append(customLink) }
                        }
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp),
                    color = palette.textOnTint,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            if (sticky) {
                stickyHeader { Box(Modifier.fillMaxWidth().background(palette.background).padding(vertical = 12.dp)) { ComingUp() } }
            } else {
                item { Box(Modifier.padding(vertical = 12.dp)) { ComingUp() } }
            }
            item {
                MilestoneChoices(
                    rules = rules,
                    onChange = { changed ->
                        scope.launch {
                            services.preferences.update { it.copy(milestones = changed) }
                            services.reminders.refresh()
                        }
                    },
                    // The defaults show what each way of counting brings, on or off.
                    hint = { unit -> examples[unit] },
                )
            }
        }
    }
}

/**
 * The page's sample: something started eight years ago, two weeks from today's date, so its eighth
 * year is about to arrive and its days and weeks have round numbers soon after.
 */
internal fun milestoneSample(today: LocalDate) = Moment(
    id = MomentId("sample"),
    title = "A moment",
    phrase = "something",
    date = today.plus(14, DateTimeUnit.DAY).minus(8, DateTimeUnit.YEAR),
    kind = MomentKind.STARTED,
    owner = Owner.Mine,
    headsUp = HeadsUp.NONE,
)

/**
 * The month the sample started in, as the Coming up card's title gives it ("January 2019"). A
 * month-only moment counts from the 1st, so the copy is dated from it: dated from any other day, it
 * isn't a valid moment.
 */
internal fun sampleMonth(sample: Moment): String = MomentWording.date(
    sample.copy(date = LocalDate(sample.date.year, sample.date.month, 1), datePrecision = DatePrecision.MONTH),
)
