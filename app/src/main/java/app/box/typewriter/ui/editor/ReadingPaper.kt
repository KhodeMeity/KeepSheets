package app.box.typewriter.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.box.typewriter.ui.components.KeyCap
import app.box.typewriter.ui.theme.BoxColors
import app.box.typewriter.ui.theme.LocalBoxColors
import app.box.typewriter.util.LinkFinder
import app.box.typewriter.util.LinkSpan
import app.box.typewriter.util.PaperGrain
import app.box.typewriter.util.PhotoFrame
import app.box.typewriter.util.drawTapedPhoto
import kotlin.math.floor

/** Turns a finger position on the reading sheet into a character offset. */
private class ReadGeo {
    var text = ""
    var lines: List<String> = listOf("")
    var starts: IntArray = intArrayOf(0)
    var dirs: List<Boolean> = listOf(false)
    var styles: LineStyles? = null
    var measurer: TextMeasurer? = null
    var textTop = 0f
    var lh = 1f
    var padPx = 0f
    var inner = 0
    var anchorS = 0
    var anchorE = 0
    var selecting = false
    var links: List<LinkSpan> = emptyList()

    fun offsetAt(p: Offset): Int {
        val m = measurer ?: return 0
        val st = styles ?: return 0
        if (inner <= 0) return 0
        val li = floor((p.y - textTop) / lh).toInt().coerceIn(0, lines.lastIndex)
        val line = lines[li]
        if (line.isEmpty()) return starts[li]
        val layout = measureLine(m, line, dirs[li], st, inner)
        val col = layout.getOffsetForPosition(Offset(p.x - padPx, layout.size.height / 2f))
        return starts[li] + col.coerceIn(0, line.length)
    }

    private fun isWordChar(ch: Char) = ch.isLetterOrDigit() || ch == '\u200c'

    fun wordAround(off: Int): Pair<Int, Int> {
        var s = off.coerceIn(0, text.length)
        var e = s
        while (s > 0 && isWordChar(text[s - 1])) s--
        while (e < text.length && isWordChar(text[e])) e++
        return s to e
    }
}

/**
 * Reading mode: the whole page laid out top to bottom in one long sheet that scrolls (with fling) like
 * any document. No machine, no keyboard - just the text, the photo where it was placed, and the paper.
 * Long-press a word to select it (drag to stretch), then Copy.
 */
@Composable
fun ReadingPaper(
    text: String,
    colors: BoxColors,
    grain: Boolean,
    styles: LineStyles,
    measurer: TextMeasurer,
    image: ImageBitmap?,
    photoX: Float?,
    photoY: Float?,
    photoScale: Float?,
    defaultRtl: Boolean,
    onInnerWidth: (Int) -> Unit,
    onCopy: (String) -> Unit,
    onOpenLink: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val c = LocalBoxColors.current
    val padPx = with(density) { PAD_H.toPx() }
    val fontPx = with(density) { EDITOR_FONT_SP.sp.toPx() }
    val lh = fontPx * LINE_HEIGHT_FACTOR

    val shown = remember(text) { text.trimEnd() }
    val lines = remember(shown) { shown.split('\n') }
    val starts = remember(lines) {
        val a = IntArray(lines.size)
        var o = 0
        for (i in lines.indices) {
            a[i] = o
            o += lines[i].length + 1
        }
        a
    }
    val dirs = remember(lines, defaultRtl) { computeDirections(lines, defaultRtl) }
    val grainBrush = remember(colors.dark) { PaperGrain.brush(colors.dark) }
    val geo = remember { ReadGeo() }
    val openLink = rememberUpdatedState(onOpenLink)
    val links = remember(shown) { LinkFinder.find(shown) }
    var selStart by remember(shown) { mutableIntStateOf(-1) }
    var selEnd by remember(shown) { mutableIntStateOf(-1) }
    val hasSel = selStart >= 0 && selEnd > selStart

    BoxWithConstraints(modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val viewportPx = with(density) { maxHeight.toPx() }
        val inner = (widthPx - 2 * padPx).toInt().coerceAtLeast(0)
        LaunchedEffect(inner) { onInnerWidth(inner) }

        val layoutCache = remember(styles, inner, measurer) { HashMap<String, TextLayoutResult>() }
        fun layoutFor(line: String, rtl: Boolean): TextLayoutResult {
            val key = (if (rtl) "1" else "0") + line
            return layoutCache.getOrPut(key) {
                if (layoutCache.size > 300) layoutCache.clear()
                measureLine(measurer, line, rtl, styles, inner)
            }
        }

        // photo geometry, in the same units the editor uses (text width / line height)
        var pw = 0f
        var ph = 0f
        var photoTopRel = 0f
        var photoLeft = 0f
        if (image != null && inner > 0) {
            val ps = PhotoFrame.size(image.width, image.height, inner.toFloat(), photoScale)
            pw = ps.width
            ph = ps.height
            photoLeft = padPx + (photoX ?: PhotoFrame.DEFAULT_X) * inner
            photoTopRel = (photoY ?: PhotoFrame.defaultY(pw, ph, lh)) * lh
        }
        val topPad = lh * 0.8f
        val shift = if (image != null) PhotoFrame.topShift(photoTopRel, pw) else 0f
        val textTop = topPad + shift
        val textBottom = textTop + lines.size * lh
        val photoBottom =
            if (image != null) textTop + photoTopRel + ph + (PhotoFrame.BOTTOM + 0.05f) * pw else 0f
        val contentPx = maxOf(maxOf(textBottom, photoBottom) + lh * 3f, viewportPx)

        geo.text = shown
        geo.links = links
        geo.lines = lines
        geo.starts = starts
        geo.dirs = dirs
        geo.styles = styles
        geo.measurer = measurer
        geo.textTop = textTop
        geo.lh = lh
        geo.padPx = padPx
        geo.inner = inner

        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { contentPx.toDp() })
                    // tap: drop the selection, or open the link / phone number under the finger
                    .pointerInput(Unit) {
                        detectTapGestures { p ->
                            selStart = -1
                            selEnd = -1
                            val off = geo.offsetAt(p)
                            val hit = geo.links.firstOrNull { off >= it.start && off < it.end }
                            if (hit != null) openLink.value(hit.uri)
                        }
                    }
                    // long press (+ drag): select a word, then stretch the selection
                    .pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { p ->
                                val w = geo.wordAround(geo.offsetAt(p))
                                geo.anchorS = w.first
                                geo.anchorE = w.second
                                geo.selecting = true
                                selStart = w.first
                                selEnd = w.second
                            },
                            onDragEnd = { geo.selecting = false },
                            onDragCancel = { geo.selecting = false },
                            onDrag = { change, _ ->
                                if (geo.selecting) {
                                    change.consume()
                                    val cur = geo.offsetAt(change.position)
                                    selStart = minOf(geo.anchorS, cur)
                                    selEnd = maxOf(geo.anchorE, cur)
                                }
                            },
                        )
                    },
            ) {
                if (grain) drawRect(grainBrush)
                if (image != null && inner > 0) {
                    drawTapedPhoto(image, photoLeft, textTop + photoTopRel, pw, ph)
                }
                if (inner > 0) {
                    if (hasSel) {
                        for (i in lines.indices) {
                            val ls = starts[i]
                            val le = ls + lines[i].length
                            if (selEnd <= ls || selStart > le) continue
                            val from = maxOf(selStart, ls) - ls
                            val to = minOf(selEnd, le) - ls
                            if (from >= to) continue
                            val layout = layoutFor(lines[i], dirs[i])
                            val path = layout.getPathForRange(from, to)
                            translate(padPx, textTop + i * lh + (lh - layout.size.height) / 2f) {
                                drawPath(path, colors.accent.copy(alpha = 0.30f))
                            }
                        }
                    }
                    for (i in lines.indices) {
                        val line = lines[i]
                        if (line.isEmpty()) continue
                        val y = textTop + i * lh
                        val layout = layoutFor(line, dirs[i])
                        val ty = y + (lh - layout.size.height) / 2f
                        drawText(layout, topLeft = Offset(padPx + 0.5f, ty + 0.4f), alpha = 0.28f)
                        drawText(layout, topLeft = Offset(padPx, ty))
                    }
                    // underline links and phone numbers
                    for (lk in links) {
                        for (i in lines.indices) {
                            val ls = starts[i]
                            val le = ls + lines[i].length
                            if (lk.end <= ls || lk.start >= le) continue
                            val from = maxOf(lk.start, ls) - ls
                            val to = minOf(lk.end, le) - ls
                            if (from >= to) continue
                            val layout = layoutFor(lines[i], dirs[i])
                            val b = layout.getPathForRange(from, to).getBounds()
                            val y = textTop + i * lh + (lh - layout.size.height) / 2f + b.bottom
                            drawLine(
                                colors.accent, Offset(padPx + b.left, y), Offset(padPx + b.right, y), 1.5.dp.toPx(),
                            )
                        }
                    }
                }
            }
        }

        val pill = RoundedCornerShape(30.dp)
        AnimatedVisibility(
            visible = hasSel,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            Row(
                Modifier
                    .shadow(10.dp, pill)
                    .clip(pill)
                    .background(c.panel)
                    .border(1.dp, c.outline, pill)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KeyCap(selected = false, onClick = {
                    if (hasSel) onCopy(shown.substring(selStart, minOf(selEnd, shown.length)))
                    selStart = -1
                    selEnd = -1
                }) { Text("Copy", fontSize = 14.sp, color = c.ink) }
                KeyCap(selected = false, onClick = {
                    selStart = 0
                    selEnd = shown.length
                }) { Text("Select all", fontSize = 14.sp, color = c.ink) }
                KeyCap(selected = false, onClick = {
                    selStart = -1
                    selEnd = -1
                }) { Text("Done", fontSize = 14.sp, color = c.ink) }
            }
        }
    }
}
