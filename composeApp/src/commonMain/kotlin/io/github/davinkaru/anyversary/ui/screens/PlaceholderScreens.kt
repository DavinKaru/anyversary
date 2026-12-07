/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.resources.*
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.numberStyle
import io.github.davinkaru.anyversary.ui.theme.toColor

/** One moment in detail. */
@Composable
fun MomentScreen(screen: Screen.Moment, onBack: () -> Unit, onPreviewCelebration: () -> Unit) {
    val moment = rememberMoment(screen.id)
    PlaceholderScreen(
        title = moment?.title ?: stringResource(Res.string.moment_title),
        description = stringResource(Res.string.moment_placeholder),
        onBack = onBack,
    ) {
        OutlinedButton(onClick = onPreviewCelebration) {
            Text(stringResource(Res.string.preview_celebration), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Adding a new moment. */
@Composable
fun AddMomentScreen(onBack: () -> Unit) {
    PlaceholderScreen(
        title = stringResource(Res.string.add_a_moment),
        description = stringResource(Res.string.add_moment_placeholder),
        onBack = onBack,
    )
}

/**
 * A milestone being celebrated. The glow is still when the user has asked for reduced motion. A
 * remembrance day is quiet instead: no glow, no number, no "celebration".
 */
@Composable
fun CelebrationScreen(screen: Screen.Celebration, onBack: () -> Unit) {
    val moment = screen.momentId?.let { rememberMoment(it) }
    if (moment?.kind == MomentKind.REMEMBRANCE) {
        PlaceholderScreen(
            title = moment.title,
            description = stringResource(Res.string.remembrance_day_placeholder, MomentWording.rememberedName(moment)),
            onBack = onBack,
        )
        return
    }
    PlaceholderScreen(
        title = moment?.title ?: stringResource(Res.string.celebration_title),
        description = stringResource(Res.string.celebration_placeholder),
        onBack = onBack,
    ) {
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CelebrationGlow()
            Text(text = "1,000", style = numberStyle(), color = MomentColour.AMBER.toColor())
        }
    }
}

@Composable
private fun CelebrationGlow() {
    val ring = Modifier
        .size(220.dp)
        .border(1.dp, MomentColour.AMBER.toColor().copy(alpha = 0.5f), CircleShape)
    if (LocalReducedMotion.current) {
        Box(ring)
        return
    }
    val pulse = rememberInfiniteTransition(label = "celebration").animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow",
    )
    Box(
        ring.graphicsLayer {
            scaleX = pulse.value
            scaleY = pulse.value
        },
    )
}

/** The saved moment with [id] (or a sample one), once it has loaded; null if there's none. */
@Composable
private fun rememberMoment(id: MomentId): Moment? {
    val moments = LocalAppServices.current.moments
    val moment by produceState(initialValue = SampleMoments.byId(id), id) {
        value = try {
            moments.get(id)
        } catch (e: MomentsFileException) {
            null
        } ?: SampleMoments.byId(id)
    }
    return moment
}

/** A themed stand-in for a screen still to be built: its name in Fraunces and one line of copy. */
@Composable
internal fun PlaceholderScreen(
    title: String,
    description: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack) {
            Text(stringResource(Res.string.back), style = MaterialTheme.typography.labelLarge)
        }
        Text(text = title, style = MaterialTheme.typography.displaySmall)
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}
