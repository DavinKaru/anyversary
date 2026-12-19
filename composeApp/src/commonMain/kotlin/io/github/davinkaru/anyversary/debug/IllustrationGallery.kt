/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.core.illustration.IllustrationCatalog
import io.github.davinkaru.anyversary.core.illustration.IllustrationUse
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.settings.MotionPreference
import io.github.davinkaru.anyversary.settings.AppPreferences
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.illustration.IllustrationMode
import io.github.davinkaru.anyversary.ui.illustration.IllustrationPalette
import io.github.davinkaru.anyversary.ui.theme.AnyversaryColours
import io.github.davinkaru.anyversary.ui.theme.IllustrationPlayback
import io.github.davinkaru.anyversary.ui.theme.LocalIllustrationPlayback
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.launch

/**
 * Debug builds only (opened from the reminder test screen): every illustration, by category, in a
 * chosen moment colour and mode. The motion chips change the app's real motion setting (Follow my
 * phone / Gentle / Still), so Gentle's two plays and tap-to-replay can be checked on a device. For
 * checking the converter and renderer by eye. "On the card" opens [CardPlacementReview].
 */
@Composable
internal fun IllustrationGallery(preferences: AppPreferences, onBack: () -> Unit) {
    var onCard by remember { mutableStateOf(false) }
    if (onCard) {
        CardPlacementReview(onBack = { onCard = false })
        return
    }
    var colour by remember { mutableStateOf(MomentColour.AMBER) }
    var mode by remember { mutableStateOf(IllustrationMode.NORMAL) }
    val motion = preferences.settings.collectAsState().value.motion
    val playback = LocalIllustrationPlayback.current
    val scope = rememberCoroutineScope()
    // Compact: all 64 on one screen, eight across, for a quick look (and one screenshot).
    var compact by remember { mutableStateOf(true) }
    val c = colour.toColor()
    val tileBackground = when (mode) {
        IllustrationMode.NORMAL -> AnyversaryColours.Raised
        IllustrationMode.POSTER, IllustrationMode.WATERMARK -> c
        IllustrationMode.DIM -> IllustrationPalette.Dark
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
        TextButton(onClick = onBack) { Text("Back", style = MaterialTheme.typography.labelLarge) }
        Text("Illustrations", style = MaterialTheme.typography.headlineMedium)
        Text(
            "${IllustrationCatalog.all.size} illustrations. Quiet ones never move. Now: ${playback.name.lowercase()}" +
                if (playback == IllustrationPlayback.STILL && motion != MotionPreference.STILL) " (the phone asks for reduced motion)." else ". Gentle: tap one to replay.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MomentColour.entries.forEach { option ->
                Box(
                    Modifier
                        .size(32.dp)
                        .background(option.toColor(), CircleShape)
                        .border(2.dp, if (option == colour) AnyversaryColours.TextPrimary else Color.Transparent, CircleShape)
                        .clickable { colour = option },
                )
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IllustrationMode.entries.forEach { option ->
                FilterChip(selected = option == mode, onClick = { mode = option }, label = { Text(option.name.lowercase()) })
            }
            MotionPreference.entries.forEach { option ->
                FilterChip(
                    selected = option == motion,
                    onClick = { scope.launch { preferences.update { it.copy(motion = option) } } },
                    label = { Text(option.name.lowercase().replace('_', ' ')) },
                )
            }
            FilterChip(selected = compact, onClick = { compact = !compact }, label = { Text("compact") })
            FilterChip(selected = false, onClick = { onCard = true }, label = { Text("on the card") })
        }

        if (compact) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                items(IllustrationCatalog.all, key = { it.id }) { illustration ->
                    Box(Modifier.aspectRatio(1f).background(tileBackground, RoundedCornerShape(6.dp))) {
                        Illustration(
                            id = illustration.id,
                            colour = c,
                            mode = mode,
                            modifier = Modifier.fillMaxSize().padding(2.dp),
                            contentDescription = illustration.name,
                        )
                    }
                }
            }
            return@Column
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 96.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IllustrationCatalog.categories.forEach { category ->
                item(key = "category-${category.id}", span = { GridItemSpan(maxLineSpan) }) {
                    Text(category.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
                }
                items(IllustrationCatalog.all.filter { it.category == category.id }, key = { it.id }) { illustration ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1f).background(tileBackground, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Illustration(
                                id = illustration.id,
                                colour = c,
                                mode = mode,
                                modifier = Modifier.fillMaxSize().padding(8.dp),
                                contentDescription = illustration.name,
                            )
                        }
                        Text(illustration.name, style = MaterialTheme.typography.labelMedium)
                        Text(
                            illustration.use.label(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun IllustrationUse.label() = when (this) {
    IllustrationUse.CELEBRATORY -> "celebratory"
    IllustrationUse.EVERYDAY -> "everyday"
    IllustrationUse.QUIET -> "quiet"
}
