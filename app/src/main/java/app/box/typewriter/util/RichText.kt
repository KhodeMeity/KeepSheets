package app.box.typewriter.util

import org.json.JSONArray
import org.json.JSONObject

/**
 * Formatting that lives next to the plain text instead of inside it, so the text column, plain-text
 * export and every older backup stay exactly as they were.
 *
 * - [InlineSpan]: colour / relative size / font of any substring.
 * - [HeaderMark]: whole lines that read as a Large (1) or Small (2) header.
 *
 * Both are character offsets into the note text and are re-mapped on every edit ([RichEdit.remap]).
 */
data class InlineSpan(
    val start: Int,
    val end: Int,
    /** ARGB, null = untouched. */
    val color: Int? = null,
    /** Multiplier of the line's font size, null = untouched. */
    val scale: Float? = null,
    /** [app.box.typewriter.ui.theme.SpanFonts] id ("L:CourierPrime", "P:Waw"), null = untouched. */
    val font: String? = null,
) {
    val isBlank get() = color == null && scale == null && font == null
}

/** A header block: the lines from [start] up to [end] (exclusive, never including the final '\n'). */
data class HeaderMark(val start: Int, val end: Int, val level: Int)

data class Rich(
    val spans: List<InlineSpan> = emptyList(),
    val headers: List<HeaderMark> = emptyList(),
) {
    val isEmpty get() = spans.isEmpty() && headers.isEmpty()

    companion object {
        val Empty = Rich()
    }
}

/** JSON <-> model. Missing / damaged data simply means "no formatting". */
object RichCodec {
    fun encodeSpans(spans: List<InlineSpan>): String? {
        if (spans.isEmpty()) return null
        val a = JSONArray()
        for (s in spans) {
            val o = JSONObject()
            o.put("s", s.start)
            o.put("e", s.end)
            if (s.color != null) o.put("c", s.color)
            if (s.scale != null) o.put("z", s.scale.toDouble())
            if (s.font != null) o.put("f", s.font)
            a.put(o)
        }
        return a.toString()
    }

    fun encodeHeaders(headers: List<HeaderMark>): String? {
        if (headers.isEmpty()) return null
        val a = JSONArray()
        for (h in headers) {
            val o = JSONObject()
            o.put("s", h.start)
            o.put("e", h.end)
            o.put("l", h.level)
            a.put(o)
        }
        return a.toString()
    }

    fun decode(spansJson: String?, headersJson: String?, text: String): Rich {
        val spans = ArrayList<InlineSpan>()
        if (!spansJson.isNullOrBlank()) runCatching {
            val a = JSONArray(spansJson)
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                spans += InlineSpan(
                    start = o.getInt("s"), end = o.getInt("e"),
                    color = if (o.has("c")) o.getInt("c") else null,
                    scale = if (o.has("z")) o.getDouble("z").toFloat() else null,
                    font = if (o.has("f")) o.getString("f") else null,
                )
            }
        }
        val headers = ArrayList<HeaderMark>()
        if (!headersJson.isNullOrBlank()) runCatching {
            val a = JSONArray(headersJson)
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                headers += HeaderMark(o.getInt("s"), o.getInt("e"), o.getInt("l"))
            }
        }
        return RichEdit.normalize(text, Rich(spans, headers))
    }
}

/** Editing operations on [Rich]; everything is pure and returns the same instance when nothing changed. */
object RichEdit {
    const val MIN_SCALE = 0.7f
    const val MAX_SCALE = 1.5f

    /** Size steps offered by the selection toolbar. */
    val SCALES = floatArrayOf(0.8f, 1f, 1.2f, 1.4f)

    /** Header sizes, as a multiple of the line font. */
    fun headerScale(level: Int) = if (level == 1) 1.3f else 1.15f

    // ---- keeping offsets valid while the text changes -------------------------------------------

    /** The one region of text that differs: [pos, pos+removed) became [pos, pos+inserted). */
    class Delta(val pos: Int, val removed: Int, val inserted: Int) {
        val shift get() = inserted - removed
        val none get() = removed == 0 && inserted == 0
    }

    fun diff(old: String, new: String): Delta {
        val max = minOf(old.length, new.length)
        var pre = 0
        while (pre < max && old[pre] == new[pre]) pre++
        var suf = 0
        while (suf < max - pre && old[old.length - 1 - suf] == new[new.length - 1 - suf]) suf++
        return Delta(pre, old.length - pre - suf, new.length - pre - suf)
    }

    private fun mapStart(p: Int, d: Delta): Int = when {
        p < d.pos -> p
        p == d.pos -> if (d.removed == 0) p + d.inserted else p
        p >= d.pos + d.removed -> p + d.shift
        else -> d.pos + d.inserted
    }

    private fun mapEnd(p: Int, d: Delta): Int = when {
        p <= d.pos -> p
        p >= d.pos + d.removed -> p + d.shift
        else -> d.pos
    }

    /**
     * Carries [rich] from [old] to [new]. Text typed inside a styled span takes the style, text typed at its
     * edge does not; a header grows when you type at the end of its line but not when you press Enter there.
     */
    fun remap(old: String, new: String, rich: Rich): Rich {
        if (rich.isEmpty || old == new) return rich
        val d = diff(old, new)
        if (d.none) return rich
        val spans = rich.spans.mapNotNull { s ->
            val a = mapStart(s.start, d)
            val b = mapEnd(s.end, d)
            if (b > a) s.copy(start = a, end = b) else null
        }
        val newlineFirst = d.inserted > 0 && new[d.pos] == '\n'
        val headers = rich.headers.mapNotNull { h ->
            val a = mapStart(h.start, d)
            val b = if (h.end == d.pos && d.removed == 0 && d.inserted > 0 && !newlineFirst) {
                h.end + d.inserted // typing at the end of a header line stays in the header
            } else {
                mapEnd(h.end, d)
            }
            if (b > a) h.copy(start = a, end = b) else null
        }
        return normalize(new, Rich(spans, headers))
    }

    /**
     * Carries [rich] through the hard-wrapping of the editor. Each break is either a space turned into a
     * newline (same length, nothing moves) or a newline pushed in ([at], skip = 0).
     */
    fun remapWrap(rich: Rich, newText: String, breaks: List<IntArray>): Rich {
        if (rich.isEmpty || breaks.isEmpty()) return rich
        val inserts = breaks.filter { it[1] == 0 }.map { it[0] }.sorted()
        if (inserts.isEmpty()) return normalize(newText, rich)
        fun shiftStart(p: Int) = p + inserts.count { it <= p }
        fun shiftEnd(p: Int) = p + inserts.count { it < p }
        return normalize(
            newText,
            Rich(
                rich.spans.map { it.copy(start = shiftStart(it.start), end = shiftEnd(it.end)) },
                rich.headers.map { it.copy(start = shiftStart(it.start), end = shiftEnd(it.end)) },
            ),
        )
    }

    /** Where offset [p] lands after the wrap breaks (selection edges: [asStart] pushes right at a break). */
    fun mapWrap(p: Int, breaks: List<IntArray>, asStart: Boolean): Int =
        p + breaks.count { it[1] == 0 && (if (asStart) it[0] <= p else it[0] < p) }

    // ---- housekeeping ---------------------------------------------------------------------------

    fun lineStart(text: String, off: Int): Int =
        if (off <= 0) 0 else text.lastIndexOf('\n', minOf(off, text.length) - 1) + 1

    fun lineEnd(text: String, off: Int): Int {
        val i = text.indexOf('\n', off.coerceIn(0, text.length))
        return if (i < 0) text.length else i
    }

    /** Clamps, sorts and merges; headers are snapped to whole lines and never overlap. */
    fun normalize(text: String, rich: Rich): Rich {
        if (rich.isEmpty) return rich
        val len = text.length
        val spans = rich.spans
            .map { it.copy(start = it.start.coerceIn(0, len), end = it.end.coerceIn(0, len)) }
            .filter { it.end > it.start && !it.isBlank }
            .sortedWith(compareBy({ it.start }, { it.end }))
        val merged = ArrayList<InlineSpan>(spans.size)
        for (s in spans) {
            val last = merged.lastOrNull()
            if (last != null && last.end == s.start && last.color == s.color && last.scale == s.scale && last.font == s.font) {
                merged[merged.lastIndex] = last.copy(end = s.end)
            } else {
                merged += s
            }
        }
        val headers = ArrayList<HeaderMark>()
        for (h in rich.headers.sortedBy { it.start }) {
            if (h.level != 1 && h.level != 2) continue
            val s = lineStart(text, h.start.coerceIn(0, len))
            var e = h.end.coerceIn(0, len)
            while (e > s && text[e - 1] == '\n') e--
            if (e <= s) continue
            e = lineEnd(text, e - 1)
            if (text.substring(s, e).isBlank()) continue
            val prev = headers.lastOrNull()
            if (prev != null && s < prev.end) {
                if (prev.level == h.level) headers[headers.lastIndex] = prev.copy(end = maxOf(prev.end, e))
                continue
            }
            headers += HeaderMark(s, e, h.level)
        }
        val out = Rich(merged, headers)
        return if (out == rich) rich else out
    }

    // ---- inline spans ---------------------------------------------------------------------------

    private enum class Attr { Color, Scale, Font }

    private fun InlineSpan.without(a: Attr) = when (a) {
        Attr.Color -> copy(color = null)
        Attr.Scale -> copy(scale = null)
        Attr.Font -> copy(font = null)
    }

    /** Removes [a] from [from, to) (splitting spans that stick out), then adds [add] if given. */
    private fun setAttr(spans: List<InlineSpan>, from: Int, to: Int, a: Attr, add: InlineSpan?): List<InlineSpan> {
        val out = ArrayList<InlineSpan>(spans.size + 3)
        for (s in spans) {
            if (s.end <= from || s.start >= to) {
                out += s
                continue
            }
            if (s.start < from) out += s.copy(end = from)
            if (s.end > to) out += s.copy(start = to)
            val mid = s.copy(start = maxOf(s.start, from), end = minOf(s.end, to)).without(a)
            if (!mid.isBlank) out += mid
        }
        if (add != null) out += add
        return out
    }

    fun setColor(text: String, rich: Rich, from: Int, to: Int, color: Int?): Rich {
        if (to <= from) return rich
        val add = color?.let { InlineSpan(from, to, color = it) }
        return normalize(text, rich.copy(spans = setAttr(rich.spans, from, to, Attr.Color, add)))
    }

    /** [scale] null or 1f = back to the normal size. */
    fun setScale(text: String, rich: Rich, from: Int, to: Int, scale: Float?): Rich {
        if (to <= from) return rich
        val v = scale?.takeIf { kotlin.math.abs(it - 1f) > 0.01f }?.coerceIn(MIN_SCALE, MAX_SCALE)
        val add = v?.let { InlineSpan(from, to, scale = it) }
        return normalize(text, rich.copy(spans = setAttr(rich.spans, from, to, Attr.Scale, add)))
    }

    fun setFont(text: String, rich: Rich, from: Int, to: Int, font: String?): Rich {
        if (to <= from) return rich
        val add = font?.let { InlineSpan(from, to, font = it) }
        return normalize(text, rich.copy(spans = setAttr(rich.spans, from, to, Attr.Font, add)))
    }

    /** Drops colour, size and font from [from, to). */
    fun clearSpans(text: String, rich: Rich, from: Int, to: Int): Rich {
        var spans = rich.spans
        for (a in Attr.entries) spans = setAttr(spans, from, to, a, null)
        return normalize(text, rich.copy(spans = spans))
    }

    /** What the selection currently looks like (null where it is mixed or untouched). */
    fun colorAt(rich: Rich, from: Int, to: Int): Int? = uniform(rich, from, to) { it.color }
    fun scaleAt(rich: Rich, from: Int, to: Int): Float? = uniform(rich, from, to) { it.scale }
    fun fontAt(rich: Rich, from: Int, to: Int): String? = uniform(rich, from, to) { it.font }

    private fun <T> uniform(rich: Rich, from: Int, to: Int, pick: (InlineSpan) -> T?): T? {
        if (to <= from) return null
        val hits = rich.spans.filter { it.start < to && it.end > from && pick(it) != null }
        if (hits.isEmpty()) return null
        val v = pick(hits[0])
        val covered = hits.filter { pick(it) == v }.sumOf { minOf(it.end, to) - maxOf(it.start, from) }
        return if (hits.all { pick(it) == v } && covered >= to - from) v else null
    }

    // ---- headers --------------------------------------------------------------------------------

    /** Whole-line range touched by a selection, without blank lines at either end; null if all blank. */
    private fun lineRange(text: String, from: Int, to: Int): IntArray? {
        if (text.isEmpty()) return null
        var s = lineStart(text, from.coerceIn(0, text.length))
        var e = lineEnd(text, (if (to > from) to - 1 else to).coerceIn(0, text.length))
        while (s < e && text.substring(s, lineEnd(text, s)).isBlank()) s = minOf(lineEnd(text, s) + 1, e)
        while (e > s && text.substring(lineStart(text, e), e).isBlank()) e = maxOf(lineStart(text, e) - 1, s)
        if (e <= s || text.substring(s, e).isBlank()) return null
        return intArrayOf(s, e)
    }

    private fun without(headers: List<HeaderMark>, s: Int, e: Int) = headers.filter { it.end <= s || it.start >= e }

    /** Makes the lines under the selection one header of [level]; doing it again on the same lines undoes it. */
    fun setHeader(text: String, rich: Rich, from: Int, to: Int, level: Int): Rich {
        val r = lineRange(text, from, to) ?: return rich
        val same = rich.headers.any { it.start == r[0] && it.end == r[1] && it.level == level }
        val rest = without(rich.headers, r[0], r[1])
        val out = if (same) rest else rest + HeaderMark(r[0], r[1], level)
        return normalize(text, rich.copy(headers = out))
    }

    /**
     * "Parent + children": the first selected line becomes the Large header, the lines below it in the
     * selection one Small header nested under it. A single selected line just becomes a Large header.
     */
    fun setSection(text: String, rich: Rich, from: Int, to: Int): Rich {
        val r = lineRange(text, from, to) ?: return rich
        val parentEnd = lineEnd(text, r[0])
        var childStart = parentEnd + 1
        while (childStart < r[1] && text.substring(childStart, lineEnd(text, childStart)).isBlank()) {
            childStart = lineEnd(text, childStart) + 1
        }
        val marks = ArrayList<HeaderMark>()
        marks += HeaderMark(r[0], parentEnd, 1)
        if (childStart < r[1]) marks += HeaderMark(childStart, r[1], 2)
        return normalize(text, rich.copy(headers = without(rich.headers, r[0], r[1]) + marks))
    }

    fun clearHeader(text: String, rich: Rich, from: Int, to: Int): Rich {
        val r = lineRange(text, from, to) ?: return rich
        return normalize(text, rich.copy(headers = without(rich.headers, r[0], r[1])))
    }

    /** Level (1 / 2) of the header block that contains [off], 0 if none. */
    fun headerLevelAt(rich: Rich, off: Int): Int =
        rich.headers.firstOrNull { off >= it.start && off <= it.end }?.level ?: 0
}

/** One header block with the lines it spans and the lines of the section it owns (for collapsing / jumping). */
class OutlineNode(
    val mark: HeaderMark,
    val title: String,
    val firstLine: Int,
    val lastLine: Int,
    /** First line index that is no longer part of this header's section. */
    val sectionEndLine: Int,
    /** 1 for a Large header, 2 for a Small one; a Small header under a Large one is nested (depth 1). */
    val depth: Int,
)

object Outline {
    fun build(lines: List<String>, starts: IntArray, headers: List<HeaderMark>): List<OutlineNode> {
        if (headers.isEmpty()) return emptyList()
        fun lineOf(off: Int): Int {
            var lo = 0
            var hi = starts.lastIndex
            while (lo < hi) {
                val mid = (lo + hi + 1) / 2
                if (starts[mid] <= off) lo = mid else hi = mid - 1
            }
            return lo
        }
        val raw = headers.sortedBy { it.start }.map { h ->
            val first = lineOf(h.start)
            val last = lineOf(maxOf(h.start, h.end - 1))
            val title = (first..last).map { lines[it] }.firstOrNull { it.isNotBlank() }?.trim() ?: ""
            Triple(h, title, first to last)
        }
        val out = ArrayList<OutlineNode>(raw.size)
        var seenLarge = false
        for ((i, t) in raw.withIndex()) {
            val h = t.first
            var end = lines.size
            for (j in i + 1 until raw.size) {
                if (raw[j].first.level <= h.level) {
                    end = raw[j].third.first
                    break
                }
            }
            if (h.level == 1) seenLarge = true
            out += OutlineNode(h, t.second, t.third.first, t.third.second, end, if (h.level == 2 && seenLarge) 1 else 0)
        }
        return out
    }

    /** Line indices hidden by the collapsed headers (keyed by header start offset). */
    fun hiddenLines(nodes: List<OutlineNode>, collapsed: Set<Int>, lineCount: Int): BooleanArray {
        val hidden = BooleanArray(lineCount)
        for (n in nodes) {
            if (n.mark.start !in collapsed) continue
            for (i in (n.lastLine + 1) until minOf(n.sectionEndLine, lineCount)) hidden[i] = true
        }
        return hidden
    }
}
