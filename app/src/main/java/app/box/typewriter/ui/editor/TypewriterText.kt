package app.box.typewriter.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import app.box.typewriter.util.HeaderMark
import app.box.typewriter.util.InlineSpan
import app.box.typewriter.util.Rich
import app.box.typewriter.util.RichEdit

/** Styles for the two scripts. Persian gets zero letter-spacing: tracking would break Arabic joining. */
data class LineStyles(val latin: TextStyle, val persian: TextStyle) {
    fun forRtl(rtl: Boolean) = if (rtl) persian else latin
}

/**
 * Applies the formatting of a page ([Rich]) to its lines: headers become larger and bold, spans carry their
 * colour / size / font. [fonts] resolves a span font id to a family + weight (null = keep the line font).
 */
class RichStyler(
    val rich: Rich,
    private val fonts: (String?) -> Pair<FontFamily, FontWeight>?,
) {
    fun headerAt(lineStart: Int): HeaderMark? {
        if (rich.headers.isEmpty()) return null
        return rich.headers.firstOrNull { lineStart >= it.start && lineStart <= it.end }
    }

    /** The line that starts at offset [lineStart] of the page, styled. */
    fun annotate(line: String, lineStart: Int, base: TextStyle): AnnotatedString {
        if (line.isEmpty()) return AnnotatedString(line)
        val lineEnd = lineStart + line.length
        val header = headerAt(lineStart)
        val spans = if (rich.spans.isEmpty()) emptyList<InlineSpan>() else rich.spans.filter { it.start < lineEnd && it.end > lineStart }
        if (header == null && spans.isEmpty()) return AnnotatedString(line)
        val hScale = if (header != null) RichEdit.headerScale(header.level) else 1f
        return buildAnnotatedString {
            append(line)
            if (header != null) {
                addStyle(SpanStyle(fontSize = base.fontSize * hScale, fontWeight = FontWeight.Bold), 0, line.length)
            }
            for (sp in spans) {
                val a = maxOf(sp.start, lineStart) - lineStart
                val b = minOf(sp.end, lineEnd) - lineStart
                if (b <= a) continue
                var st = SpanStyle(
                    color = if (sp.color != null) Color(sp.color) else Color.Unspecified,
                )
                if (sp.scale != null) st = st.copy(fontSize = base.fontSize * (hScale * sp.scale).coerceAtMost(1.7f))
                fonts(sp.font)?.let { (family, weight) -> st = st.copy(fontFamily = family, fontWeight = weight) }
                addStyle(st, a, b)
            }
        }
    }

    /** Annotated line [i] of a page already split into [lines] / [starts], cached in [cache]. */
    fun line(
        i: Int, lines: List<String>, starts: IntArray, rtl: Boolean, styles: LineStyles,
        cache: Array<AnnotatedString?>,
    ): AnnotatedString = cache[i] ?: annotate(lines[i], starts[i], styles.forRtl(rtl)).also { cache[i] = it }

    companion object {
        val Plain = RichStyler(Rich.Empty) { null }
    }
}

/** true = right-to-left, false = left-to-right, null = no strong character yet (digits, spaces...). */
fun firstStrongRtl(s: String): Boolean? {
    var i = 0
    while (i < s.length) {
        val cp = s.codePointAt(i)
        when (Character.getDirectionality(cp)) {
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
        }
        i += Character.charCount(cp)
    }
    return null
}

/** Each line inherits the previous line's direction until it has a strong character of its own. */
fun computeDirections(lines: List<String>, default: Boolean): List<Boolean> {
    var prev = default
    return lines.map { l ->
        val d = firstStrongRtl(l) ?: prev
        prev = d
        d
    }
}

/**
 * Lays a single line out in a box of fixed [widthPx]: LTR text hugs the left edge, RTL text the right
 * edge, so the end-of-text cursor position is directly the carriage position.
 */
fun measureLine(
    measurer: TextMeasurer,
    line: String,
    rtl: Boolean,
    styles: LineStyles,
    widthPx: Int,
): TextLayoutResult = measureLine(measurer, AnnotatedString(line), rtl, styles, widthPx)

/** Same, for a line that carries header / span styling. */
fun measureLine(
    measurer: TextMeasurer,
    line: AnnotatedString,
    rtl: Boolean,
    styles: LineStyles,
    widthPx: Int,
): TextLayoutResult = measurer.measure(
    text = line,
    style = styles.forRtl(rtl).copy(
        textDirection = if (rtl) TextDirection.Rtl else TextDirection.Ltr,
        textAlign = TextAlign.Start,
    ),
    overflow = TextOverflow.Clip,
    softWrap = false,
    maxLines = 1,
    constraints = Constraints(minWidth = widthPx.coerceAtLeast(0), maxWidth = Constraints.Infinity),
)

fun naturalWidth(measurer: TextMeasurer, line: String, rtl: Boolean, styles: LineStyles): Float =
    naturalWidth(measurer, AnnotatedString(line), rtl, styles)

fun naturalWidth(measurer: TextMeasurer, line: AnnotatedString, rtl: Boolean, styles: LineStyles): Float =
    if (line.isEmpty()) 0f
    else measurer.measure(
        text = line,
        style = styles.forRtl(rtl),
        softWrap = false,
        maxLines = 1,
    ).size.width.toFloat()

/**
 * Hard-wraps [text] so every line fits [maxWidth]. Breaks at the last space that fits, otherwise
 * mid-word. With [onlyLast] only the line being typed is examined (cheap path for single keystrokes).
 */
fun wrapText(
    text: String,
    maxWidth: Float,
    onlyLast: Boolean,
    defaultRtl: Boolean,
    widthOf: (String, Boolean) -> Float,
): String {
    val lines = text.split('\n')
    val start = if (onlyLast) lines.lastIndex else 0
    val out = ArrayList<String>(lines.size + 2)
    for (i in 0 until start) out += lines[i]
    var prevRtl = defaultRtl
    for (i in start..lines.lastIndex) {
        var rest = lines[i]
        val rtl = firstStrongRtl(rest) ?: prevRtl
        prevRtl = rtl
        while (rest.length > 1 && widthOf(rest, rtl) > maxWidth) {
            var lo = 1
            var hi = rest.length - 1
            while (lo < hi) {
                val mid = (lo + hi + 1) / 2
                if (widthOf(rest.substring(0, mid), rtl) <= maxWidth) lo = mid else hi = mid - 1
            }
            val cut = lo
            val breakAt: Int
            val skip: Int
            if (rest[cut] == ' ') {
                breakAt = cut; skip = 1
            } else {
                val sp = rest.lastIndexOf(' ', cut - 1)
                if (sp > 0) { breakAt = sp; skip = 1 } else { breakAt = cut; skip = 0 }
            }
            out += rest.substring(0, breakAt)
            rest = rest.substring(breakAt + skip)
        }
        out += rest
    }
    return out.joinToString("\n")
}

/**
 * Result of [wrapAroundEdit]: the re-wrapped text, where the caret ended up in it and every break that was
 * made as (offset in the *input* text, 1 if a space became the newline / 0 if a newline was pushed in) so
 * formatting can follow ([app.box.typewriter.util.RichEdit.remapWrap]).
 */
class WrapResult(val text: String, val caret: Int, val changed: Boolean, val breaks: List<IntArray> = emptyList())

/**
 * Hard-wraps only the lines touched by an edit (the new-text span [from, to]) and keeps the caret on the
 * same character. Lines the edit did not touch are left alone, so typing in the middle of a page works.
 * [widthOf] gets the text, its direction and the offset where it starts in [text], so sizes and fonts of
 * styled spans are part of the measurement.
 */
fun wrapAroundEdit(
    text: String,
    caret: Int,
    from: Int,
    to: Int,
    maxWidth: Float,
    defaultRtl: Boolean,
    widthOf: (String, Boolean, Int) -> Float,
): WrapResult {
    val lines = text.split('\n')
    val dirs = computeDirections(lines, defaultRtl)
    val out = StringBuilder(text.length + 8)
    val breaks = ArrayList<IntArray>()
    var newCaret = caret
    var changed = false
    var start = 0
    for (i in lines.indices) {
        val line = lines[i]
        val end = start + line.length
        val caretHere = caret in start..end
        val touched = to >= start && from <= end
        if (touched && line.length > 1 && widthOf(line, dirs[i], start) > maxWidth) {
            val r = splitLine(line, start, dirs[i], maxWidth, if (caretHere) caret - start else -1, widthOf, breaks)
            if (caretHere) newCaret = out.length + r.second
            out.append(r.first)
            changed = true
        } else {
            if (caretHere) newCaret = out.length + (caret - start)
            out.append(line)
        }
        if (i < lines.lastIndex) out.append('\n')
        start = end + 1
    }
    return WrapResult(out.toString(), newCaret, changed, breaks)
}

/** Splits one over-long line; returns the wrapped text and the caret offset inside it (or -1). */
private fun splitLine(
    line: String,
    lineStart: Int,
    rtl: Boolean,
    maxWidth: Float,
    caret: Int,
    widthOf: (String, Boolean, Int) -> Float,
    breaks: MutableList<IntArray>,
): Pair<String, Int> {
    var rest = line
    var consumed = 0
    var cc = caret
    var caretOut = -1
    val out = StringBuilder(line.length + 4)
    while (rest.length > 1 && widthOf(rest, rtl, lineStart + consumed) > maxWidth) {
        var lo = 1
        var hi = rest.length - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (widthOf(rest.substring(0, mid), rtl, lineStart + consumed) <= maxWidth) lo = mid else hi = mid - 1
        }
        val cut = lo
        val breakAt: Int
        val skip: Int
        if (rest[cut] == ' ') {
            breakAt = cut; skip = 1
        } else {
            val sp = rest.lastIndexOf(' ', cut - 1)
            if (sp > 0) { breakAt = sp; skip = 1 } else { breakAt = cut; skip = 0 }
        }
        if (cc >= 0 && caretOut < 0) {
            if (cc <= breakAt) caretOut = out.length + cc else cc -= breakAt + skip
        }
        breaks += intArrayOf(lineStart + consumed + breakAt, skip)
        out.append(rest, 0, breakAt).append('\n')
        consumed += breakAt + skip
        rest = rest.substring(breakAt + skip)
    }
    if (cc >= 0 && caretOut < 0) caretOut = out.length + cc
    out.append(rest)
    return out.toString() to caretOut
}
