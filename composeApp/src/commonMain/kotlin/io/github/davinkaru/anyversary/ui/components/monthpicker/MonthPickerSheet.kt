/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components.monthpicker

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_done
import io.github.davinkaru.anyversary.resources.month_picker_group
import io.github.davinkaru.anyversary.resources.month_picker_selected
import io.github.davinkaru.anyversary.resources.month_picker_title
import io.github.davinkaru.anyversary.ui.components.MonthNames
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.focusRing
import io.github.davinkaru.anyversary.ui.haptics.QuietHaptics
import io.github.davinkaru.anyversary.ui.haptics.tickingSelectable
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.inter
import io.github.davinkaru.anyversary.ui.theme.motionSpec
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** CSS `ease`, which the design's colour changes use. */
private val CssEase = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)

/** The design's springy curve: a small overshoot as a card lifts or a gem turns. */
private val Spring = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

private val CardShape = RoundedCornerShape(18.dp)
private val CardHeight = 88.dp
private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** At 150% text or larger the cards go two to a row, so the month names keep their size. */
private const val TWO_COLUMN_FONT_SCALE = 1.5f

/**
 * "Which month?": a bottom sheet with twelve month cards in a 3 × 4 grid and Done. Picking a card
 * changes [pick]'s choice; Done hands the date with that month to [onDone] (its day clamped to fit)
 * and closes; a swipe down, a tap outside or Back closes without changing anything ([onClose]
 * alone). [variant] picks the cards: birthstones, or the quiet remembrance ones. Done is in
 * [accent] (the moment's colour); a remembrance's is always sand.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MonthPickerSheet(
    variant: MonthPickerVariant,
    pick: MonthPick,
    accent: Color,
    onDone: (DateParts) -> Unit,
    onClose: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val remembrance = variant == MonthPickerVariant.REMEMBRANCE
    // The first card picked tilts as designed; each later pick gets a fresh tilt.
    var tilt by remember { mutableFloatStateOf(FIRST_TILT_DEGREES) }
    val edge = palette.controlEdge

    // Remembrance stays quiet: no haptics, whatever surrounds the sheet.
    QuietHaptics(quiet = remembrance) {
        ModalBottomSheet(
            onDismissRequest = onClose,
            sheetState = sheet,
            shape = SheetShape,
            containerColor = palette.raised,
            contentColor = palette.text,
            scrimColor = MonthPickerColours.Scrim,
            dragHandle = { DragHandle() },
            // The foot is padded here (at least 28 dp, clear of the navigation bar), as designed.
            contentWindowInsets = { WindowInsets.safeDrawing.only(WindowInsetsSides.Top) },
            modifier = Modifier.topEdge(edge, 28.dp),
        ) {
            val navigationBar = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = maxOf(28.dp, navigationBar)),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    stringResource(Res.string.month_picker_title),
                    style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 29.sp),
                    color = palette.text,
                    modifier = Modifier.semantics { heading() },
                )
                MonthGrid(variant, chosen = pick.chosen, tilt = tilt) { month ->
                    if (pick.choose(month)) tilt = nextTilt(tilt)
                }
                Text(
                    pick.chosen?.let { stringResource(Res.string.month_picker_selected, MonthNames[it - 1]) } ?: "",
                    style = TextStyle(fontFamily = inter(), fontSize = 13.sp, lineHeight = 16.sp, textAlign = TextAlign.Center),
                    color = palette.textSecondary,
                    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                )
                // The design pins Done to the foot of a 610 dp sheet, a little below the live line.
                Spacer(Modifier.height(13.dp))
                PrimaryButton(
                    stringResource(Res.string.action_done),
                    onClick = {
                        onDone(pick.done())
                        scope.launch { sheet.hide() }.invokeOnCompletion { onClose() }
                    },
                    colour = if (remembrance) MonthPickerColours.Sand else accent,
                    contentColour = MonthPickerColours.Ink,
                )
            }
        }
    }
}

/** The 40 × 4 dp handle, 12 dp below the sheet's top. Decorative: swiping works anywhere on the sheet. */
@Composable
private fun DragHandle() {
    Box(
        Modifier
            .padding(top = 12.dp)
            .size(40.dp, 4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(MonthPickerColours.Handle)
            .clearAndSetSemantics { },
    )
}

/**
 * The twelve cards, three to a row (two at large text sizes), as a radio group labelled "Month".
 * The row holding the chosen card is drawn above the others, so its lifted card isn't covered.
 */
@Composable
private fun MonthGrid(variant: MonthPickerVariant, chosen: Int?, tilt: Float, onPick: (Int) -> Unit) {
    val columns = if (LocalDensity.current.fontScale >= TWO_COLUMN_FONT_SCALE) 2 else 3
    val label = stringResource(Res.string.month_picker_group)
    Column(
        Modifier.fillMaxWidth().selectableGroup().semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        (1..12).chunked(columns).forEach { row ->
            Row(
                Modifier.fillMaxWidth().zIndex(if (chosen in row) 1f else 0f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { month ->
                    val selected = month == chosen
                    val cardModifier = Modifier.weight(1f).zIndex(if (selected) 1f else 0f)
                    when (variant) {
                        MonthPickerVariant.BIRTHSTONE -> BirthstoneCard(month, selected, tilt, cardModifier) { onPick(month) }
                        MonthPickerVariant.REMEMBRANCE -> RemembranceCard(month, selected, cardModifier) { onPick(month) }
                    }
                }
            }
        }
    }
}

/**
 * A birthstone card: tinted in its stone's shade, with the stone as a watermark cropped by the
 * bottom-right corner. Picked, it deepens to the selected shade, takes a cream edge and tick, lifts
 * and tilts, its gem brightens, grows and turns, and a glint sweeps across once. With reduced
 * motion (or Still) only the colours, edge and tick change, at once.
 */
@Composable
private fun BirthstoneCard(month: Int, selected: Boolean, tilt: Float, modifier: Modifier, onClick: () -> Unit) {
    val stone = Birthstones[month - 1]
    val still = LocalReducedMotion.current
    val background by animateColorAsState(if (selected) stone.selected else stone.resting, motionSpec(tween(500, easing = CssEase)))
    val text by animateColorAsState(if (selected) stone.selectedText else MonthPickerColours.Cream, motionSpec(tween(300, easing = CssEase)))
    val edge by animateColorAsState(if (selected) MonthPickerColours.Cream else MonthPickerColours.RestingEdge, motionSpec(tween(300, easing = CssEase)))
    val moves = selected && !still
    val lift by animateFloatAsState(if (moves) 1.06f else 1f, motionSpec(tween(320, easing = Spring)))
    val turn by animateFloatAsState(if (moves) tilt else 0f, motionSpec(tween(320, easing = Spring)))
    val gemAlpha by animateFloatAsState(if (selected) 0.95f else 0.5f, motionSpec(tween(500, easing = CssEase)))
    val gemScale by animateFloatAsState(if (moves) 1.12f else 0.9f, motionSpec(tween(600, easing = Spring)))
    val gemTurn by animateFloatAsState(if (moves) 6f else -10f, motionSpec(tween(600, easing = Spring)))
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(moves) {
        sweep.snapTo(0f)
        if (moves) {
            delay(120)
            sweep.animateTo(1f, tween(900, easing = CssEase))
        }
    }

    CardFrame(
        month = month,
        selected = selected,
        background = background,
        edge = edge,
        edgeWidth = if (selected) 2.dp else 1.dp,
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = lift
            scaleY = lift
            rotationZ = turn
        },
        behind = {
            Box(Modifier.matchParentSize()) {
                Image(
                    painterResource(stone.gem),
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 12.dp, y = 16.dp)
                        .requiredSize(74.dp)
                        .graphicsLayer {
                            alpha = gemAlpha
                            scaleX = gemScale
                            scaleY = gemScale
                            rotationZ = gemTurn
                        },
                )
            }
            Box(Modifier.matchParentSize().glint { sweep.value })
        },
    ) {
        MonthName(month, text)
        Tick(selected, ring = MonthPickerColours.Cream, check = MonthPickerColours.Ink)
    }
}

/**
 * A remembrance card: neutral, with the month's number under its name. Picked, it fills with sand
 * and takes a sand edge and a small tick, in a 0.3 s colour change. Nothing moves.
 */
@Composable
private fun RemembranceCard(month: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val change = motionSpec(tween<Color>(300, easing = CssEase))
    val background by animateColorAsState(if (selected) MonthPickerColours.Sand else MonthPickerColours.RemembranceCard, change)
    val text by animateColorAsState(if (selected) MonthPickerColours.Ink else MonthPickerColours.Cream, change)
    val edge by animateColorAsState(if (selected) MonthPickerColours.Sand else MonthPickerColours.RemembranceEdge, change)
    CardFrame(
        month = month,
        selected = selected,
        background = background,
        edge = edge,
        edgeWidth = if (selected) 2.dp else 1.dp,
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            MonthName(month, text)
            Text(
                month.toString().padStart(2, '0'),
                style = TextStyle(fontFamily = inter(), fontSize = 12.sp, lineHeight = 15.sp),
                color = text.copy(alpha = 0.75f),
            )
        }
        Tick(selected, ring = MonthPickerColours.Ink, check = MonthPickerColours.Sand)
    }
}

/**
 * What every card shares: an 18 dp rounded card at least 88 dp tall, its edge drawn inside the
 * card and the rest cropped within it, a radio button named with the full month only ("September").
 * [behind] draws under the name and tick; nothing inside is read out.
 */
@Composable
private fun CardFrame(
    month: Int,
    selected: Boolean,
    background: Color,
    edge: Color,
    edgeWidth: Dp,
    onClick: () -> Unit,
    modifier: Modifier,
    behind: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    val name = MonthNames[month - 1]
    Box(
        modifier
            .focusRing(18.dp)
            .clip(CardShape)
            .background(background)
            .border(edgeWidth, edge, CardShape)
            .semantics { contentDescription = name }
            .tickingSelectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(edgeWidth)
            .clip(RoundedCornerShape(18.dp - edgeWidth)),
    ) {
        Box(Modifier.clearAndSetSemantics { }) {
            behind()
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = CardHeight - edgeWidth * 2)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                content()
            }
        }
    }
}

/** The month's three letters in Fraunces 22. */
@Composable
private fun MonthName(month: Int, colour: Color) {
    Text(
        MonthNames[month - 1].take(3),
        style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 22.sp),
        color = colour,
        maxLines = 1,
    )
}

/** The small tick of a chosen card: a 20 dp disc in [ring] with a check in [check]. Empty otherwise. */
@Composable
private fun Tick(selected: Boolean, ring: Color, check: Color) {
    Box(
        Modifier.size(20.dp).clip(CircleShape).background(if (selected) ring else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Canvas(Modifier.size(12.dp)) {
                val unit = size.width / 24f
                val path = Path().apply {
                    moveTo(5 * unit, 12 * unit)
                    lineTo(10 * unit, 17 * unit)
                    lineTo(19 * unit, 7 * unit)
                }
                drawPath(path, check, style = Stroke(width = 3 * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/**
 * The glint: a soft band of light at 105°, swept from left of the card ([progress] 0) to right of
 * it (1). Drawn only while it's crossing.
 */
private fun Modifier.glint(progress: () -> Float): Modifier = drawWithContent {
    drawContent()
    val p = progress()
    if (p <= 0f || p >= 1f) return@drawWithContent
    val shift = size.width * (-1.2f + 2.4f * p)
    // CSS gradient line for 105°: through the centre, long enough to reach the far corners.
    val angle = 105.0 * PI / 180.0
    val dx = sin(angle).toFloat()
    val dy = -cos(angle).toFloat()
    val half = (abs(size.width * dx) + abs(size.height * dy)) / 2f
    val centre = Offset(size.width / 2f + shift, size.height / 2f)
    val brush = Brush.linearGradient(
        0.30f to Color.Transparent,
        0.48f to Color.White.copy(alpha = 0.28f),
        0.66f to Color.Transparent,
        start = centre - Offset(dx, dy) * half,
        end = centre + Offset(dx, dy) * half,
    )
    drawRect(brush)
}

/** A 1 dp line along a sheet's rounded top edge, curving down into its corners. */
private fun Modifier.topEdge(colour: Color, radius: Dp): Modifier = drawWithContent {
    drawContent()
    val r = radius.toPx()
    val inset = 0.5.dp.toPx()
    val path = Path().apply {
        moveTo(inset, r)
        arcTo(Rect(inset, inset, 2 * r - inset, 2 * r - inset), 180f, 90f, false)
        lineTo(size.width - r, inset)
        arcTo(Rect(size.width - 2 * r + inset, inset, size.width - inset, 2 * r - inset), 270f, 90f, false)
    }
    drawPath(path, colour, style = Stroke(1.dp.toPx()))
}
