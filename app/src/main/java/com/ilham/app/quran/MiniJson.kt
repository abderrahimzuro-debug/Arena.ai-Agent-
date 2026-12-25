package com.ilham.app.quran

/**
 * Minimal, dependency-free JSON reader (objects, arrays, strings, numbers, booleans, null).
 * Used so the Quran text can be parsed identically in the app and in JVM unit tests.
 */
internal object MiniJson {
    fun parse(text: String): Any? {
        val parser = Parser(text)
        val value = parser.readValue()
        parser.skipWhitespace()
        require(parser.atEnd()) { "Unexpected trailing JSON content" }
        return value
    }

    private class Parser(private val s: String) {
        private var i = 0

        fun atEnd(): Boolean = i >= s.length

        fun skipWhitespace() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        fun readValue(): Any? {
            skipWhitespace()
            require(i < s.length) { "Unexpected end of JSON" }
            return when (s[i]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> readNumber()
            }
        }

        private fun literal(word: String, value: Any?): Any? {
            require(s.startsWith(word, i)) { "Invalid literal at $i" }
            i += word.length
            return value
        }

        private fun readObject(): Map<String, Any?> {
            expect('{')
            val result = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                i++
                return result
            }
            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                result[key] = readValue()
                skipWhitespace()
                when (next()) {
                    ',' -> continue
                    '}' -> return result
                    else -> error("Expected ',' or '}' at ${i - 1}")
                }
            }
        }

        private fun readArray(): List<Any?> {
            expect('[')
            val result = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                i++
                return result
            }
            while (true) {
                result.add(readValue())
                skipWhitespace()
                when (next()) {
                    ',' -> continue
                    ']' -> return result
                    else -> error("Expected ',' or ']' at ${i - 1}")
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val out = StringBuilder()
            while (true) {
                val c = next()
                when (c) {
                    '"' -> return out.toString()
                    '\\' -> when (val e = next()) {
                        '"', '\\', '/' -> out.append(e)
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000C')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        'u' -> {
                            require(i + 4 <= s.length) { "Truncated unicode escape" }
                            out.append(s.substring(i, i + 4).toInt(16).toChar())
                            i += 4
                        }
                        else -> error("Invalid escape \\$e at ${i - 1}")
                    }
                    else -> out.append(c)
                }
            }
        }

        private fun readNumber(): Number {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            require(i > start) { "Invalid JSON value at $start" }
            val token = s.substring(start, i)
            return if (token.any { it == '.' || it == 'e' || it == 'E' }) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }

        private fun peek(): Char {
            require(i < s.length) { "Unexpected end of JSON" }
            return s[i]
        }

        private fun next(): Char {
            val c = peek()
            i++
            return c
        }

        private fun expect(c: Char) {
            require(next() == c) { "Expected '$c' at ${i - 1}" }
        }
    }
}
