package app.box.typewriter.util

/** A tappable link or phone number inside a note. [uri] is ready for ACTION_VIEW. */
data class LinkSpan(val start: Int, val end: Int, val uri: String)

object LinkFinder {
    private const val DIGITS = "0-9\u06F0-\u06F9\u0660-\u0669"
    private val URL = Regex("(https?://[^\\s]+|www\\.[^\\s]+)", RegexOption.IGNORE_CASE)
    private val PHONE = Regex("(\\+?[$DIGITS][$DIGITS\\s\\-()]{6,}[$DIGITS])")
    private const val TRAIL = ".,;:!?)]}\u00BB\u061F\u060C\"'"

    private fun asciiDigits(s: String): String {
        val sb = StringBuilder()
        for (ch in s) {
            when {
                ch in '0'..'9' || ch == '+' -> sb.append(ch)
                ch in '\u06F0'..'\u06F9' -> sb.append('0' + (ch - '\u06F0'))
                ch in '\u0660'..'\u0669' -> sb.append('0' + (ch - '\u0660'))
            }
        }
        return sb.toString()
    }

    fun find(text: String): List<LinkSpan> {
        val out = ArrayList<LinkSpan>()
        for (m in URL.findAll(text)) {
            var end = m.range.last + 1
            while (end > m.range.first + 4 && text[end - 1] in TRAIL) end--
            val raw = text.substring(m.range.first, end)
            val uri = if (raw.startsWith("www.", ignoreCase = true)) "https://$raw" else raw
            out += LinkSpan(m.range.first, end, uri)
        }
        for (m in PHONE.findAll(text)) {
            val digits = asciiDigits(m.value)
            if (digits.length < 7) continue
            val overlaps = out.any { m.range.first < it.end && m.range.last + 1 > it.start }
            if (!overlaps) out += LinkSpan(m.range.first, m.range.last + 1, "tel:$digits")
        }
        return out.sortedBy { it.start }
    }
}
