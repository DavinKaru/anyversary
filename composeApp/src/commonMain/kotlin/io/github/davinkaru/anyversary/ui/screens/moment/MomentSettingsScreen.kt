/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import io.github.davinkaru.anyversary.ui.haptics.QuietHaptics
import io.github.davinkaru.anyversary.ui.haptics.tickingSwitch
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.ExperimentalFoundationApi
import io.github.davinkaru.anyversary.ui.screens.settings.SettingsHeader
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.text.TextStyle
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.FlowRow
import io.github.davinkaru.anyversary.ui.components.RowDivider
import io.github.davinkaru.anyversary.ui.components.ChoicesCard
import io.github.davinkaru.anyversary.ui.components.AppSwitch
import io.github.davinkaru.anyversary.ui.components.focusOnOpen
import io.github.davinkaru.anyversary.ui.components.rememberColourFlood
import io.github.davinkaru.anyversary.ui.components.floodBackground
import io.github.davinkaru.anyversary.ui.components.ColourFlood
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.navigation.pageSlide
import io.github.davinkaru.anyversary.ui.navigation.SwipeBackContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.illustration.IllustrationCatalog
import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.core.setup.MomentDraft
import io.github.davinkaru.anyversary.core.storage.MomentsFile
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.moment_milestones_title
import io.github.davinkaru.anyversary.resources.moment_milestones_intro
import io.github.davinkaru.anyversary.resources.moment_coming_up_for
import io.github.davinkaru.anyversary.resources.moment_coming_up
import io.github.davinkaru.anyversary.resources.action_back
import io.github.davinkaru.anyversary.resources.action_cancel
import io.github.davinkaru.anyversary.resources.action_done
import io.github.davinkaru.anyversary.resources.action_save
import io.github.davinkaru.anyversary.resources.headsup_value_none
import io.github.davinkaru.anyversary.resources.milestones_days
import io.github.davinkaru.anyversary.resources.milestones_full_moons
import io.github.davinkaru.anyversary.resources.milestones_months
import io.github.davinkaru.anyversary.resources.milestones_repeating
import io.github.davinkaru.anyversary.resources.milestones_sequences
import io.github.davinkaru.anyversary.resources.milestones_weeks
import io.github.davinkaru.anyversary.resources.moment_delete
import io.github.davinkaru.anyversary.resources.moment_delete_body
import io.github.davinkaru.anyversary.resources.moment_delete_confirm
import io.github.davinkaru.anyversary.resources.moment_delete_title
import io.github.davinkaru.anyversary.resources.moment_discard_body
import io.github.davinkaru.anyversary.resources.moment_discard_confirm
import io.github.davinkaru.anyversary.resources.moment_discard_keep
import io.github.davinkaru.anyversary.resources.moment_discard_title
import io.github.davinkaru.anyversary.resources.moment_milestones_defaults
import io.github.davinkaru.anyversary.resources.moment_milestones_own
import io.github.davinkaru.anyversary.resources.moment_milestones_use_defaults
import io.github.davinkaru.anyversary.resources.moment_row_colour
import io.github.davinkaru.anyversary.resources.moment_row_date
import io.github.davinkaru.anyversary.resources.moment_row_headsup
import io.github.davinkaru.anyversary.resources.moment_row_illustration
import io.github.davinkaru.anyversary.resources.moment_row_kind
import io.github.davinkaru.anyversary.resources.moment_row_no_illustration
import io.github.davinkaru.anyversary.resources.moment_row_quote
import io.github.davinkaru.anyversary.resources.moment_years
import io.github.davinkaru.anyversary.resources.settings_milestones_row
import io.github.davinkaru.anyversary.resources.setup_headsup_day
import io.github.davinkaru.anyversary.resources.setup_headsup_headline
import io.github.davinkaru.anyversary.resources.setup_headsup_subline
import io.github.davinkaru.anyversary.resources.setup_headsup_week
import io.github.davinkaru.anyversary.resources.setup_owner_mine
import io.github.davinkaru.anyversary.resources.setup_owner_ours
import io.github.davinkaru.anyversary.resources.setup_owner_someone
import io.github.davinkaru.anyversary.resources.setup_save_failed
import io.github.davinkaru.anyversary.ui.PlatformBackHandler
import io.github.davinkaru.anyversary.ui.components.BackGlyph
import io.github.davinkaru.anyversary.ui.components.ForwardGlyph
import io.github.davinkaru.anyversary.ui.components.IconButton
import io.github.davinkaru.anyversary.ui.components.MilestoneChoices
import io.github.davinkaru.anyversary.ui.components.milestoneHint
import io.github.davinkaru.anyversary.ui.components.MilestonesComingUp
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.screens.label
import io.github.davinkaru.anyversary.ui.screens.rememberToday
import io.github.davinkaru.anyversary.ui.screens.setup.DetailsStep
import io.github.davinkaru.anyversary.ui.screens.setup.KindStep
import io.github.davinkaru.anyversary.ui.screens.setup.Swatch
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.daysUntil
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The parts of moment settings, each a page of its own. */
private enum class SettingsPage { MAIN, KIND, DETAILS, ILLUSTRATION, HEADS_UP, MILESTONES }

/** Keeps the moment being changed through rotation and process death, as the moments file writes it. */
private val EditedSaver = Saver<Moment?, String>(
    save = { moment -> moment?.let { MomentsFile.encode(listOf(it)) } },
    restore = { text -> runCatching { MomentsFile.decode(text).firstOrNull() }.getOrNull() },
)

/**
 * A moment's settings: Date, Kind, Illustration, Heads-up, Milestones (and, for a remembrance, its
 * quote), the colour, and "Delete this moment". Changes are kept here until "Save"; leaving with
 * changes unsaved asks first. Date and Kind reopen the setup questions; Illustration opens the
 * picker; Milestones opens the same three groups as Settings › Milestones, for this moment alone.
 */
@Composable
fun MomentSettingsScreen(
    screen: Screen.MomentSettings,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val services = LocalAppServices.current
    val scope = rememberCoroutineScope()
    val today = rememberToday { services.reminders.today() }
    // The moment as saved, to compare against; gone (deleted elsewhere) means there's nothing to change.
    var original by remember { mutableStateOf<Moment?>(null) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(screen.id) {
        original = runCatching { services.moments.get(screen.id) }.getOrNull()
        loaded = true
        if (original == null) onBack()
    }
    var edited by rememberSaveable(stateSaver = EditedSaver) { mutableStateOf<Moment?>(null) }
    LaunchedEffect(original) { if (edited == null) edited = original }
    var page by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }
    var draft by remember { mutableStateOf<MomentDraft?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }

    val moment = edited
    if (moment == null || !loaded) {
        Box(Modifier.fillMaxSize().background(palette.background))
        return
    }
    val changed = moment != original

    fun leave() {
        if (changed) confirmDiscard = true else onBack()
    }
    // On the list, back with unsaved changes asks first; without, the app's own back swipe takes it.
    // A part of the settings swipes back to the list (below).
    PlatformBackHandler(enabled = page == SettingsPage.MAIN && changed) { leave() }

    val colour = moment.colour.toColor()
    val background = if (moment.kind == MomentKind.REMEMBRANCE) palette.remembranceBackground else palette.tinted(colour)

    val reducedMotion = LocalReducedMotion.current
    // Picking a colour floods the page from the swatch tapped.
    val flood = rememberColourFlood(background)
    // A part of the settings slides in over the list and slides (or is swiped) away again, as the
    // app's own pages do. A remembrance's settings are quiet: no haptics.
    QuietHaptics(quiet = moment.kind == MomentKind.REMEMBRANCE) { SwipeBackContent(
        current = page,
        previous = if (page != SettingsPage.MAIN) SettingsPage.MAIN else null,
        onBack = { page = SettingsPage.MAIN },
        transitionSpec = { swipingBack -> pageSlide(forward = !swipingBack && targetState != SettingsPage.MAIN, still = reducedMotion, followFinger = swipingBack) },
        modifier = Modifier.fillMaxSize().floodBackground(flood),
        label = "settings page",
    ) { shown ->
    Column(Modifier.fillMaxSize().floodBackground(flood).safeDrawingPadding()) {
        when (shown) {
            SettingsPage.MAIN -> MainPage(
                moment = moment,
                flood = flood,
                saveFailed = saveFailed,
                onBack = ::leave,
                onSave = {
                    scope.launch {
                        saveFailed = try {
                            if (changed) services.moments.update(moment)
                            false
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            true
                        }
                        if (!saveFailed) onBack()
                    }
                },
                onOpen = { next ->
                    if (next == SettingsPage.DETAILS) draft = MomentDraft.from(moment)
                    page = next
                },
                onChange = { edited = it },
                onDelete = { confirmDelete = true },
            )
            SettingsPage.KIND -> SubPage(onBack = { page = SettingsPage.MAIN }) {
                KindStep(onPick = { kind ->
                    draft = MomentDraft.from(moment).withKind(kind)
                    page = SettingsPage.DETAILS
                })
            }
            SettingsPage.DETAILS -> SubPage(onBack = { page = SettingsPage.MAIN }) {
                val current = draft ?: MomentDraft.from(moment).also { draft = it }
                DetailsStep(
                    draft = current,
                    onChange = { draft = it },
                    onContinue = {
                        edited = current.applyTo(moment, today)
                        page = SettingsPage.MAIN
                    },
                    buttonLabel = stringResource(Res.string.action_done),
                    followIllustration = false,
                )
            }
            SettingsPage.ILLUSTRATION -> IllustrationPicker(
                moment = moment,
                onBack = { page = SettingsPage.MAIN },
                onDone = { id ->
                    edited = moment.copy(illustrationId = id)
                    page = SettingsPage.MAIN
                },
            )
            SettingsPage.HEADS_UP -> SubPage(onBack = { page = SettingsPage.MAIN }) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp)) {
                    Text(
                        stringResource(Res.string.setup_headsup_headline),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.text,
                        modifier = Modifier.focusOnOpen().semantics { heading() },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(Res.string.setup_headsup_subline), style = MaterialTheme.typography.bodyLarge, color = palette.textOnTint)
                    Spacer(Modifier.height(24.dp))
                    HeadsUpChoices(moment.headsUp, if (moment.kind == MomentKind.REMEMBRANCE) palette.text else colour) {
                        edited = moment.copy(headsUp = it)
                    }
                    Spacer(Modifier.height(24.dp))
                    PrimaryButton(stringResource(Res.string.action_done), onClick = { page = SettingsPage.MAIN }, colour = colour)
                }
            }
            SettingsPage.MILESTONES -> MomentMilestones(
                moment,
                onBack = { page = SettingsPage.MAIN },
                onChange = { edited = it },
                onOpenNotifications = onOpenNotifications,
            )
        }
    }
    } }

    if (confirmDelete) {
        Confirm(
            title = stringResource(Res.string.moment_delete_title, moment.title),
            body = stringResource(Res.string.moment_delete_body),
            confirm = stringResource(Res.string.moment_delete_confirm),
            dismiss = stringResource(Res.string.action_cancel),
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    try {
                        services.moments.delete(moment.id)
                        onDeleted()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        saveFailed = true
                    }
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
    if (confirmDiscard) {
        Confirm(
            title = stringResource(Res.string.moment_discard_title),
            body = stringResource(Res.string.moment_discard_body),
            confirm = stringResource(Res.string.moment_discard_confirm),
            dismiss = stringResource(Res.string.moment_discard_keep),
            onConfirm = {
                confirmDiscard = false
                onBack()
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}

/** A part of the settings with its own back button, returning to the list. */
@Composable
private fun SubPage(onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 8.dp, top = 4.dp)) {
            IconButton(stringResource(Res.string.action_back), onBack, circle = true) { BackGlyph(palette.text, Modifier.size(20.dp)) }
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MainPage(
    moment: Moment,
    flood: ColourFlood,
    saveFailed: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onOpen: (SettingsPage) -> Unit,
    onChange: (Moment) -> Unit,
    onDelete: () -> Unit,
) {
    val services = LocalAppServices.current
    val settings by services.preferences.settings.collectAsState()
    val colour = moment.colour.toColor()

    // Back, the moment's name centred, and Save in the moment's colour.
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(stringResource(Res.string.action_back), onBack, circle = true) { BackGlyph(palette.text, Modifier.size(20.dp)) }
        Text(
            moment.title,
            style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp),
            color = palette.text,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp).focusOnOpen().semantics { heading() },
        )
        QuietButton(stringResource(Res.string.action_save), onClick = onSave, colour = colour, weight = FontWeight.SemiBold)
    }
    // The page is at least as tall as the space under the top row, so "Delete this moment" sits at
    // the bottom of the screen. When the content is taller (large text), it follows the content.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 20.dp, vertical = 8.dp)) {
            if (saveFailed) {
                Text(
                    stringResource(Res.string.setup_save_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.warning,
                    modifier = Modifier.padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            // One card of rows: what each part is on the left, its value on the right.
            ChoicesCard {
                SettingsRow(stringResource(Res.string.moment_row_date), MomentWording.date(moment)) { onOpen(SettingsPage.DETAILS) }
                RowDivider()
                SettingsRow(stringResource(Res.string.moment_row_kind), kindValue(moment)) { onOpen(SettingsPage.KIND) }
                RowDivider()
                val rules = MilestoneRules.forMoment(moment, settings.milestones)
                SettingsRow(
                    stringResource(Res.string.settings_milestones_row),
                    milestonesSummary(rules),
                    detail = stringResource(if (moment.followsDefaults) Res.string.moment_milestones_defaults else Res.string.moment_milestones_own),
                    chevron = true,
                ) { onOpen(SettingsPage.MILESTONES) }
                RowDivider()
                val illustration = moment.illustrationId?.let { IllustrationCatalog[it] }
                SettingsRow(
                    stringResource(Res.string.moment_row_illustration),
                    illustration?.name ?: stringResource(Res.string.moment_row_no_illustration),
                    thumbnail = illustration?.let { info -> @Composable { Illustration(info.id, colour, Modifier.size(30.dp).clearAndSetSemantics { }, still = true) } },
                ) { onOpen(SettingsPage.ILLUSTRATION) }
                RowDivider()
                SettingsRow(stringResource(Res.string.moment_row_headsup), headsUpValue(moment.headsUp)) { onOpen(SettingsPage.HEADS_UP) }
                if (moment.kind == MomentKind.REMEMBRANCE) {
                    RowDivider()
                    SwitchRow(stringResource(Res.string.moment_row_quote), moment.remembranceQuotes) { onChange(moment.copy(remembranceQuotes = it)) }
                }
            }

            Text(
                stringResource(Res.string.moment_row_colour),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = palette.textSecondary,
                modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
            )
            // All six in one row, as small circles; the name is read out rather than shown.
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MomentColour.entries.forEach { option ->
                    Swatch(option, option == moment.colour, Modifier, flood, compact = true) { onChange(moment.copy(colour = option)) }
                }
            }

            Spacer(Modifier.height(28.dp))
            Spacer(Modifier.weight(1f))
            // Centred across the page, quietly in the warning colour.
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchTarget)
                    .focusRing(12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(Res.string.moment_delete),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    color = palette.warning,
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

private val Moment.followsDefaults: Boolean
    get() = countingIn == null && milestoneExtras == null

/**
 * A row that opens a part of the settings: what it is on the left, its value on the right (after a
 * small [thumbnail] for the illustration), read as one button. Only rows that open a page of
 * choices of their own ([chevron]) show a chevron.
 */
@Composable
private fun SettingsRow(
    title: String,
    value: String,
    detail: String? = null,
    thumbnail: (@Composable () -> Unit)? = null,
    chevron: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .focusRing(16.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp), color = palette.textSecondary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (thumbnail != null) {
                    thumbnail()
                    Spacer(Modifier.width(8.dp))
                }
                Text(value, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp), color = palette.text, textAlign = TextAlign.End)
            }
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp), color = palette.textSecondary, textAlign = TextAlign.End)
            }
        }
        if (chevron) {
            Spacer(Modifier.width(8.dp))
            ForwardGlyph(palette.textSecondary, Modifier.size(16.dp).clearAndSetSemantics { })
        }
    }
}

/** A row with a switch: the whole row is the target, read as a switch. */
@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .focusRing(12.dp)
            .clip(RoundedCornerShape(12.dp))
            .tickingSwitch(value = checked, onValueChange = onChange)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.text, modifier = Modifier.weight(1f))
        AppSwitch(checked, palette.text, Modifier.clearAndSetSemantics { })
    }
}

/** "Birthday · Someone else's"; a remembrance is just "Remembrance". */
@Composable
private fun kindValue(moment: Moment): String {
    val kind = stringResource(moment.kind.label)
    if (moment.kind == MomentKind.REMEMBRANCE) return kind
    val owner = when (moment.owner) {
        Owner.Mine -> Res.string.setup_owner_mine
        is Owner.Someone -> Res.string.setup_owner_someone
        is Owner.Ours -> Res.string.setup_owner_ours
    }
    return "$kind · ${stringResource(owner)}"
}

@Composable
private fun headsUpValue(headsUp: HeadsUp): String = stringResource(
    when (headsUp) {
        HeadsUp.NONE -> Res.string.headsup_value_none
        HeadsUp.DAY_BEFORE -> Res.string.setup_headsup_day
        HeadsUp.WEEK_BEFORE -> Res.string.setup_headsup_week
    },
)

/** "Days, years · Full moons": the units counted (calendar months among them), then full moons and any extras. */
@Composable
internal fun milestonesSummary(rules: MilestoneRules): String {
    val units = listOfNotNull(
        Res.string.milestones_days.takeIf { CountingUnit.DAYS in rules.units },
        Res.string.milestones_weeks.takeIf { CountingUnit.WEEKS in rules.units },
        Res.string.milestones_months.takeIf { CountingUnit.MONTHS in rules.units },
        Res.string.moment_years,
    ).map { stringResource(it) }
    val extras = listOfNotNull(
        Res.string.milestones_full_moons.takeIf { rules.fullMoons },
        Res.string.milestones_repeating.takeIf { MilestoneExtra.REPEATING in rules.extras },
        Res.string.milestones_sequences.takeIf { MilestoneExtra.SEQUENCES in rules.extras },
    ).map { stringResource(it) }
    val counted = units.mapIndexed { i, name -> if (i == 0) name else name.lowercase() }.joinToString(", ")
    val added = extras.mapIndexed { i, name -> if (i == 0) name else name.lowercase() }.joinToString(", ")
    return if (added.isEmpty()) counted else "$counted · $added"
}

/**
 * This moment's own milestones: the sticky "Coming up" card for this moment (anything just switched
 * on gets a row, briefly tinted), then the same choices as Settings › Milestones, each unit with its
 * next milestone as a hint, and "Use my defaults" to follow the app's again.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MomentMilestones(moment: Moment, onBack: () -> Unit, onChange: (Moment) -> Unit, onOpenNotifications: () -> Unit) {
    val services = LocalAppServices.current
    val settings by services.preferences.settings.collectAsState()
    val engine = services.reminders.milestones
    val today = rememberToday { services.reminders.today() }
    val rules = MilestoneRules.forMoment(moment, settings.milestones)
    val accent = if (moment.kind == MomentKind.REMEMBRANCE) palette.text else moment.colour.toColor()
    val name = (moment.owner as? Owner.Someone)?.name
    val title = if (name != null) stringResource(Res.string.moment_coming_up_for, name) else stringResource(Res.string.moment_coming_up)
    // The card stays in view while the choices scroll, unless the text is so large it would crowd them out.
    val sticky = LocalDensity.current.fontScale < 1.5f

    @Composable
    fun ComingUp() = MilestonesComingUp(
        title = title,
        moment = moment,
        rules = rules,
        engine = engine,
        today = today,
        accent = accent,
        onOpenNotifications = onOpenNotifications,
    )

    // Back and the title on one row, as on the app's own Milestones page.
    SettingsHeader(stringResource(Res.string.moment_milestones_title, moment.title), onBack, titleSize = 24.sp)
    // The whole page scrolls; once the intro has gone, the Coming up card stays at the top (unless
    // the text is so large it would crowd out the choices). Its band takes the page's own colour.
    val page = if (moment.kind == MomentKind.REMEMBRANCE) palette.remembranceBackground else palette.tinted(moment.colour.toColor())
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
        item {
            Text(
                stringResource(Res.string.moment_milestones_intro),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp),
                color = palette.textOnTint,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        if (sticky) {
            stickyHeader { Box(Modifier.fillMaxWidth().background(page).padding(vertical = 12.dp)) { ComingUp() } }
        } else {
            item { Box(Modifier.padding(vertical = 12.dp)) { ComingUp() } }
        }
        item {
            MilestoneChoices(
                rules = rules,
                accent = accent,
                onChange = { changed -> onChange(moment.copy(countingIn = changed.countingIn, milestoneExtras = changed.extras)) },
                hint = { unit -> milestoneHint(moment, rules, engine, today, unit) },
            )
        }
        if (!moment.followsDefaults) {
            item {
                Spacer(Modifier.height(16.dp))
                QuietButton(
                    stringResource(Res.string.moment_milestones_use_defaults),
                    onClick = { onChange(moment.copy(countingIn = null, milestoneExtras = null)) },
                    colour = palette.textSecondary,
                    size = 14.sp,
                    underline = true,
                )
            }
        }
    }
}

/** A plain confirmation: the title, a line of what happens, and the two choices. */
@Composable
internal fun Confirm(
    title: String,
    body: String,
    confirm: String,
    dismiss: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmColour: Color = palette.warning,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.raised,
        titleContentColor = palette.text,
        textContentColor = palette.textOnTint,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = { Text(body, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = { QuietButton(confirm, onClick = onConfirm, colour = confirmColour) },
        dismissButton = { QuietButton(dismiss, onClick = onDismiss) },
    )
}
