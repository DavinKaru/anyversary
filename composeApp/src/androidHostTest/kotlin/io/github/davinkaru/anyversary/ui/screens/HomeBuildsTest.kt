/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.core.home.HomeTimeline
import io.github.davinkaru.anyversary.core.milestone.DefaultMilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class HomeBuildsTest {
    private val today = LocalDate(2026, 12, 20)
    private val engine = DefaultMilestoneEngine(TimeZone.UTC)

    private fun moment(id: String, colour: MomentColour = MomentColour.AMBER) = Moment(
        id = MomentId(id),
        title = "Learning $id",
        phrase = "learning $id",
        date = LocalDate(2020, 3, 11),
        kind = MomentKind.STARTED,
        owner = Owner.Mine,
        colour = colour,
        headsUp = HeadsUp.NONE,
    )

    @Test
    fun theLastBuildIsReusedForTheSameInputs() = runBlocking {
        val builds = HomeBuilds()
        val inputs = HomeInputs(listOf(moment("piano")), today, MilestoneRules())
        assertNull(builds.tilesFor(inputs))
        val tiles = builds.buildTiles(inputs, engine)
        assertSame(tiles, builds.tilesFor(inputs))
        assertSame(tiles, builds.buildTiles(inputs, engine))
        // Other inputs aren't given tiles built for different moments.
        assertNull(builds.tilesFor(inputs.copy(moments = listOf(moment("piano", MomentColour.SAGE)))))
        val timeline = builds.buildTimeline(inputs, engine, HomeTimeline.HORIZON_DAYS)
        assertSame(timeline, builds.timelineFor(inputs, HomeTimeline.HORIZON_DAYS))
        assertNull(builds.timelineFor(inputs, HomeTimeline.HORIZON_DAYS * 2))
    }

    @Test
    fun theWindowShowsUntilTheWholeTimelineArrives() = runBlocking {
        val builds = HomeBuilds()
        val inputs = HomeInputs(listOf(moment("piano"), moment("pottery")), today, MilestoneRules())
        val window = builds.buildWindow(inputs, engine)
        assertSame(window, builds.windowFor(inputs))
        // A window is never taken for the whole timeline.
        assertNull(builds.timelineFor(inputs, HomeTimeline.HORIZON_DAYS))
        val whole = builds.buildTimeline(inputs, engine, HomeTimeline.HORIZON_DAYS)
        assertSame(whole, builds.timelineFor(inputs, HomeTimeline.HORIZON_DAYS))
        assertNull(builds.windowFor(inputs))
        // Once the whole timeline is there, there's no window to build.
        assertNull(builds.buildWindow(inputs, engine))
        assertEquals(HomeTimeline.build(inputs.moments, engine, today), whole)
    }

    @Test
    fun keepBuiltBuildsAheadForEveryChange() = runBlocking {
        val builds = HomeBuilds()
        val moments = MutableStateFlow<List<Moment>?>(null)
        val rules = MutableStateFlow(MilestoneRules())
        val job = launch { builds.keepBuilt(moments, rules, today = { today }, engine = { engine }) }
        suspend fun builtFor(list: List<Moment>, rules: MilestoneRules) = withTimeout(10_000) {
            val inputs = HomeInputs(list, today, rules)
            while (builds.tilesFor(inputs) == null || builds.timelineFor(inputs, HomeTimeline.HORIZON_DAYS) == null) yield()
            builds.tilesFor(inputs)!!
        }

        val before = listOf(moment("piano"), moment("pottery"))
        moments.value = before
        assertEquals(before, builtFor(before, rules.value).map { it.moment }.sortedBy { it.id.value })

        // As after an edit made on a moment's card: built again before home comes back.
        val after = listOf(moment("piano", MomentColour.SAGE), moment("pottery"))
        moments.value = after
        assertEquals(MomentColour.SAGE, builtFor(after, rules.value).first { it.moment.id.value == "piano" }.moment.colour)

        // And after a change to the milestone settings.
        rules.value = MilestoneRules().withMonths(true)
        builtFor(after, rules.value)
        job.cancel()
    }
}
