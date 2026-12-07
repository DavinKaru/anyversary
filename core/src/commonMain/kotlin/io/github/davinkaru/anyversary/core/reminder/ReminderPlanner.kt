/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.reminder

import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.MilestoneSize
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.HeadsUpDefaults
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** What kind of notification this is. */
enum class NotificationKind {
    /** A Big milestone on its day. */
    CELEBRATION,

    /** A remembrance moment's milestone on its day: quiet, never celebratory. */
    REMEMBRANCE,

    /** A heads-up a day or a week before a Big milestone. */
    HEADS_UP,
}

/**
 * One notification to show the person.
 *
 * @property id stable across plans, so a platform can replace or skip what it already scheduled.
 * @property milestone the milestone this is about (for a heads-up, the one coming up).
 * @property deliverAt local date and time to show it, in the device's time zone.
 */
data class PlannedNotification(
    val id: String,
    val momentId: MomentId,
    val kind: NotificationKind,
    val milestone: Milestone,
    val deliverAt: LocalDateTime,
    val title: String,
    val body: String,
) {
    /**
     * Whether it arrives quietly: no sound, no interruption. Everything about a remembrance is
     * quiet, its heads-ups included.
     */
    val quiet: Boolean get() = kind == NotificationKind.REMEMBRANCE || milestone.moment.kind == MomentKind.REMEMBRANCE

    /** The stack it joins in the notification list. A remembrance's heads-up stays with remembrance. */
    val group: NotificationGroup
        get() = when {
            quiet -> NotificationGroup.REMEMBRANCE
            kind == NotificationKind.HEADS_UP -> NotificationGroup.HEADS_UPS
            else -> NotificationGroup.CELEBRATIONS
        }
}

/**
 * How notifications stack in the system's notification list: one stack per type, on both platforms
 * (iOS thread identifiers, Android notification groups).
 *
 * @property key the stable identifier the platforms group by.
 */
enum class NotificationGroup(val key: String) {
    CELEBRATIONS("celebrations"),
    HEADS_UPS("heads-ups"),
    REMEMBRANCE("remembrance"),
}

/**
 * Which milestones send a notification; the rest appear quietly on the timeline. Remembrance days
 * are always quiet and don't follow this: a remembrance notifies only on its Big milestones, gently.
 */
enum class NotifyLevel {
    /** The default: anniversaries, powers of ten from 100, and repeating numbers and sequences when they're on. */
    BIG,

    /** Every milestone. */
    EVERY,

    /** Anniversaries only. */
    ANNIVERSARIES,
    ;

    /** Whether [milestone] notifies at this level. */
    fun notifies(milestone: Milestone): Boolean = when {
        milestone.moment.kind == MomentKind.REMEMBRANCE -> milestone.size == MilestoneSize.BIG
        this == EVERY -> true
        this == ANNIVERSARIES -> milestone.counts.any { it.unit == CountingUnit.YEARS }
        else -> milestone.size == MilestoneSize.BIG
    }
}

/** The person's reminder settings. Heads-ups are set per moment ([Moment.headsUp]). */
data class ReminderSettings(
    /** When notifications arrive, every day. Default 9:00 am. */
    val deliveryTime: LocalTime = DEFAULT_DELIVERY_TIME,
    /** Which milestones notify. Big ones by default. */
    val notifyLevel: NotifyLevel = NotifyLevel.BIG,
    /** The heads-up new moments start with, by whose moment it is. */
    val headsUpDefaults: HeadsUpDefaults = HeadsUpDefaults(),
) {
    companion object {
        val DEFAULT_DELIVERY_TIME: LocalTime = LocalTime(9, 0)
    }
}

/**
 * Decides which notifications to show and when. Pure: the moments, the
 * engine (already built for the device's time zone), the settings and "now" are all passed in.
 *
 * - Which milestones notify is the person's [NotifyLevel]: Big ones by default.
 * - On the day: one notification per moment per day. Counts that land on the same day were already
 *   merged into one milestone by the engine, led by the biggest.
 * - Heads-ups: a day or a week before a Big milestone, at the same delivery time, per the moment's
 *   setting.
 */
object ReminderPlanner {
    /** iOS allows 64 pending notifications per app; stay safely under it. */
    const val WINDOW: Int = 60

    /** How far ahead to look for the window. A year covers every yearly anniversary. */
    const val HORIZON_DAYS: Int = 400

    /**
     * The next notifications after [now], earliest first, at most [limit]. Used for iOS, which
     * schedules them ahead of time.
     */
    fun upcoming(
        moments: List<Moment>,
        engine: MilestoneEngine,
        settings: ReminderSettings,
        now: LocalDateTime,
        limit: Int = WINDOW,
    ): List<PlannedNotification> {
        val from = now.date
        val to = from.plus(HORIZON_DAYS + HEADS_UP_WEEK, DateTimeUnit.DAY)
        return plan(moments, engine, settings, from, to)
            .filter { it.deliverAt > now }
            .take(limit)
    }

    /** Every notification to show on [date], in order. Used by Android's daily check. */
    fun dueOn(
        date: LocalDate,
        moments: List<Moment>,
        engine: MilestoneEngine,
        settings: ReminderSettings,
    ): List<PlannedNotification> =
        plan(moments, engine, settings, date, date.plus(HEADS_UP_WEEK, DateTimeUnit.DAY))
            .filter { it.deliverAt.date == date }

    /**
     * The next time the daily check should run: today at the delivery time if that is still after
     * [now], otherwise tomorrow at the delivery time.
     */
    fun nextDailyCheck(now: LocalDateTime, settings: ReminderSettings): LocalDateTime {
        val today = LocalDateTime(now.date, settings.deliveryTime)
        return if (today > now) today else LocalDateTime(now.date.plus(1, DateTimeUnit.DAY), settings.deliveryTime)
    }

    /**
     * Big milestones that arrived after [seenThrough] up to and including [today], oldest first:
     * celebrations (and remembrance days) waiting for the next app open. When nothing has been seen
     * yet, only today counts; and no more than [MAX_CATCH_UP_DAYS] are looked back over.
     */
    fun unseenCelebrations(
        moments: List<Moment>,
        engine: MilestoneEngine,
        seenThrough: LocalDate?,
        today: LocalDate,
        level: NotifyLevel = NotifyLevel.BIG,
    ): List<Milestone> {
        val earliest = today.minus(MAX_CATCH_UP_DAYS, DateTimeUnit.DAY)
        val from = when {
            seenThrough == null -> today
            seenThrough >= today -> return emptyList()
            else -> maxOf(seenThrough.plus(1, DateTimeUnit.DAY), earliest)
        }
        return moments
            .flatMap { moment -> engine.milestonesIn(moment, DateSpan(from, today)).filter { level.notifies(it) } }
            .sortedBy { it.date }
    }

    /** Missed celebrations older than this aren't brought back. */
    const val MAX_CATCH_UP_DAYS: Int = 30

    private const val HEADS_UP_WEEK = 7

    private fun plan(
        moments: List<Moment>,
        engine: MilestoneEngine,
        settings: ReminderSettings,
        from: LocalDate,
        to: LocalDate,
    ): List<PlannedNotification> {
        val planned = mutableListOf<Pair<Int, PlannedNotification>>()
        moments.forEachIndexed { order, moment ->
            engine.milestonesIn(moment, DateSpan(from, to))
                .filter { settings.notifyLevel.notifies(it) }
                .forEach { milestone ->
                    planned += order to onTheDay(moment, milestone, settings)
                    headsUp(moment, milestone, settings)?.let { planned += order to it }
                }
        }
        // Earliest first; on the same minute, the day's own milestones before heads-ups, then in
        // the order the person added their moments.
        return planned
            .sortedWith(compareBy({ it.second.deliverAt }, { it.second.kind == NotificationKind.HEADS_UP }, { it.first }))
            .map { it.second }
    }

    private fun onTheDay(moment: Moment, milestone: Milestone, settings: ReminderSettings): PlannedNotification {
        val remembrance = moment.kind == MomentKind.REMEMBRANCE
        val title = MomentWording.milestoneLine(moment, milestone)
        val body = when {
            remembrance -> "Thinking of ${MomentWording.rememberedName(moment)} today."
            else -> listOfNotNull(MomentWording.whenItHappened(moment)?.let { "$it." }, "Tap to celebrate.").joinToString(" ")
        }
        return PlannedNotification(
            id = "${moment.id.value}|${milestone.date}|day",
            momentId = moment.id,
            kind = if (remembrance) NotificationKind.REMEMBRANCE else NotificationKind.CELEBRATION,
            milestone = milestone,
            deliverAt = LocalDateTime(milestone.date, settings.deliveryTime),
            title = title,
            body = body,
        )
    }

    /**
     * "Tomorrow: six years married" / "In a week: Sam turns seven", with the moment's title and the
     * day as the body. A remembrance reads "Nana’s remembrance day is tomorrow" (or "is a week
     * away"), with the milestone and the day as the body.
     */
    private fun headsUp(moment: Moment, milestone: Milestone, settings: ReminderSettings): PlannedNotification? {
        val daysBefore = when (moment.headsUp) {
            HeadsUp.NONE -> return null
            HeadsUp.DAY_BEFORE -> 1
            HeadsUp.WEEK_BEFORE -> HEADS_UP_WEEK
        }
        val day = MomentWording.dayOfYear(milestone.date)
        val (title, body) = if (moment.kind == MomentKind.REMEMBRANCE) {
            val name = MomentWording.possessive(MomentWording.rememberedName(moment))
            val whenText = if (daysBefore == 1) "is tomorrow" else "is a week away"
            "$name remembrance day $whenText" to "${MomentWording.milestoneLine(moment, milestone)} · $day"
        } else {
            val lead = if (daysBefore == 1) "Tomorrow" else "In a week"
            "$lead: ${MomentWording.milestoneLineMidSentence(moment, milestone, spellSmallNumbers = true)}" to "${moment.title} · $day"
        }
        return PlannedNotification(
            id = "${moment.id.value}|${milestone.date}|before",
            momentId = moment.id,
            kind = NotificationKind.HEADS_UP,
            milestone = milestone,
            deliverAt = LocalDateTime(milestone.date.minus(daysBefore, DateTimeUnit.DAY), settings.deliveryTime),
            title = title,
            body = body,
        )
    }

    private data class DateSpan(
        override val start: LocalDate,
        override val endInclusive: LocalDate,
    ) : ClosedRange<LocalDate>
}
