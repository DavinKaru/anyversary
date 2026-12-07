/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.build

/**
 * A small JSON reader for build-time files we write ourselves (`art/motifs.json`). Returns maps,
 * lists, strings, doubles, booleans and null. The JDK has no JSON parser and the converter takes no
 * third-party libraries, so this is it.
 */
internal object MiniJson {
    fun parse(text: String): Any? = Reader(text).run {
        val value = readValue()
        skipSpace()
        require(pos == text.length) { "Unexpected text after the JSON value at $pos" }
        value
    }

    private class Reader(val text: String) {
        var pos = 0

        fun readValue(): Any? {
            skipSpace()
            require(pos < text.length) { "Unexpected end of JSON" }
            return when (val c = text[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> if (c == '-' || c.isDigit()) readNumber() else error("Unexpected '$c' at $pos")
            }
        }

        private fun readObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            pos++ // {
            skipSpace()
            if (text[pos] == '}') return map.also { pos++ }
            while (true) {
                skipSpace()
                val key = readString()
                skipSpace()
                expect(':')
                require(key !in map) { "Duplicate key \"$key\" at $pos" }
                map[key] = readValue()
                skipSpace()
                when (text[pos++]) {
                    ',' -> continue
                    '}' -> return map
                    else -> error("Expected ',' or '}' at ${pos - 1}")
                }
            }
        }

        private fun readArray(): List<Any?> {
            val list = ArrayList<Any?>()
            pos++ // [
            skipSpace()
            if (text[pos] == ']') return list.also { pos++ }
            while (true) {
                list += readValue()
                skipSpace()
                when (text[pos++]) {
                    ',' -> continue
                    ']' -> return list
                    else -> error("Expected ',' or ']' at ${pos - 1}")
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val out = StringBuilder()
            while (true) {
                val c = text[pos++]
                when (c) {
                    '"' -> return out.toString()
                    '\\' -> when (val e = text[pos++]) {
                        '"', '\\', '/' -> out.append(e)
                        'n' -> out.append('\n')
                        't' -> out.append('\t')
                        'r' -> out.append('\r')
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000C')
                        'u' -> out.append(text.substring(pos, pos + 4).toInt(16).toChar()).also { pos += 4 }
                        else -> error("Bad escape '\\$e' at $pos")
                    }
                    else -> out.append(c)
                }
            }
        }

        private fun readNumber(): Double {
            val start = pos
            while (pos < text.length && (text[pos].isDigit() || text[pos] in "+-.eE")) pos++
            return text.substring(start, pos).toDouble()
        }

        private fun literal(word: String, value: Any?): Any? {
            require(text.startsWith(word, pos)) { "Expected $word at $pos" }
            pos += word.length
            return value
        }

        private fun expect(c: Char) {
            require(text[pos] == c) { "Expected '$c' at $pos" }
            pos++
        }

        fun skipSpace() {
            while (pos < text.length && text[pos].isWhitespace()) pos++
        }
    }
}
