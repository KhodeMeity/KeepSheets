package app.box.typewriter.util

import app.box.typewriter.data.ListMarker

/** Result of a text transformation: the new text and where the caret goes. */
class TextEdit(val text: String, val caret: Int)

/**
 * Auto-list: pressing Enter on a line that starts with a marker (dot, square, arrow or "1." / "1)")
 * continues the marker; pressing Enter on a line that holds nothing but the marker ends the list.
 */
object AutoList {
    private val MARK = Regex("^([ \\t]*)([\\u2022\\u25AA\\u2192]|\\p{Nd}+[.)]) ")

    /** Marker (with trailing space) a line starts with, or null. */
    private fun markerOf(line: String): MatchResult? = MARK.find(line)

    /**
     * [text] is the page right after a '\n' was typed at [caret] - 1. Returns the adjusted page, or null
     * when the previous line is not a list item and the Enter should stay as typed.
     */
    fun onEnter(text: String, caret: Int): TextEdit? {
        if (caret < 1 || caret > text.length || text[caret - 1] != '\n') return null
        val prevStart = text.lastIndexOf('\n', caret - 2) + 1
        val prev = text.substring(prevStart, caret - 1)
        val m = markerOf(prev) ?: return null
        val item = prev.substring(m.range.last + 1)
        val atLineEnd = caret >= text.length || text[caret] == '\n'
        if (item.isBlank() && atLineEnd) {
            // empty item: the marker goes away and so does the Enter - the list ends cleanly
            return TextEdit(text.substring(0, prevStart) + text.substring(caret), prevStart)
        }
        val next = m.groupValues[1] + nextMarker(m.groupValues[2]) + " "
        return TextEdit(text.substring(0, caret) + next + text.substring(caret), caret + next.length)
    }

    /** "3." -> "4." (same digits and bracket style), symbols repeat. */
    private fun nextMarker(marker: String): String {
        val last = marker.last()
        if (last != '.' && last != ')') return marker
        val digits = marker.dropLast(1)
        val zero = digits[0] - Character.digit(digits[0], 10)
        var n = 0L
        for (ch in digits) n = n * 10 + Character.digit(ch, 10)
        val sb = StringBuilder()
        for (ch in (n + 1).toString()) sb.append(zero + (ch - '0'))
        return sb.append(last).toString()
    }

    /** Puts [marker] at the start of the caret's line, replacing another marker if the line has one. */
    fun setMarker(text: String, caret: Int, marker: ListMarker): TextEdit {
        val c = caret.coerceIn(0, text.length)
        val ls = RichEdit.lineStart(text, c)
        val le = RichEdit.lineEnd(text, c)
        val line = text.substring(ls, le)
        val m = markerOf(line)
        val indent = m?.groupValues?.get(1) ?: ""
        val body = if (m != null) line.substring(m.range.last + 1) else line
        val head = indent + marker.glyph + " "
        val out = text.substring(0, ls) + head + body + text.substring(le)
        val shift = head.length - (if (m != null) m.range.last + 1 else 0)
        return TextEdit(out, (c + shift).coerceAtLeast(ls + head.length))
    }

    fun hasMarker(line: String) = markerOf(line) != null
}

/** Quick selection growth: word -> sentence -> line -> paragraph -> next paragraph -> everything. */
object SelectionExpand {
    private fun isWordChar(ch: Char) = ch.isLetterOrDigit() || ch == '\u200c'
    private fun isTerminator(ch: Char) = ch == '.' || ch == '!' || ch == '?' || ch == '\u061F' || ch == '\u2026' || ch == '\u06D4'

    private fun blankLine(text: String, ls: Int) = text.substring(ls, RichEdit.lineEnd(text, ls)).isBlank()

    private fun word(text: String, s: Int, e: Int): IntArray? {
        var a = s.coerceIn(0, text.length)
        var b = e.coerceIn(0, text.length)
        while (a > 0 && isWordChar(text[a - 1])) a--
        while (b < text.length && isWordChar(text[b])) b++
        return if (b > a) intArrayOf(a, b) else null
    }

    private fun sentence(text: String, s: Int, e: Int): IntArray {
        var a = s.coerceIn(0, text.length)
        while (a > 0 && !isTerminator(text[a - 1]) && !(a >= 2 && text[a - 1] == '\n' && text[a - 2] == '\n')) a--
        while (a < s && (text[a] == ' ' || text[a] == '\n')) a++
        var b = e.coerceIn(0, text.length)
        while (b < text.length && !isTerminator(text[b]) && !(text[b] == '\n' && b + 1 < text.length && text[b + 1] == '\n')) b++
        while (b < text.length && isTerminator(text[b])) b++
        return intArrayOf(a, b)
    }

    private fun line(text: String, s: Int, e: Int) = intArrayOf(
        RichEdit.lineStart(text, s.coerceIn(0, text.length)),
        RichEdit.lineEnd(text, e.coerceIn(0, text.length)),
    )

    /** Run of non-blank lines around the range. */
    private fun paragraph(text: String, s: Int, e: Int): IntArray {
        var a = RichEdit.lineStart(text, s.coerceIn(0, text.length))
        while (a > 0) {
            val prev = RichEdit.lineStart(text, a - 1)
            if (blankLine(text, prev)) break
            a = prev
        }
        var b = RichEdit.lineEnd(text, e.coerceIn(0, text.length))
        while (b < text.length) {
            val nextStart = b + 1
            if (nextStart >= text.length || blankLine(text, nextStart)) break
            b = RichEdit.lineEnd(text, nextStart)
        }
        return intArrayOf(a, b)
    }

    /** One step up from the current selection. */
    fun grow(text: String, s0: Int, e0: Int): IntArray {
        val s = minOf(s0, e0)
        val e = maxOf(s0, e0)
        val candidates = ArrayList<IntArray>(4)
        word(text, s, e)?.let { candidates += it }
        candidates += sentence(text, s, e)
        candidates += line(text, s, e)
        candidates += paragraph(text, s, e)
        for (c in candidates) {
            if (c[0] <= s && c[1] >= e && (c[0] < s || c[1] > e)) return c
        }
        val more = nextBlock(text, s, e)
        return if (more[1] > e) more else intArrayOf(0, text.length)
    }

    /** Adds the next paragraph (skipping blank lines) below the selection. */
    fun nextBlock(text: String, s0: Int, e0: Int): IntArray {
        val s = minOf(s0, e0)
        val e = maxOf(s0, e0)
        var ls = RichEdit.lineEnd(text, e.coerceIn(0, text.length)) + 1
        while (ls < text.length && blankLine(text, ls)) ls = RichEdit.lineEnd(text, ls) + 1
        if (ls >= text.length) return intArrayOf(s, e)
        val p = paragraph(text, ls, ls)
        return intArrayOf(s, maxOf(e, p[1]))
    }

    /** Word boundaries used while dragging a selection edge, so the edge jumps word by word. */
    fun snapStart(text: String, off: Int): Int {
        var a = off.coerceIn(0, text.length)
        while (a > 0 && isWordChar(text[a - 1])) a--
        return a
    }

    fun snapEnd(text: String, off: Int): Int {
        var b = off.coerceIn(0, text.length)
        while (b < text.length && isWordChar(text[b])) b++
        return b
    }
}
