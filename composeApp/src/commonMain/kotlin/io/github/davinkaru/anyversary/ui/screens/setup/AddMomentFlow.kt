/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.setup

import io.github.davinkaru.anyversary.ui.haptics.QuietHaptics
import io.github.davinkaru.anyversary.ui.haptics.LocalHaptics
import io.github.davinkaru.anyversary.ui.haptics.HapticEvent
import androidx.compose.foundation.layout.size
import io.github.davinkaru.anyversary.ui.components.rememberColourFlood
import io.github.davinkaru.anyversary.ui.components.floodBackground
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.setup.MomentDraft
import io.github.davinkaru.anyversary.core.setup.OwnerChoice
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_back
import io.github.davinkaru.anyversary.resources.action_close
import io.github.davinkaru.anyversary.resources.setup_save_failed
import io.github.davinkaru.anyversary.resources.step_of
import io.github.davinkaru.anyversary.ui.PlatformBackHandler
import io.github.davinkaru.anyversary.ui.components.BackGlyph
import io.github.davinkaru.anyversary.ui.components.CloseGlyph
import io.github.davinkaru.anyversary.ui.components.IconButton
import io.github.davinkaru.anyversary.ui.components.StepSegments
import io.github.davinkaru.anyversary.ui.rememberAnnouncer
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** The steps of adding a moment, in order. The quote step is for remembrances only. */
internal enum class SetupStep { KIND, DETAILS, QUOTE, COLOUR, HEADS_UP, REVEAL }

private fun stepsFor(kind: MomentKind?): List<SetupStep> =
    SetupStep.entries.filter { it != SetupStep.QUOTE || kind == MomentKind.REMEMBRANCE }

/**
 * Adding a moment: what kind, who/what/when, a quote (remembrance only), a colour, a heads-up, then
 * the reveal. [initialKind] skips straight past the first question (a quick-start chip).
 * [onClose] leaves without adding anything; [onFinished] leaves after adding, from the reveal;
 * [onOpenMilestones] opens Settings › Milestones from the reveal's tip about Extras.
 */
@Composable
fun AddMomentFlow(initialKind: MomentKind?, onClose: () -> Unit, onFinished: () -> Unit, onOpenMilestones: () -> Unit) {
    val services = LocalAppServices.current
    val scope = rememberCoroutineScope()
    val reduced = LocalReducedMotion.current
    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(initialKind?.let { MomentDraft(it) }) }
    var step by rememberSaveable { mutableStateOf(if (initialKind != null) SetupStep.DETAILS else SetupStep.KIND) }
    var savedId by rememberSaveable { mutableStateOf<String?>(null) }
    var saveFailed by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val announce = rememberAnnouncer()
    val saveFailedText = stringResource(Res.string.setup_save_failed)

    val steps = stepsFor(draft?.kind)
    val index = steps.indexOf(step)
    fun back() {
        if (index <= 0) onClose() else step = steps[index - 1]
    }
    fun next() {
        step = steps[(index + 1).coerceAtMost(steps.lastIndex)]
    }
    // System back steps back through the questions; after adding, it leaves like the close button.
    PlatformBackHandler(enabled = true) { if (step == SetupStep.REVEAL) onFinished() else back() }

    // Each step after the first wears the moment's colour (the kind's, until one is picked).
    val colour = draft?.colour?.toColor() ?: palette.text
    val tinted = step != SetupStep.KIND
    val background = when {
        step == SetupStep.REVEAL && draft?.kind == MomentKind.REMEMBRANCE -> palette.remembranceBackground
        tinted -> palette.tinted(colour)
        else -> palette.background
    }

    // Picking a colour floods the page from the swatch; any other change of background is immediate.
    val flood = rememberColourFlood(background)
    val haptics = LocalHaptics.current

    // Remembrance is quiet from the moment it's chosen: no haptics anywhere in its setup.
    QuietHaptics(quiet = draft?.kind == MomentKind.REMEMBRANCE) { Column(Modifier.fillMaxSize().floodBackground(flood).safeDrawingPadding()) {
        Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step == SetupStep.REVEAL) {
                Spacer(Modifier.weight(1f))
                IconButton(stringResource(Res.string.action_close), onFinished, circle = true) { CloseGlyph(palette.text, Modifier.size(18.dp)) }
            } else {
                val first = index == 0
                IconButton(stringResource(if (first) Res.string.action_close else Res.string.action_back), ::back, circle = true) {
                    if (first) CloseGlyph(palette.text, Modifier.size(18.dp)) else BackGlyph(palette.text, Modifier.size(20.dp))
                }
                Spacer(Modifier.width(8.dp))
                StepSegments(
                    current = index,
                    total = steps.size,
                    colour = if (tinted) colour else palette.text,
                    label = stringResource(Res.string.step_of, index + 1, steps.size),
                    modifier = Modifier.weight(1f).padding(end = 16.dp),
                )
            }
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (reduced) EnterTransition.None togetherWith ExitTransition.None else fadeIn(tween(240)) togetherWith fadeOut(tween(160))
            },
            modifier = Modifier.weight(1f),
            label = "setup",
        ) { shown ->
            Box(Modifier.fillMaxSize()) {
                val current = draft
                when {
                    shown == SetupStep.KIND || current == null -> KindStep(
                        onPick = { kind ->
                            // Keep the answers if the kind didn't change; start afresh if it did.
                            if (current?.kind != kind) draft = MomentDraft(kind)
                            step = SetupStep.DETAILS
                        },
                    )
                    shown == SetupStep.DETAILS -> DetailsStep(current, onChange = { draft = it }, onContinue = ::next)
                    shown == SetupStep.QUOTE -> QuoteStep(current, onAnswer = { draft = current.copy(quotes = it); next() })
                    shown == SetupStep.COLOUR -> ColourStep(current, flood, onChange = { draft = it }, onContinue = ::next)
                    shown == SetupStep.HEADS_UP -> HeadsUpStep(
                        draft = current,
                        onChange = { draft = it },
                        saving = saving,
                        saveFailed = saveFailed,
                        onAdd = {
                            if (saving) return@HeadsUpStep
                            saving = true
                            saveFailed = false
                            scope.launch {
                                try {
                                    val id = savedId ?: newMomentId()
                                    val moment = current.toMoment(MomentId(id), services.reminders.today())
                                    services.moments.add(moment)
                                    savedId = id
                                    if (moment.kind != MomentKind.REMEMBRANCE) haptics.play(HapticEvent.SUCCESS)
                                    // The system's notification prompt, on the first moment only.
                                    services.reminders.afterAddingMoment()
                                    step = SetupStep.REVEAL
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    // The file couldn't be written: nothing was added, so they can try again.
                                    // Said each time: the note may already be showing.
                                    saveFailed = true
                                    announce(saveFailedText)
                                } finally {
                                    saving = false
                                }
                            }
                        },
                    )
                    else -> savedId?.let { id ->
                        RevealStep(momentId = MomentId(id), onSeeTimeline = onFinished, onOpenMilestones = onOpenMilestones)
                    }
                }
            }
        }
    } }
}

@OptIn(ExperimentalUuidApi::class)
private fun newMomentId(): String = Uuid.random().toString()

/** Keeps the draft through rotation and process death, field by field. */
private val DraftSaver = mapSaver<MomentDraft?>(
    save = { draft ->
        if (draft == null) {
            emptyMap()
        } else {
            mapOf(
                "kind" to draft.kind.name,
                "owner" to draft.owner?.name,
                "name" to draft.name,
                "withName" to draft.withName,
                "occasion" to draft.occasion?.name,
                "phrase" to draft.phrase,
                "day" to draft.day,
                "month" to draft.month,
                "year" to draft.year,
                "colour" to draft.colour.name,
                "headsUp" to draft.headsUp?.name,
                "quotes" to draft.quotes,
                "illustration" to draft.illustrationId,
            )
        }
    },
    restore = { map ->
        val kind = (map["kind"] as? String)?.let { name -> MomentKind.entries.firstOrNull { it.name == name } }
        kind?.let {
            MomentDraft(
                kind = it,
                owner = (map["owner"] as? String)?.let { name -> OwnerChoice.entries.firstOrNull { o -> o.name == name } },
                name = map["name"] as? String ?: "",
                withName = map["withName"] as? String ?: "",
                occasion = (map["occasion"] as? String)?.let { name -> AnniversaryOccasion.entries.firstOrNull { o -> o.name == name } },
                phrase = map["phrase"] as? String ?: "",
                day = map["day"] as? Int,
                month = map["month"] as? Int,
                year = map["year"] as? Int,
                colour = (map["colour"] as? String)?.let { name -> MomentColour.entries.firstOrNull { c -> c.name == name } } ?: it.defaultColour,
                headsUp = (map["headsUp"] as? String)?.let { name -> HeadsUp.entries.firstOrNull { h -> h.name == name } },
                quotes = map["quotes"] as? Boolean ?: false,
                illustrationId = map["illustration"] as? String,
            )
        }
    },
)
