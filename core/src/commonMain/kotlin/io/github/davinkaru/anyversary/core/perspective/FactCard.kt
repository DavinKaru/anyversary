/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.perspective

/**
 * The three families of perspective facts.
 *
 * A [SPOTLIGHT] or [CALENDAR] fact makes a strong first card, so a deck opens with one when it can.
 */
enum class FactType {
    /** A constant times the time elapsed: ISS orbits, tides, planets' laps of the Sun. */
    RATE,

    /** Real calendar occurrences counted between the moment and today: eclipses, Olympic Games. */
    CALENDAR,

    /** A hand-written fact that fits a particular span of time: starlight, cicadas, the Arctic tern. */
    SPOTLIGHT,
}

/** What a fact is about; it names the deck's title above the card. */
enum class FactTopic(val title: String) {
    SKY("The sky in perspective"),
    OUR_PLANET("Our planet in perspective"),
    CALENDAR("The calendar in perspective"),
    LIVING_WORLD("The living world in perspective"),
    PEOPLE("People in perspective"),
}

/** How a fact feels. Only [GENTLE] facts could ever suit a remembrance (none are shown for now). */
enum class FactTone { BRIGHT, GENTLE }

/** The units a fact is written in, from the phone's region. */
enum class MeasurementSystem { METRIC, IMPERIAL }

/**
 * Where a fact comes from: a familiar Wikipedia article.
 *
 * @property url the article, always `https://en.wikipedia.org/wiki/…`. The link reads "Learn more on
 *   Wikipedia" and opens in the browser.
 * @property topic what the article is about, for the link's accessible label ("Learn more about
 *   Vega on Wikipedia").
 */
data class FactSource(val url: String, val topic: String)

/**
 * One card in a moment's perspective deck.
 *
 * @property id the fact's id in `data/facts.json`.
 * @property text the fact, one sentence: "The International Space Station has circled Earth about
 *   15,500 times since then."
 * @property howWeKnow the back of the card: the constant or table behind the fact.
 */
data class FactCard(
    val id: String,
    val type: FactType,
    val topic: FactTopic,
    val tone: FactTone,
    val text: String,
    val howWeKnow: String,
    val source: FactSource,
)

/**
 * A moment's perspective deck: a strong opener first, then the rest. Shuffling moves on one card;
 * the deck loops forever, so [card] takes any position. Empty for a remembrance, a birthday without a
 * year, or a moment too recent for any fact.
 */
class FactDeck(val cards: List<FactCard>) {
    val size: Int get() = cards.size

    fun isEmpty(): Boolean = cards.isEmpty()

    /** The card at [position], counting shuffles from the opener; loops when the deck runs out. */
    fun card(position: Int): FactCard {
        check(cards.isNotEmpty()) { "The deck is empty." }
        return cards[position.mod(cards.size)]
    }
}
