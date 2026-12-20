/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.celebration

import io.github.davinkaru.anyversary.resources.share_another_line
import androidx.compose.foundation.layout.heightIn
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.components.ShuffleGlyph
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.runtime.mutableIntStateOf
import io.github.davinkaru.anyversary.ui.components.MinTouchTarget
import io.github.davinkaru.anyversary.ui.components.ChoiceChip
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import io.github.davinkaru.anyversary.ui.components.focusOnOpen
import io.github.davinkaru.anyversary.ui.factUnits
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.card.Celebrations
import io.github.davinkaru.anyversary.core.card.MomentCards
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.perspective.PerspectiveFacts
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.core.reminder.RevealSentence
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_back
import io.github.davinkaru.anyversary.resources.app_name
import io.github.davinkaru.anyversary.resources.share_bold
import io.github.davinkaru.anyversary.resources.share_card_description
import io.github.davinkaru.anyversary.resources.share_failed
import io.github.davinkaru.anyversary.resources.share_image
import io.github.davinkaru.anyversary.resources.share_note
import io.github.davinkaru.anyversary.resources.share_perspective
import io.github.davinkaru.anyversary.resources.share_quiet
import io.github.davinkaru.anyversary.resources.share_save
import io.github.davinkaru.anyversary.resources.share_save_failed
import io.github.davinkaru.anyversary.resources.share_saved
import io.github.davinkaru.anyversary.resources.share_style
import io.github.davinkaru.anyversary.resources.share_title
import io.github.davinkaru.anyversary.ui.MomentsState
import io.github.davinkaru.anyversary.ui.components.BackGlyph
import io.github.davinkaru.anyversary.ui.components.IconButton
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.components.SwitchRow
import io.github.davinkaru.anyversary.ui.encodePng
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.illustration.IllustrationMode
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.rememberAnnouncer
import io.github.davinkaru.anyversary.ui.rememberImageSharer
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.screens.rememberToday
import io.github.davinkaru.anyversary.ui.theme.frauncesItalic
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.numberStyle
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** The two looks of a share card. */
private enum class CardStyle { BOLD, QUIET }

/**
 * What a share card says, already worded. [lines] are the perspective lines it can carry, in the
 * first person and in deck order (no two of a family in a row), the strongest first.
 */
private class CardWords(val title: String, val sentence: RevealSentence, val dates: String, val lines: List<String>) {
    /** The perspective line at [index], going round; null when there are none. */
    fun perspective(index: Int): String? = if (lines.isEmpty()) null else lines[index.mod(lines.size)]

    /** Shared alongside the image, so people using screen readers get the same words. */
    fun text(perspective: String?): String = buildString {
        append(title)
        append(": ")
        append(sentence.sentence)
        append('.')
        if (perspective != null) append(" ").append(perspective)
    }
}

/**
 * "Share this moment": a 300×375 card in the Bold style (the moment's colour, the illustration as a
 * light watermark behind the words) or Quiet (dark, the illustration dimmed to 60%), with an
 * optional perspective line. "Share image" renders it to PNG and opens the share sheet with the
 * card's words as text; "Save" puts it in the phone's photos.
 */
@Composable
fun ShareCardScreen(screen: Screen.Share, onBack: () -> Unit) {
    val services = LocalAppServices.current
    val state by rememberMoments(services.moments)
    val today = rememberToday { services.reminders.today() }
    val engine = services.reminders.milestones
    val moment = (state as? MomentsState.Loaded)?.moments?.firstOrNull { it.id == screen.momentId }
    if (moment == null) {
        Box(Modifier.fillMaxSize().background(palette.background))
        return
    }
    val units = factUnits()
    val words = remember(moment, screen.date, units) { wordsFor(moment, screen.date, today, engine, units) }
    var style by rememberSaveable { mutableStateOf(CardStyle.BOLD) }
    var withPerspective by rememberSaveable { mutableStateOf(true) }
    var lineIndex by rememberSaveable { mutableIntStateOf(0) }
    val perspective = if (withPerspective) words.perspective(lineIndex) else null
    // Said as each one comes: the new line, and how saving or sharing went (a repeat isn't a
    // change, so a live region would stay silent the second time).
    val announce = rememberAnnouncer()
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val sharer = rememberImageSharer()
    val layer = rememberGraphicsLayer()
    val colour = moment.colour.toColor()
    val saved = stringResource(Res.string.share_saved)
    val saveFailed = stringResource(Res.string.share_save_failed)
    val shareFailed = stringResource(Res.string.share_failed)
    val description = stringResource(Res.string.share_card_description, words.text(perspective))

    fun render(then: (ByteArray) -> Unit) {
        scope.launch { then(layer.toImageBitmap().encodePng()) }
    }

    Column(Modifier.fillMaxSize().background(palette.tinted(colour)).safeDrawingPadding()) {
        // Back, and the title centred.
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(stringResource(Res.string.action_back), onBack, circle = true) { BackGlyph(palette.text, Modifier.size(20.dp)) }
            Text(
                stringResource(Res.string.share_title),
                style = TextStyle(fontFamily = frauncesText(), fontSize = 20.sp, lineHeight = 26.sp),
                color = palette.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).focusOnOpen().semantics { heading() },
            )
            Spacer(Modifier.width(MinTouchTarget))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .widthIn(max = 300.dp)
                    .fillMaxWidth()
                    .aspectRatio(300f / 375f)
                    .clearAndSetSemantics { contentDescription = description }
                    // Recorded as it's drawn, so the image shared is exactly the card on screen.
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    },
            ) {
                ShareCard(moment, words, style, perspective)
            }
            Column(Modifier.fillMaxWidth()) {
                val styleLabel = stringResource(Res.string.share_style)
                Text(
                    styleLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = palette.textSecondary,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                // Two pills, the chosen one filled cream.
                Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CardStyle.BOLD to Res.string.share_bold, CardStyle.QUIET to Res.string.share_quiet).forEach { (option, name) ->
                        ChoiceChip(stringResource(name), selected = style == option, onClick = { style = option }, colour = palette.text)
                    }
                }
            }
            if (words.lines.isNotEmpty()) {
                SwitchRow(stringResource(Res.string.share_perspective), null, withPerspective, colour) { withPerspective = it }
                // Another line from the deck, a different kind of fact each time.
                if (withPerspective && words.lines.size > 1) {
                    Row(
                        Modifier
                            .heightIn(min = MinTouchTarget)
                            .focusRing()
                            .clip(CircleShape)
                            .border(2.dp, palette.controlEdge, CircleShape)
                            .clickable(role = Role.Button) {
                                lineIndex++
                                words.perspective(lineIndex)?.let(announce)
                            }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ShuffleGlyph(palette.text, Modifier.size(18.dp))
                        Text(
                            stringResource(Res.string.share_another_line),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            color = palette.text,
                        )
                    }
                }
            }
            status?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.text)
            }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(Res.string.share_note),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = palette.textSecondary,
            )
            // Side by side: share takes the room, Save fits its word.
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton(stringResource(Res.string.share_image), onClick = {
                    render { png -> status = (if (sharer.share(png, words.text(perspective))) null else shareFailed)?.also(announce) }
                }, colour = colour, modifier = Modifier.weight(1f))
                SecondaryButton(stringResource(Res.string.share_save), onClick = {
                    render { png -> status = (if (sharer.save(png, "Anyversary ${moment.title} ${today}.png")) saved else saveFailed).also(announce) }
                }, modifier = Modifier.width(IntrinsicSize.Max))
            }
        }
    }
}

private fun wordsFor(
    moment: Moment,
    date: LocalDate?,
    today: LocalDate,
    engine: io.github.davinkaru.anyversary.core.milestone.MilestoneEngine,
    units: io.github.davinkaru.anyversary.core.perspective.MeasurementSystem?,
): CardWords {
    val milestone = date?.let { day ->
        engine.milestonesIn(moment, object : ClosedRange<LocalDate> {
            override val start = day
            override val endInclusive = day
        }).firstOrNull()
    } ?: if (date != null) Celebrations.milestoneFor(moment, engine, today) else null
    val sentence = if (milestone != null) MomentWording.celebration(moment, milestone) else MomentCards.build(moment, engine, today).sentence
    val until = milestone?.date ?: today
    val dates = if (moment.datePrecision == io.github.davinkaru.anyversary.core.moment.DatePrecision.NO_YEAR) {
        MomentWording.shortDate(until)
    } else {
        "${MomentWording.shortDate(moment.date)} → ${MomentWording.shortDate(until)}"
    }
    // The facts for the day, spoken by the person sharing ("I've lived through … since I started
    // running"), the strongest first.
    val lines = units?.let {
        PerspectiveFacts().deck(moment, until, it, since = MomentWording.sinceInFirstPerson(moment), firstPerson = true).cards.map { card -> card.text }
    }.orEmpty()
    return CardWords(moment.title, sentence, dates, lines)
}

/**
 * The card itself, drawn at a fixed text size so the image looks the same on every phone. Bold:
 * the moment's colour, dark ink, the illustration as a light watermark behind the words. Quiet:
 * dark, cream ink, the number in the moment's colour, the illustration dimmed to 60%.
 */
@Composable
private fun ShareCard(moment: Moment, words: CardWords, style: CardStyle, perspective: String?) {
    val colour = moment.colour.toColor()
    val bold = style == CardStyle.BOLD
    val ink = if (bold) palette.background else palette.text
    // The perspective line and dates, a step quieter than the words.
    val quiet = if (bold) palette.background.copy(alpha = 0.8f) else palette.textSecondary
    val shape = RoundedCornerShape(28.dp)
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(if (bold) colour else palette.background)
                .then(if (bold) Modifier else Modifier.border(1.dp, palette.controlEdge, shape)),
        ) {
            moment.illustrationId?.let { id ->
                Illustration(
                    id = id,
                    colour = colour,
                    mode = if (bold) IllustrationMode.WATERMARK else IllustrationMode.DIM,
                    still = true,
                    // Large, tilted, bleeding off the card's left and bottom edges behind the words.
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-70).dp, y = 96.dp)
                        .size(400.dp)
                        .rotate(-16f)
                        .alpha(if (bold) 1f else 0.6f),
                )
            }
            Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 26.dp)) {
                Text(
                    words.title,
                    style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 25.sp),
                    color = ink,
                )
                Spacer(Modifier.weight(1f))
                val sentence = words.sentence
                val text = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 28.sp)
                if (sentence.lead.isNotEmpty()) Text(sentence.lead, style = text, color = ink)
                // One line always: a long number shrinks to fit the card.
                BasicText(
                    sentence.number,
                    style = numberStyle().copy(fontSize = 96.sp, lineHeight = 1.em, color = if (bold) ink else colour),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 48.sp, maxFontSize = 96.sp, stepSize = 2.sp),
                )
                if (sentence.rest.isNotEmpty()) Text(sentence.rest, style = text, color = ink)
                if (perspective != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(perspective, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 19.6.sp), color = quiet)
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(words.dates, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium), color = quiet, modifier = Modifier.weight(1f))
                    Text(
                        stringResource(Res.string.app_name),
                        style = TextStyle(fontFamily = frauncesItalic(), fontStyle = FontStyle.Italic, fontSize = 14.sp),
                        color = ink,
                    )
                }
            }
        }
    }
}
