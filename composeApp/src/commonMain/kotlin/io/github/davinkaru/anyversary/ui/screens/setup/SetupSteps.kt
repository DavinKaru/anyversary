/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.setup

import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.error
import io.github.davinkaru.anyversary.ui.haptics.LocalHaptics
import io.github.davinkaru.anyversary.ui.haptics.HapticEvent
import io.github.davinkaru.anyversary.ui.haptics.tickingSelectable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import io.github.davinkaru.anyversary.resources.setup_colour_celebration
import io.github.davinkaru.anyversary.resources.setup_colour_preview
import io.github.davinkaru.anyversary.resources.setup_date_achieved_ours
import io.github.davinkaru.anyversary.resources.setup_date_started_ours
import io.github.davinkaru.anyversary.resources.setup_phrase_helper
import io.github.davinkaru.anyversary.resources.setup_phrase_achieved_ours
import io.github.davinkaru.anyversary.resources.setup_phrase_achieved_them
import io.github.davinkaru.anyversary.resources.setup_phrase_achieved_someone
import io.github.davinkaru.anyversary.resources.setup_phrase_started_ours
import io.github.davinkaru.anyversary.resources.setup_phrase_started_them
import io.github.davinkaru.anyversary.resources.setup_phrase_started_someone
import io.github.davinkaru.anyversary.resources.setup_who
import io.github.davinkaru.anyversary.ui.components.FieldShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import io.github.davinkaru.anyversary.ui.components.focusOnOpen
import io.github.davinkaru.anyversary.ui.components.ColourFlood
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.illustration.IllustrationCatalog
import io.github.davinkaru.anyversary.core.illustration.IllustrationMatcher
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.perspective.RemembranceQuotes
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.core.setup.DraftProblem
import io.github.davinkaru.anyversary.core.setup.MomentDraft
import io.github.davinkaru.anyversary.core.setup.OwnerChoice
import io.github.davinkaru.anyversary.resources.*
import io.github.davinkaru.anyversary.ui.components.ChoiceChip
import io.github.davinkaru.anyversary.ui.components.CheckGlyph
import io.github.davinkaru.anyversary.ui.components.DateField
import io.github.davinkaru.anyversary.ui.components.monthpicker.MonthPickerVariant
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.components.fieldColours
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.rememberAnnouncer
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.numberStyle
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.datetime.LocalTime
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A step's frame: a scrolling body, and its buttons pinned at the bottom. Cards and fields run 20 dp
 * from the edges; the headline and subline sit 4 dp further in. The headline is Fraunces at 30 (34
 * on the first step); the subline is 15 sp, in [sublineColour].
 */
@Composable
private fun StepPage(
    headline: String,
    subline: String? = null,
    headlineSize: TextUnit = 30.sp,
    sublineColour: Color = palette.textOnTint,
    sublineGap: Dp = 6.dp,
    contentGap: Dp = 24.dp,
    kicker: (@Composable () -> Unit)? = null,
    buttons: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            if (kicker != null) {
                Box(Modifier.padding(horizontal = 4.dp)) { kicker() }
                Spacer(Modifier.height(14.dp))
            }
            Text(
                headline,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = headlineSize, lineHeight = headlineSize * 1.1f),
                color = palette.text,
                modifier = Modifier.padding(horizontal = 4.dp).focusOnOpen().semantics { heading() },
            )
            if (subline != null) {
                Spacer(Modifier.height(sublineGap))
                Text(
                    subline,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                    color = sublineColour,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            Spacer(Modifier.height(contentGap))
            content()
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = buttons)
    }
}

/** A question above its answers, in Fraunces, as a small heading. */
@Composable
private fun Question(text: String) {
    Text(
        text,
        style = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 28.sp),
        color = palette.text,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 22.dp, bottom = 8.dp).semantics { heading() },
    )
}

/** A field's question as a small grey label above it (the field itself carries the question too). */
@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
        color = palette.textSecondary,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 22.dp, bottom = 8.dp).semantics { heading() },
    )
}

/** A short note under a field, in small grey. */
@Composable
private fun Helper(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 20.sp),
        color = palette.textSecondary,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
    )
}

/**
 * Something to fix, in warm red. It's said to the screen reader by whoever shows it, on every try:
 * a live region isn't announced when it first appears, nor when the same message comes again.
 */
@Composable
private fun Problem(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = palette.warning,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
    )
}

// 1.1 · What kind of moment is it?

private class KindOption(val kind: MomentKind, val title: StringResource, val subtitle: StringResource)

private val KindOptions = listOf(
    KindOption(MomentKind.BIRTHDAY, Res.string.setup_kind_birthday, Res.string.setup_kind_birthday_sub),
    KindOption(MomentKind.ANNIVERSARY, Res.string.setup_kind_anniversary, Res.string.setup_kind_anniversary_sub),
    KindOption(MomentKind.STARTED, Res.string.setup_kind_started, Res.string.setup_kind_started_sub),
    KindOption(MomentKind.ACHIEVED, Res.string.setup_kind_achieved, Res.string.setup_kind_achieved_sub),
    KindOption(MomentKind.REMEMBRANCE, Res.string.setup_kind_remembrance, Res.string.setup_kind_remembrance_sub),
    KindOption(MomentKind.OTHER, Res.string.setup_kind_other, Res.string.setup_kind_other_sub),
)

@Composable
internal fun KindStep(onPick: (MomentKind) -> Unit) {
    StepPage(
        headline = stringResource(Res.string.setup_kind_headline),
        subline = stringResource(Res.string.setup_kind_subline),
        headlineSize = 34.sp,
        // The first step isn't tinted yet, so its subline is the plain secondary grey.
        sublineColour = palette.textSecondary,
        sublineGap = 8.dp,
        buttons = {},
    ) {
        // Two across; one across when the text is large, so cards grow rather than clip.
        val perRow = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KindOptions.chunked(perRow).forEach { row ->
                // Cards in a row share one height, at least 128 dp, so the grid reads as even tiles and
                // grows rather than clips when the text is large.
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { option -> KindCard(option, Modifier.weight(1f).fillMaxHeight().heightIn(min = 128.dp)) { onPick(option.kind) } }
                    if (row.size < perRow) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun KindCard(option: KindOption, modifier: Modifier, onClick: () -> Unit) {
    val colour = option.kind.defaultColour.toColor()
    val title = stringResource(option.title)
    val subtitle = stringResource(option.subtitle)
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .focusRing(22.dp)
            .clip(shape)
            .background(colour.copy(alpha = 0.10f))
            .border(1.dp, colour.copy(alpha = 0.25f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$title. $subtitle" }
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // The illustration sits above the words, never under them, tucked into the corner. The
        // sprig never moves.
        Illustration(
            id = option.kind.defaultIllustrationId,
            colour = colour,
            still = option.kind == MomentKind.REMEMBRANCE,
            modifier = Modifier.offset(x = (-6).dp, y = (-6).dp).size(46.dp),
        )
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium), color = palette.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textOnTint)
        }
    }
}

// 1.2 · Who, what, when

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsStep(
    draft: MomentDraft,
    onChange: (MomentDraft) -> Unit,
    onContinue: () -> Unit,
    buttonLabel: String = stringResource(Res.string.action_continue),
    followIllustration: Boolean = true,
) {
    val services = LocalAppServices.current
    val today = remember { services.reminders.today() }
    val matcher = remember { IllustrationMatcher() }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHaptics.current
    val announce = rememberAnnouncer()
    val colour = draft.colour.toColor()
    val problems = if (attempted) draft.problems(today) else emptyList()
    // What each problem says, and the field it's about: Continue with something missing says the
    // first one and moves focus to its field (which scrolls it into view), so a screen reader, or
    // someone with haptics off, learns what to fix. The field also carries the message as its error.
    val said = mapOf(
        DraftProblem.NEEDS_NAME to stringResource(Res.string.problem_name),
        DraftProblem.NEEDS_WITH_NAME to stringResource(Res.string.problem_with_name),
        DraftProblem.NEEDS_OCCASION to stringResource(Res.string.problem_occasion),
        DraftProblem.NEEDS_PHRASE to stringResource(Res.string.problem_phrase),
        DraftProblem.NEEDS_DATE to stringResource(Res.string.problem_date),
        DraftProblem.NO_SUCH_DATE to stringResource(Res.string.problem_no_such_date),
        DraftProblem.IN_THE_FUTURE to stringResource(Res.string.problem_future),
    )
    val nameField = remember { FocusRequester() }
    val withNameField = remember { FocusRequester() }
    val occasionField = remember { FocusRequester() }
    val phraseField = remember { FocusRequester() }
    val dateField = remember { FocusRequester() }
    fun fieldFor(problem: DraftProblem): FocusRequester = when (problem) {
        DraftProblem.NEEDS_NAME -> nameField
        DraftProblem.NEEDS_WITH_NAME -> withNameField
        DraftProblem.NEEDS_OCCASION -> occasionField
        DraftProblem.NEEDS_PHRASE -> phraseField
        DraftProblem.NEEDS_DATE, DraftProblem.NO_SUCH_DATE, DraftProblem.IN_THE_FUTURE -> dateField
    }
    fun errorFor(vararg kinds: DraftProblem): String? = kinds.firstOrNull { it in problems }?.let { said[it] }

    // The illustration follows what the person types; a remembrance is always the still sprig.
    val matched = remember(draft.kind, draft.matchText()) {
        if (draft.kind == MomentKind.REMEMBRANCE) draft.kind.defaultIllustrationId else matcher.best(draft.kind, draft.matchText()).id
    }
    // When changing a saved moment, the illustration it already has stays: the picker changes it.
    LaunchedEffect(matched) { if (followIllustration && draft.illustrationId != matched) onChange(draft.copy(illustrationId = matched)) }

    // The headline asks whose moment it is; the kind sits above it as a small pill.
    val owners = MomentDraft.ownerOptions(draft.kind)
    val headline = when {
        owners.isNotEmpty() -> stringResource(ownerQuestion(draft.kind))
        draft.kind == MomentKind.REMEMBRANCE -> stringResource(Res.string.setup_remembering)
        else -> stringResource(KindOptions.first { it.kind == draft.kind }.title)
    }
    StepPage(
        headline = headline,
        contentGap = 14.dp,
        kicker = { KindChip(draft, if (followIllustration) matched else draft.illustrationId ?: matched, colour) },
        buttons = {
            PrimaryButton(buttonLabel, colour = colour, onClick = {
                attempted = true
                // Something missing: the message shows below its field, with an error buzz alongside;
                // the first one is also said, and focus goes to its field.
                val found = draft.problems(today)
                if (found.isEmpty()) {
                    onContinue()
                } else {
                    haptics.play(HapticEvent.ERROR)
                    val first = found.first()
                    said[first]?.let(announce)
                    runCatching { fieldFor(first).requestFocus() }
                }
            })
        },
    ) {
        // Whose moment is it? The headline asks.
        if (owners.isNotEmpty()) {
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                owners.forEach { owner ->
                    ChoiceChip(
                        text = stringResource(ownerLabel(draft.kind, owner)),
                        selected = draft.owner == owner,
                        onClick = { onChange(draft.copy(owner = owner)) },
                        colour = colour,
                    )
                }
            }
        }

        if (draft.asksName) {
            val label = stringResource(
                when (draft.kind) {
                    MomentKind.ANNIVERSARY -> Res.string.setup_their_names
                    MomentKind.BIRTHDAY, MomentKind.REMEMBRANCE -> Res.string.setup_their_name
                    else -> Res.string.setup_who
                },
            )
            Spacer(Modifier.height(22.dp))
            TextInput(label, draft.name, errorText = errorFor(DraftProblem.NEEDS_NAME), modifier = Modifier.focusRequester(nameField)) { onChange(draft.copy(name = it)) }
            if (DraftProblem.NEEDS_NAME in problems) Problem(stringResource(Res.string.problem_name))
        }
        if (draft.asksWithName) {
            Spacer(Modifier.height(22.dp))
            TextInput(
                stringResource(Res.string.setup_you_and),
                draft.withName,
                errorText = errorFor(DraftProblem.NEEDS_WITH_NAME),
                modifier = Modifier.focusRequester(withNameField),
            ) { onChange(draft.copy(withName = it)) }
            if (DraftProblem.NEEDS_WITH_NAME in problems) Problem(stringResource(Res.string.problem_with_name))
        }

        if (draft.kind == MomentKind.ANNIVERSARY) {
            Question(stringResource(Res.string.setup_occasion_question))
            FlowRow(Modifier.focusRequester(occasionField).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    AnniversaryOccasion.WEDDING to Res.string.setup_occasion_wedding,
                    AnniversaryOccasion.GETTING_TOGETHER to Res.string.setup_occasion_together,
                    AnniversaryOccasion.ENGAGEMENT to Res.string.setup_occasion_engagement,
                    AnniversaryOccasion.OTHER to Res.string.setup_occasion_other,
                ).forEach { (occasion, label) ->
                    ChoiceChip(stringResource(label), draft.occasion == occasion, onClick = { onChange(draft.copy(occasion = occasion)) }, colour = colour)
                }
            }
            if (DraftProblem.NEEDS_OCCASION in problems) Problem(stringResource(Res.string.problem_occasion))
        }

        if (draft.asksPhrase) {
            val asked = phraseQuestion(draft)
            Question(asked)
            TextInput(
                label = null,
                value = draft.phrase,
                prefix = phrasePrefix(draft),
                accessibleLabel = asked,
                capitalise = false,
                textSize = 17.sp,
                edge = colour,
                errorText = errorFor(DraftProblem.NEEDS_PHRASE),
                modifier = Modifier.focusRequester(phraseField),
            ) { onChange(draft.copy(phrase = it)) }
            if (DraftProblem.NEEDS_PHRASE in problems) Problem(stringResource(Res.string.problem_phrase))
            Helper(stringResource(Res.string.setup_phrase_helper))
        }

        val question = dateQuestion(draft)
        FieldLabel(question)
        DateField(
            question = question,
            day = draft.day,
            month = draft.month,
            year = draft.year,
            onChange = { d, m, y -> onChange(draft.copy(day = d, month = m, year = y)) },
            dayOptional = draft.dayIsOptional,
            monthPicker = MonthPickerVariant.forKind(draft.kind),
            accent = colour,
            modifier = Modifier.focusRequester(dateField),
        )
        when {
            DraftProblem.NEEDS_DATE in problems -> Problem(stringResource(Res.string.problem_date))
            DraftProblem.NO_SUCH_DATE in problems -> Problem(stringResource(Res.string.problem_no_such_date))
            DraftProblem.IN_THE_FUTURE in problems -> Problem(stringResource(Res.string.problem_future))
        }
        Helper(stringResource(dateHelper(draft.kind)))
    }
}

/**
 * The kind as a small pill in the moment's colour, with the illustration that matches what the
 * person has written so far, and a note that the illustration can be changed later.
 */
@Composable
private fun KindChip(draft: MomentDraft, illustrationId: String, colour: Color) {
    val name = IllustrationCatalog.all.firstOrNull { it.id == illustrationId }?.name ?: illustrationId
    val illustrationLabel = stringResource(Res.string.setup_illustration_label, name)
    val kind = stringResource(KindOptions.first { it.kind == draft.kind }.title)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier
                .heightIn(min = 30.dp)
                .clip(CircleShape)
                .background(colour.copy(alpha = 0.15f))
                .semantics(mergeDescendants = true) { contentDescription = "$kind. $illustrationLabel"; liveRegion = LiveRegionMode.Polite }
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Illustration(illustrationId, colour, Modifier.size(20.dp), still = draft.kind == MomentKind.REMEMBRANCE)
            Text(kind, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium), color = colour)
        }
        Text(
            stringResource(Res.string.setup_illustration_later),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )
    }
}

/**
 * A filled, rounded text field. [label], when given, sits above it in small grey and also names the
 * field for screen readers ([accessibleLabel] names a field without a visible label). [edge] is its
 * resting edge: the phrase field wears the moment's colour.
 */
@Composable
internal fun TextInput(
    label: String?,
    value: String,
    prefix: String? = null,
    accessibleLabel: String? = null,
    capitalise: Boolean = true,
    textSize: TextUnit = 16.sp,
    edge: Color = palette.controlEdge,
    errorText: String? = null,
    modifier: Modifier = Modifier,
    onValue: (String) -> Unit,
) {
    val spoken = accessibleLabel ?: label
    val text = MaterialTheme.typography.bodyLarge.copy(fontSize = textSize, lineHeight = textSize * 1.35f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = palette.textSecondary,
                modifier = Modifier.padding(start = 4.dp).clearAndSetSemantics { },
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValue,
            prefix = if (prefix != null) {
                { Text("$prefix ", style = text, color = palette.textSecondary) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = if (capitalise) KeyboardCapitalization.Words else KeyboardCapitalization.None,
                imeAction = ImeAction.Next,
            ),
            textStyle = text.copy(color = palette.text),
            colors = fieldColours(edge),
            shape = FieldShape,
            modifier = modifier.fillMaxWidth().semantics {
                if (spoken != null) contentDescription = spoken
                // Read with the field: what's wrong with it, once Continue has found it.
                if (errorText != null) error(errorText)
            },
        )
    }
}

private fun ownerQuestion(kind: MomentKind) = when (kind) {
    MomentKind.BIRTHDAY -> Res.string.setup_owner_birthday
    MomentKind.ANNIVERSARY -> Res.string.setup_owner_anniversary
    MomentKind.STARTED -> Res.string.setup_owner_started
    MomentKind.ACHIEVED -> Res.string.setup_owner_achieved
    else -> Res.string.setup_owner_other
}

private fun ownerLabel(kind: MomentKind, owner: OwnerChoice): StringResource {
    val doing = kind == MomentKind.STARTED || kind == MomentKind.ACHIEVED
    return when (owner) {
        OwnerChoice.MINE -> if (doing) Res.string.setup_owner_i_did else Res.string.setup_owner_mine
        OwnerChoice.SOMEONE -> if (doing) Res.string.setup_owner_someone_else else Res.string.setup_owner_someone
        OwnerChoice.OURS -> if (doing) Res.string.setup_owner_we_did else Res.string.setup_owner_ours
    }
}

/** The phrase question, for whoever did it: "What did you start?", "What did Sam start?", "What did you start together?". */
@Composable
private fun phraseQuestion(draft: MomentDraft): String {
    val name = draft.name.trim()
    return when (draft.kind) {
        MomentKind.STARTED -> when (draft.ownerChoice) {
            OwnerChoice.OURS -> stringResource(Res.string.setup_phrase_started_ours)
            OwnerChoice.SOMEONE -> if (name.isEmpty()) stringResource(Res.string.setup_phrase_started_them) else stringResource(Res.string.setup_phrase_started_someone, name)
            else -> stringResource(Res.string.setup_phrase_started)
        }
        MomentKind.ACHIEVED -> when (draft.ownerChoice) {
            OwnerChoice.OURS -> stringResource(Res.string.setup_phrase_achieved_ours)
            OwnerChoice.SOMEONE -> if (name.isEmpty()) stringResource(Res.string.setup_phrase_achieved_them) else stringResource(Res.string.setup_phrase_achieved_someone, name)
            else -> stringResource(Res.string.setup_phrase_achieved)
        }
        MomentKind.ANNIVERSARY -> stringResource(Res.string.setup_phrase_anniversary)
        else -> stringResource(Res.string.setup_phrase_other)
    }
}

/** The fixed start of the sentence the person finishes: "I started", "Sam started", "The day we". */
@Composable
private fun phrasePrefix(draft: MomentDraft): String {
    val name = draft.name.trim()
    return when (draft.kind) {
        MomentKind.STARTED -> when (draft.ownerChoice) {
            OwnerChoice.OURS -> stringResource(Res.string.setup_prefix_we_started)
            OwnerChoice.SOMEONE -> if (name.isEmpty()) stringResource(Res.string.setup_prefix_they_started) else stringResource(Res.string.setup_prefix_someone_started, name)
            else -> stringResource(Res.string.setup_prefix_i_started)
        }
        MomentKind.ACHIEVED -> when (draft.ownerChoice) {
            OwnerChoice.OURS -> stringResource(Res.string.setup_prefix_we)
            OwnerChoice.SOMEONE -> name.ifEmpty { stringResource(Res.string.setup_prefix_they) }
            else -> stringResource(Res.string.setup_prefix_i)
        }
        else -> when (draft.ownerChoice) {
            OwnerChoice.OURS -> stringResource(Res.string.setup_prefix_the_day_we)
            OwnerChoice.SOMEONE -> if (name.isEmpty()) stringResource(Res.string.setup_prefix_the_day_they) else stringResource(Res.string.setup_prefix_the_day_someone, name)
            else -> stringResource(Res.string.setup_prefix_the_day_i)
        }
    }
}

/** The date question, which is also the accessible label of the date field. */
@Composable
private fun dateQuestion(draft: MomentDraft): String {
    val name = draft.name.trim()
    val someone = draft.ownerChoice == OwnerChoice.SOMEONE
    return when (draft.kind) {
        MomentKind.BIRTHDAY -> when {
            !someone -> stringResource(Res.string.setup_date_birthday_mine)
            name.isEmpty() -> stringResource(Res.string.setup_date_birthday_them)
            else -> stringResource(Res.string.setup_date_birthday_someone, name)
        }
        MomentKind.ANNIVERSARY -> stringResource(
            when (draft.occasion) {
                AnniversaryOccasion.WEDDING -> Res.string.setup_date_wedding
                AnniversaryOccasion.GETTING_TOGETHER -> if (someone) Res.string.setup_date_together_them else Res.string.setup_date_together
                AnniversaryOccasion.ENGAGEMENT -> Res.string.setup_date_engagement
                else -> Res.string.setup_date_anniversary_other
            },
        )
        MomentKind.STARTED -> stringResource(
            when {
                someone -> Res.string.setup_date_started_them
                draft.ownerChoice == OwnerChoice.OURS -> Res.string.setup_date_started_ours
                else -> Res.string.setup_date_started_mine
            },
        )
        MomentKind.ACHIEVED -> stringResource(
            when {
                someone -> Res.string.setup_date_achieved_them
                draft.ownerChoice == OwnerChoice.OURS -> Res.string.setup_date_achieved_ours
                else -> Res.string.setup_date_achieved_mine
            },
        )
        MomentKind.REMEMBRANCE -> stringResource(Res.string.setup_date_remembrance)
        MomentKind.OTHER -> stringResource(Res.string.setup_date_other)
    }
}

private fun dateHelper(kind: MomentKind) = when (kind) {
    MomentKind.BIRTHDAY -> Res.string.setup_helper_birthday
    MomentKind.ANNIVERSARY -> Res.string.setup_helper_anniversary
    MomentKind.STARTED -> Res.string.setup_helper_started
    MomentKind.ACHIEVED -> Res.string.setup_helper_achieved
    MomentKind.REMEMBRANCE -> Res.string.setup_helper_remembrance
    MomentKind.OTHER -> Res.string.setup_helper_other
}

// 1.3 · Remembrance only: a quote on the day?

@Composable
internal fun QuoteStep(draft: MomentDraft, onAnswer: (Boolean) -> Unit) {
    val example = remember {
        RemembranceQuotes.bundled.quotes.let { quotes -> quotes.firstOrNull { it.attribution.startsWith("Thomas Campbell") } ?: quotes.firstOrNull() }
    }
    val sand = draft.colour.toColor()
    Box(Modifier.fillMaxSize()) {
        StepPage(
            headline = stringResource(Res.string.setup_quote_headline),
            subline = stringResource(Res.string.setup_quote_body, MomentWording.possessive(draft.name.trim())),
            buttons = {
                SecondaryButton(stringResource(Res.string.setup_quote_yes), onClick = { onAnswer(true) }, edge = palette.text)
                SecondaryButton(stringResource(Res.string.setup_quote_no), onClick = { onAnswer(false) }, edge = palette.text)
            },
        ) {
            if (example != null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.raised)
                        .semantics(mergeDescendants = true) { }
                        .padding(20.dp),
                ) {
                    Text(
                        example.lines.joinToString("\n"),
                        style = TextStyle(fontFamily = frauncesText(), fontSize = 20.sp, lineHeight = 28.sp),
                        color = palette.text,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("— ${example.attribution}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(Res.string.setup_quote_note), style = MaterialTheme.typography.bodyMedium, color = palette.textOnTint)
            // A large still sprig at low opacity, below the words, bleeding off the right edge.
            Box(Modifier.fillMaxWidth().height(200.dp)) {
                Illustration(
                    id = MomentKind.REMEMBRANCE.defaultIllustrationId,
                    colour = sand,
                    still = true,
                    modifier = Modifier.align(Alignment.CenterEnd).offset(x = 70.dp).size(220.dp).alpha(0.2f),
                )
            }
        }
    }
}

// 1.4 · Pick a colour for it

private val ColourNames = mapOf(
    MomentColour.AMBER to Res.string.colour_amber,
    MomentColour.ROSE to Res.string.colour_rose,
    MomentColour.SKY to Res.string.colour_sky,
    MomentColour.LILAC to Res.string.colour_lilac,
    MomentColour.SAGE to Res.string.colour_sage,
    MomentColour.SAND to Res.string.colour_sand,
)

private fun kindPhrase(kind: MomentKind) = when (kind) {
    MomentKind.BIRTHDAY -> Res.string.setup_colour_kind_birthday
    MomentKind.ANNIVERSARY -> Res.string.setup_colour_kind_anniversary
    MomentKind.STARTED -> Res.string.setup_colour_kind_started
    MomentKind.ACHIEVED -> Res.string.setup_colour_kind_achieved
    MomentKind.REMEMBRANCE -> Res.string.setup_colour_kind_remembrance
    MomentKind.OTHER -> Res.string.setup_colour_kind_other
}

@Composable
internal fun ColourStep(draft: MomentDraft, flood: ColourFlood?, onChange: (MomentDraft) -> Unit, onContinue: () -> Unit) {
    val services = LocalAppServices.current
    val colour = draft.colour.toColor()
    StepPage(
        headline = stringResource(Res.string.setup_colour_headline),
        subline = stringResource(
            Res.string.setup_colour_body,
            stringResource(ColourNames.getValue(draft.kind.defaultColour)),
            stringResource(kindPhrase(draft.kind)),
        ),
        buttons = { PrimaryButton(stringResource(Res.string.action_continue), onClick = onContinue, colour = colour) },
    ) {
        val perRow = if (LocalDensity.current.fontScale > 1.3f) 2 else 3
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            MomentColour.entries.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { option -> Swatch(option, option == draft.colour, Modifier.weight(1f), flood) { onChange(draft.copy(colour = option)) } }
                    repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        ColourPreview(draft, colour, services)
    }
}

@Composable
internal fun Swatch(
    colour: MomentColour,
    selected: Boolean,
    modifier: Modifier,
    flood: ColourFlood? = null,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    if (compact) {
        CompactSwatch(colour, selected, modifier, flood, onClick)
        return
    }
    val name = stringResource(ColourNames.getValue(colour))
    val haptics = LocalHaptics.current
    // The circle's centre on screen, where the page's new colour floods from.
    val centre = remember { mutableStateOf(Offset.Unspecified) }
    Column(
        modifier
            .focusRing(16.dp)
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = selected, role = Role.RadioButton) {
                if (flood != null && centre.value.isSpecified) flood.from = centre.value
                // A light tap as the new colour starts to flood the screen.
                if (!selected) haptics.play(HapticEvent.TAP)
                onClick()
            }
            .semantics { contentDescription = name }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The chosen colour fills right up to a 3 dp cream ring.
        Box(
            Modifier
                .size(68.dp)
                .onGloballyPositioned { centre.value = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) }
                .clip(CircleShape)
                .background(colour.toColor())
                .then(if (selected) Modifier.border(3.dp, palette.text, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            // A tick as well as the ring, so the choice never rests on colour alone.
            if (selected) CheckGlyph(palette.background, Modifier.size(24.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(name, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = palette.text)
    }
}

/**
 * A swatch for a row of all six colours (a moment's settings): a 44 dp circle with no name shown
 * (it's still read out), the chosen one inside a 3 dp cream ring, with a tick so the choice never
 * rests on colour alone. The target is 48 dp.
 */
@Composable
private fun CompactSwatch(colour: MomentColour, selected: Boolean, modifier: Modifier, flood: ColourFlood?, onClick: () -> Unit) {
    val name = stringResource(ColourNames.getValue(colour))
    val haptics = LocalHaptics.current
    val centre = remember { mutableStateOf(Offset.Unspecified) }
    Box(
        modifier
            .size(MinTouchTarget)
            .focusRing()
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton) {
                if (flood != null && centre.value.isSpecified) flood.from = centre.value
                // A light tap as the new colour starts to flood the screen.
                if (!selected) haptics.play(HapticEvent.TAP)
                onClick()
            }
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .onGloballyPositioned { centre.value = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) }
                .clip(CircleShape)
                .background(colour.toColor())
                .then(if (selected) Modifier.border(3.dp, palette.text, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) CheckGlyph(palette.background, Modifier.size(18.dp))
        }
    }
}

/**
 * "Preview": a mini tile and a celebration card side by side in the chosen colour, from the real
 * milestone engine.
 */
@Composable
private fun ColourPreview(draft: MomentDraft, colour: Color, services: io.github.davinkaru.anyversary.AppServices) {
    val today = remember { services.reminders.today() }
    val moment = remember(draft) { runCatching { draft.toMoment(MomentId("preview"), today) }.getOrNull() } ?: return
    val engine = services.reminders.milestones
    val days = remember(moment) { engine.countAt(moment, CountingUnit.DAYS, today) }
    val next = remember(moment) { engine.nextMilestone(moment, today) }
    val number = days?.let { MomentWording.number(it) } ?: MomentWording.reveal(moment, 0).number
    val unit = days?.let { MomentWording.count(CountingUnit.DAYS, it).substringAfter(' ') }
    val small = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(Res.string.setup_colour_preview), style = small, color = palette.textSecondary, modifier = Modifier.padding(start = 4.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.height(IntrinsicSize.Min).semantics(mergeDescendants = true) { },
        ) {
            val shape = RoundedCornerShape(18.dp)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(palette.tintedSurface(colour, 0.16f))
                    .border(1.dp, palette.tintedSurface(colour, 0.32f), shape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(moment.title, style = small, color = palette.textOnTint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(number, style = numberStyle().copy(fontSize = 34.sp, lineHeight = 34.sp, letterSpacing = 0.sp), color = colour, modifier = Modifier.alignByBaseline())
                    if (unit != null) Text(unit, style = small, color = palette.textOnTint, modifier = Modifier.alignByBaseline())
                }
            }
            if (next != null) {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .background(colour)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(Res.string.setup_colour_celebration), style = small.copy(fontWeight = FontWeight.SemiBold), color = palette.background)
                    Text(
                        next.value?.let { MomentWording.count(next.unit, it) } ?: MomentWording.milestoneLine(next.moment, next),
                        style = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 24.sp),
                        color = palette.background,
                    )
                }
            }
        }
    }
}

// 1.5 · Would you like a heads-up?

@Composable
internal fun HeadsUpStep(
    draft: MomentDraft,
    onChange: (MomentDraft) -> Unit,
    saving: Boolean,
    saveFailed: Boolean,
    onAdd: () -> Unit,
) {
    val services = LocalAppServices.current
    val scope = rememberCoroutineScope()
    val colour = draft.colour.toColor()
    var time by remember { mutableStateOf<LocalTime?>(null) }
    var willAsk by remember { mutableStateOf(false) }
    var changingTime by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val reminderSettings = services.reminders.settings()
        time = reminderSettings.deliveryTime
        willAsk = services.reminders.willAskPermission()
        // New moments start with the heads-ups chosen in Settings › Notifications.
        if (draft.headsUpDefaults != reminderSettings.headsUpDefaults) onChange(draft.copy(headsUpDefaults = reminderSettings.headsUpDefaults))
    }

    StepPage(
        headline = stringResource(Res.string.setup_headsup_headline),
        subline = stringResource(Res.string.setup_headsup_subline),
        buttons = {
            if (willAsk) {
                Text(
                    stringResource(Res.string.setup_headsup_permission),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
                    color = palette.textOnTint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )
            }
            if (saveFailed) Problem(stringResource(Res.string.setup_save_failed))
            PrimaryButton(stringResource(Res.string.setup_add), onClick = onAdd, colour = colour, modifier = Modifier.alpha(if (saving) 0.6f else 1f))
        },
    ) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(HeadsUp.NONE, Res.string.setup_headsup_none, Res.string.setup_headsup_none_sub),
                Triple(HeadsUp.DAY_BEFORE, Res.string.setup_headsup_day, Res.string.setup_headsup_day_sub),
                Triple(HeadsUp.WEEK_BEFORE, Res.string.setup_headsup_week, Res.string.setup_headsup_week_sub),
            ).forEach { (choice, title, subtitle) ->
                RadioCard(
                    title = stringResource(title),
                    subtitle = stringResource(subtitle),
                    selected = draft.headsUpOrDefault == choice,
                    colour = colour,
                    titleSize = 16.sp,
                ) { onChange(draft.copy(headsUp = choice)) }
            }
        }
        val shown = time
        if (shown != null) {
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.setup_headsup_time, clockTime(shown)),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                    color = palette.textOnTint,
                    modifier = Modifier.padding(start = 4.dp).weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                )
                QuietButton(stringResource(Res.string.setup_headsup_change_time), onClick = { changingTime = !changingTime }, size = 14.sp, underline = true)
            }
            if (changingTime) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(-30 to Res.string.setup_headsup_earlier, 30 to Res.string.setup_headsup_later).forEach { (minutes, label) ->
                        SecondaryButton(stringResource(label), modifier = Modifier.weight(1f), onClick = {
                            val moved = shifted(shown, minutes)
                            time = moved
                            scope.launch { services.reminders.setDeliveryTime(moved) }
                        })
                    }
                }
            }
        }
    }
}

@Composable
internal fun RadioCard(title: String, subtitle: String, selected: Boolean, colour: Color, titleSize: TextUnit = 15.sp, onClick: () -> Unit) {
    // Chosen: a light wash of the colour (cream at 8%, a moment's colour at 12%) and its edge;
    // otherwise clear, with the 3:1 control edge.
    val wash = colour.copy(alpha = if (colour == palette.text) 0.08f else 0.12f)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .focusRing(18.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) wash else Color.Transparent)
            .border(1.5.dp, if (selected) colour else palette.controlEdge, RoundedCornerShape(18.dp))
            .tickingSelectable(selected = selected, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(CircleShape).border(2.dp, if (selected) colour else palette.controlEdge, CircleShape).clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(10.dp).clip(CircleShape).background(colour))
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = titleSize, lineHeight = titleSize * 1.35f, fontWeight = FontWeight.Medium), color = palette.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = palette.textSecondary)
        }
    }
}

/** "9:00 am", "6:30 pm". */
internal fun clockTime(time: LocalTime): String {
    val hour = time.hour % 12
    val minute = time.minute.toString().padStart(2, '0')
    return "${if (hour == 0) 12 else hour}:$minute ${if (time.hour < 12) "am" else "pm"}"
}

/** [time] moved by [minutes], wrapping round midnight. */
internal fun shifted(time: LocalTime, minutes: Int): LocalTime {
    val total = ((time.hour * 60 + time.minute + minutes) % (24 * 60) + 24 * 60) % (24 * 60)
    return LocalTime(total / 60, total % 60)
}
