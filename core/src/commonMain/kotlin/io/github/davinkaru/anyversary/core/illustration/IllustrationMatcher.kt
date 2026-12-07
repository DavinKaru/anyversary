/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.illustration

import io.github.davinkaru.anyversary.core.moment.MomentKind

/**
 * Suggests illustrations from what the person typed.
 *
 * 1. The words are normalised: lower case, possessives and punctuation dropped, filler words
 *    ("the", "my", "our") removed, and each word simply stemmed ("running" → "run").
 * 2. Each illustration scores its phrases found in the text (strongest), then its tags: the first
 *    three are keywords, the rest synonyms. A tag word that belongs to one of the illustration's
 *    phrases only counts as part of that phrase, so "first" alone doesn't suggest "first steps".
 * 3. An exclusion found in the text rules the illustration out entirely ("hot dog" is never the dog).
 * 4. The score is multiplied when the illustration leans towards the moment's kind.
 * 5. Ties go to the more specific: the stronger matching tag, fewer leanings, the kind's own
 *    default, fewer tags, then catalogue order.
 * 6. Below [THRESHOLD] the kind's default comes first. Remembrance only ever gets quiet illustrations.
 */
class IllustrationMatcher(private val catalog: List<Illustration> = IllustrationCatalog.all) {

    private class Prepared(
        val illustration: Illustration,
        val order: Int,
        val phrases: List<List<String>>,
        val exclusions: List<List<String>>,
        /** Stemmed tag → its strongest (earliest) position. */
        val tags: Map<String, Int>,
        /** Stems that are part of one of this illustration's phrases. */
        val phraseWords: Set<String>,
    )

    private val prepared = catalog.mapIndexed { order, illustration ->
        val phrases = illustration.phrases.map(::words).filter { it.isNotEmpty() }
        val tags = LinkedHashMap<String, Int>()
        illustration.tags.forEachIndexed { position, tag -> words(tag).forEach { if (it !in tags) tags[it] = position } }
        Prepared(
            illustration = illustration,
            order = order,
            phrases = phrases,
            exclusions = illustration.exclusions.map(::words).filter { it.isNotEmpty() },
            tags = tags,
            phraseWords = phrases.flatten().toSet(),
        )
    }

    /** The best illustration for a moment of [kind] described by [text]. */
    fun best(kind: MomentKind, text: String): Illustration = suggest(kind, text, limit = 1).first()

    /**
     * Up to [limit] suggestions, best first. The kind's default leads when nothing matches well
     * enough, and the list is filled out with illustrations that suit the kind.
     */
    fun suggest(kind: MomentKind, text: String, limit: Int = SUGGESTIONS): List<Illustration> {
        val default = IllustrationCatalog.defaultFor(kind)
        var typed = words(text)
        if (kind == MomentKind.STARTED) typed = typed.filter { it !in STARTED_ECHO } // "I started …" says nothing.
        // Only quiet illustrations for a remembrance; never one the words rule out ("hot dog").
        val allowed = prepared.filter { p ->
            (kind != MomentKind.REMEMBRANCE || p.illustration.use == IllustrationUse.QUIET) &&
                p.exclusions.none { typed.containsRun(it) }
        }

        val scored = allowed.mapNotNull { p -> score(p, typed, kind)?.let { p to it } }
            .sortedWith(
                compareByDescending<Pair<Prepared, Double>> { it.second }
                    .thenBy { (p, _) -> typed.mapNotNull { p.tags[it] }.minOrNull() ?: Int.MAX_VALUE }
                    .thenBy { (p, _) -> p.illustration.leans.size }
                    .thenBy { (p, _) -> if (p.illustration.id == default.id) 0 else 1 }
                    .thenBy { (p, _) -> p.illustration.tags.size }
                    .thenBy { (p, _) -> p.order },
            )

        val result = LinkedHashSet<Illustration>()
        val confident = scored.firstOrNull()?.let { it.second >= THRESHOLD } ?: false
        if (!confident) result += default
        scored.forEach { result += it.first.illustration }
        result += default
        // Fill out with what suits this kind: first those leaning most towards it, then the rest.
        allowed.filter { it.illustration.leans.firstOrNull() == kind }.forEach { result += it.illustration }
        allowed.filter { kind in it.illustration.leans }.forEach { result += it.illustration }
        allowed.forEach { result += it.illustration }
        return result.take(limit)
    }

    /**
     * The picker's search: every illustration the words match, best first, never filled out with
     * defaults the way [suggest] is. The start of a name matches too, so "grad" finds the
     * graduation cap while it's being typed. Only quiet illustrations for a remembrance. Empty when
     * nothing is typed.
     */
    fun search(kind: MomentKind, text: String): List<Illustration> {
        val typed = words(text)
        val query = text.trim().lowercase()
        if (typed.isEmpty() && query.length < MIN_NAME_SEARCH) return emptyList()
        val allowed = prepared.filter { p ->
            (kind != MomentKind.REMEMBRANCE || p.illustration.use == IllustrationUse.QUIET) &&
                p.exclusions.none { typed.containsRun(it) }
        }
        val result = LinkedHashSet<Illustration>()
        allowed.mapNotNull { p -> score(p, typed, kind)?.let { p to it } }
            .sortedWith(compareByDescending<Pair<Prepared, Double>> { it.second }.thenBy { it.first.order })
            .forEach { result += it.first.illustration }
        if (query.length >= MIN_NAME_SEARCH) {
            allowed.filter { p -> p.illustration.name.lowercase().split(' ', '-').any { it.startsWith(query) } }
                .forEach { result += it.illustration }
        }
        return result.toList()
    }

    /** The score, or null when the illustration doesn't match or is ruled out. */
    private fun score(p: Prepared, typed: List<String>, kind: MomentKind): Double? {
        if (typed.isEmpty()) return null
        val matchedPhrases = p.phrases.filter { typed.containsRun(it) }
        var score = PHRASE * matchedPhrases.size
        for ((word, position) in p.tags) {
            if (word !in typed || word in p.phraseWords) continue
            score += if (position < KEYWORD_POSITIONS) KEYWORD else SYNONYM
        }
        if (score <= 0.0) return null
        val lean = p.illustration.leans.indexOf(kind)
        return score * when (lean) {
            -1 -> 1.0
            0 -> LEAN_FIRST
            else -> LEAN_OTHER
        }
    }

    private fun List<String>.containsRun(run: List<String>): Boolean =
        run.isNotEmpty() && (0..size - run.size).any { start -> run.indices.all { this[start + it] == run[it] } }

    companion object {
        /** How many suggestions the picker shows ("Suggested for this moment"). */
        const val SUGGESTIONS = 5

        /** The fewest letters a search needs before it matches the start of names. */
        const val MIN_NAME_SEARCH = 3

        /** Below this, the kind's default is suggested first: at least a synonym on a leaning illustration. */
        const val THRESHOLD = 1.5

        const val PHRASE = 3.0
        const val KEYWORD = 2.0
        const val SYNONYM = 1.0

        /** The first tags are the strongest. */
        const val KEYWORD_POSITIONS = 3

        const val LEAN_FIRST = 1.5
        const val LEAN_OTHER = 1.25

        private val STARTED_ECHO = setOf("start", "began", "begin")

        private val FILLER = setOf(
            "a", "an", "the", "to", "of", "in", "on", "at", "for", "and", "or", "my", "our", "your", "his", "her",
            "their", "its", "i", "we", "you", "me", "us", "up", "from", "with", "by", "this", "that", "is", "was",
            "be", "it", "into", "onto", "day",
        )

        /** Lower case, possessives and punctuation dropped, filler removed, each word stemmed. */
        fun words(text: String): List<String> =
            text.lowercase()
                .replace('’', '\'')
                .replace(Regex("'s\\b"), "")
                .replace(Regex("[^a-z0-9]+"), " ")
                .split(' ')
                .filter { it.isNotEmpty() && it !in FILLER }
                .map(::stem)

        /** A deliberately simple stemmer: "running" → "run", "moved" → "mov", "keys" → "key". */
        fun stem(word: String): String {
            var w = word
            for (suffix in listOf("ing", "ed", "es", "s")) {
                if (w.length > suffix.length + 2 && w.endsWith(suffix) && !(suffix == "s" && w.endsWith("ss"))) {
                    w = w.dropLast(suffix.length)
                    break
                }
            }
            if (w.length > 3 && w.endsWith('e')) w = w.dropLast(1)
            if (w.length > 3 && w[w.length - 1] == w[w.length - 2] && w.last() !in "aeiouls") w = w.dropLast(1)
            return w
        }
    }
}
