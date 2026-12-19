/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.core.home.HomeTile
import io.github.davinkaru.anyversary.core.home.HomeTiles
import io.github.davinkaru.anyversary.core.home.HomeTimeline
import io.github.davinkaru.anyversary.core.home.TimelineCache
import io.github.davinkaru.anyversary.core.home.TimelineSections
import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import io.github.davinkaru.anyversary.core.moment.Moment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** What home's tiles and timeline are built from. */
data class HomeInputs(val moments: List<Moment>, val today: LocalDate, val rules: MilestoneRules)

/**
 * Home's tiles and timeline, built off the main thread and kept for the life of the app.
 *
 * Home is composed afresh each time it comes back into view (after a moment's card, say), and its
 * moments arrive a few frames later. Without these it would have nothing to draw on its first
 * frames, so the tile or row a closing card travels back to could be missing. [keepBuilt] builds
 * them from launch on, whenever the moments or the milestone settings change, so home usually finds
 * them ready, the first time and on every return.
 */
class HomeBuilds {
    /** The tiles, with what they were built from. */
    class Tiles(val inputs: HomeInputs, val tiles: List<HomeTile>)

    /**
     * The timeline, with what it was built from and how far ahead it reaches. A [window] is only the
     * part around today ([TimelineCache.window]), shown while the whole of it is worked out.
     */
    class Timeline(val inputs: HomeInputs, val reach: Int, val sections: TimelineSections, val window: Boolean = false)

    /** Each moment's milestones, kept between builds so a change rebuilds only what it touches. */
    private val cache = TimelineCache()
    private val cacheLock = Mutex()

    private val _tiles = MutableStateFlow<Tiles?>(null)
    private val _timeline = MutableStateFlow<Timeline?>(null)

    /** The latest tiles built, for any inputs. */
    val tiles: StateFlow<Tiles?> = _tiles.asStateFlow()

    /** The latest timeline built, for any inputs and reach. */
    val timeline: StateFlow<Timeline?> = _timeline.asStateFlow()

    /** The tiles for [inputs], if they're the ones built last. */
    fun tilesFor(inputs: HomeInputs?): List<HomeTile>? = _tiles.value?.takeIf { it.inputs == inputs }?.tiles

    /** The timeline for [inputs] reaching [reach] days ahead, if it's the one built last. */
    fun timelineFor(inputs: HomeInputs?, reach: Int): TimelineSections? =
        _timeline.value?.takeIf { !it.window && it.inputs == inputs && it.reach == reach }?.sections

    /** The window around today for [inputs], if it's the timeline built last. */
    fun windowFor(inputs: HomeInputs?): TimelineSections? =
        _timeline.value?.takeIf { it.window && it.inputs == inputs }?.sections

    /** The tiles for [inputs]: the ones built last if they match, otherwise built now, off the main thread. */
    suspend fun buildTiles(inputs: HomeInputs, engine: MilestoneEngine): List<HomeTile> =
        tilesFor(inputs) ?: withContext(Dispatchers.Default) { HomeTiles.build(inputs.moments, engine, inputs.today) }
            .also { _tiles.value = Tiles(inputs, it) }

    /**
     * The timeline for [inputs] reaching [reach] days ahead, like [buildTiles]. Built moment by moment
     * from [cache], so after one moment changes only its milestones are worked out again.
     */
    suspend fun buildTimeline(inputs: HomeInputs, engine: MilestoneEngine, reach: Int): TimelineSections =
        timelineFor(inputs, reach) ?: cacheLock.withLock {
            withContext(Dispatchers.Default) { cache.build(inputs.moments, engine, inputs.today, reach) }
        }.also { _timeline.value = Timeline(inputs, reach, it) }

    /**
     * The window around today for [inputs] ([TimelineCache.window]): what the first screen shows,
     * quick to work out, kept as the latest timeline until the whole of it arrives. Null if the whole
     * timeline for [inputs] is already there.
     */
    suspend fun buildWindow(inputs: HomeInputs, engine: MilestoneEngine): TimelineSections? {
        if (timelineFor(inputs, HomeTimeline.HORIZON_DAYS) != null) return null
        windowFor(inputs)?.let { return it }
        val window = withContext(Dispatchers.Default) { cache.window(inputs.moments, engine, inputs.today) }
        // Kept only if the whole timeline hasn't arrived meanwhile.
        if (_timeline.value?.let { !it.window && it.inputs == inputs } != true) _timeline.value = Timeline(inputs, TimelineCache.WINDOW_DAYS, window, window = true)
        return window
    }

    /**
     * Builds the tiles, then the timeline as it first opens, each time [moments] or [rules] change,
     * dropping a build that a newer change overtakes. Runs until cancelled. A build that fails is
     * left for home, which builds for itself when it finds nothing ready.
     */
    suspend fun keepBuilt(
        moments: Flow<List<Moment>?>,
        rules: Flow<MilestoneRules>,
        today: () -> LocalDate,
        engine: () -> MilestoneEngine,
    ) {
        combine(moments.filterNotNull(), rules.distinctUntilChanged()) { list, milestones -> HomeInputs(list, today(), milestones) }
            .collectLatest { inputs ->
                try {
                    buildTiles(inputs, engine())
                    buildWindow(inputs, engine())
                    buildTimeline(inputs, engine(), HomeTimeline.HORIZON_DAYS)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Home builds for itself when nothing's ready.
                }
            }
    }
}
