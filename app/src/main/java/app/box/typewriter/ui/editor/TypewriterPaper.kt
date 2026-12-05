package app.box.typewriter.ui.editor

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.box.typewriter.ui.components.Geo
import app.box.typewriter.ui.components.drawCarriage
import app.box.typewriter.ui.components.drawRail
import app.box.typewriter.ui.theme.BoxColors
import app.box.typewriter.util.PaperGrain
import app.box.typewriter.util.PhotoFrame
import app.box.typewriter.util.drawTapedPhoto
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

const val EDITOR_FONT_SP = 18f
const val LINE_HEIGHT_FACTOR = 1.6f
internal val PAD_H = 22.dp

// Hints shown on an empty page; they follow the language of the active keyboard.
private const val HINT_EN_1 = "Need a first line?"
private const val HINT_EN_2 = "Begin here."
private const val HINT_FA_1 = "یه خط اول می\u200cخوای؟"
private const val HINT_FA_2 = "از اینجا شروع کن."

/** Where the photo is on screen right now, so a finger can pick it up and move it. */
private class PhotoDragState {
    var present = false
    var active = false     // a drag that moves the photo
    var scrolling = false  // a drag that scrolls the page
    var l = 0f
    var t = 0f
    var r = 0f
    var b = 0f
    var x = 0f
    var y = 0f
    var inner = 1f
    var lh = 1f
    var minX = 0f
    var maxX = 0f
    var minY = 0f
    var maxY = 0f

    fun hit(p: Offset, slack: Float): Boolean =
        present && p.x >= l - slack && p.x <= r + slack && p.y >= t - slack && p.y <= b + slack
}

/** Everything the gesture handlers need to turn a finger position into a character offset. */
private class PaperGeo {
    var text = ""
    var lines: List<String> = listOf("")
    var starts: IntArray = intArrayOf(0)
    var dirs: List<Boolean> = listOf(false)
    var styles: LineStyles? = null
    var measurer: TextMeasurer? = null
    var inner = 0
    var padPx = 0f
    var lh = 1f
    var caret = 0
    var maxScroll = 0f
    // written while drawing
    var activeTop = 0f
    var scroll = 0f
    var canvasH = 0f
    // long-press selection
    var selecting = false
    var anchorS = 0
    var anchorE = 0

    fun offsetAt(p: Offset): Int {
        val m = measurer ?: return caret
        val st = styles ?: return caret
        if (inner <= 0) return caret
        val rel = (p.y - activeTop) / lh + scroll
        val li = floor(rel).toInt().coerceIn(0, lines.lastIndex)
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
 * The typewriter itself. The typing line stays put; the other lines roll past it (platen) and a
 * carriage on a rail follows the caret, with a typebar that strikes on each key. The page can be
 * scrolled with a finger, the caret placed with a tap and text selected with a long press.
 * The machine (rail + carriage) always stands on the line the caret is on.
 */
@Composable
fun TypewriterPaper(
    text: String,
    selection: TextRange,
    colors: BoxColors,
    grain: Boolean,
    styles: LineStyles,
    measurer: TextMeasurer,
    image: ImageBitmap?,
    photoX: Float?,
    photoY: Float?,
    photoScale: Float?,
    onPhotoMove: (Float, Float) -> Unit,
    strikeTick: Int,
    charCount: Int,
    limit: Int,
    saved: Boolean,
    defaultRtl: Boolean,
    onInnerWidth: (Int) -> Unit,
    onTap: () -> Unit,
    onPlaceCaret: (Int) -> Unit,
    onSelect: (Int, Int) -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val padPx = with(density) { PAD_H.toPx() }
    val fontPx = with(density) { EDITOR_FONT_SP.sp.toPx() }
    val lh = fontPx * LINE_HEIGHT_FACTOR
    val drag = remember { PhotoDragState() }
    val geo = remember { PaperGeo() }
    val moveCb = rememberUpdatedState(onPhotoMove)
    val placeCb = rememberUpdatedState(onPlaceCaret)
    val selectCb = rememberUpdatedState(onSelect)
    val tapCb = rememberUpdatedState(onTap)
    val longCb = rememberUpdatedState(onLongPress)

    var canvasW by remember { mutableIntStateOf(0) }
    val inner = (canvasW - 2 * padPx).toInt().coerceAtLeast(0)

    val lines = remember(text) { text.split('\n') }
    val starts = remember(lines) {
        val a = IntArray(lines.size)
        var o = 0
        for (i in lines.indices) {
            a[i] = o
            o += lines[i].length + 1
        }
        a
    }
    val caret = selection.end.coerceIn(0, text.length)
    val caretLine = remember(starts, caret) {
        var li = 0
        for (i in starts.indices) {
            if (starts[i] <= caret) li = i else break
        }
        li
    }
    val caretCol = caret - starts[caretLine]
    val dirs = remember(lines, defaultRtl) { computeDirections(lines, defaultRtl) }
    val activeRtl = dirs[caretLine]
    val active = lines[caretLine]
    val blockW = fontPx * 0.62f
    val maxScroll = lines.lastIndex.toFloat()

    geo.text = text
    geo.lines = lines
    geo.starts = starts
    geo.dirs = dirs
    geo.styles = styles
    geo.measurer = measurer
    geo.inner = inner
    geo.padPx = padPx
    geo.lh = lh
    geo.caret = caret
    geo.maxScroll = maxScroll

    // ---- where the typehead should strike (the caret) -----------------------------------------
    val strikeX: Float = remember(active, caretCol, activeRtl, inner, styles, padPx, blockW) {
        if (inner <= 0) {
            padPx
        } else {
            val edge = if (active.isEmpty()) {
                if (activeRtl) padPx + inner else padPx
            } else {
                val l = measureLine(measurer, active, activeRtl, styles, inner)
                padPx + l.getCursorRect(caretCol.coerceIn(0, active.length)).left
            }
            if (activeRtl) edge - blockW / 2 else edge + blockW / 2
        }
    }

    // ---- animation state --------------------------------------------------------------------------
    // Platen position in lines. null = follow the caret; a number = the user scrolled by hand.
    var manual by remember { mutableStateOf<Float?>(null) }
    // true = the machine has been called to the caret's line (by a tap / selection); false = it rests at the
    // typing line and stays there while the page is scrolled.
    var attached by remember { mutableStateOf(false) }
    val headX = remember { Animatable(strikeX) }
    var prevLine by remember { mutableIntStateOf(caretLine) }
    var lastInner by remember { mutableIntStateOf(0) }
    LaunchedEffect(strikeX, caretLine, inner) {
        if (inner != lastInner) { // first layout / rotation: jump, don't glide
            lastInner = inner
            prevLine = caretLine
            headX.snapTo(strikeX)
            return@LaunchedEffect
        }
        val carriageReturn = caretLine == prevLine + 1 && manual == null
        prevLine = caretLine
        val spec: AnimationSpec<Float> = if (carriageReturn) {
            spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)
        } else {
            tween(55, easing = LinearOutSlowInEasing)
        }
        headX.animateTo(strikeX, spec)
    }

    LaunchedEffect(text) { // typing always brings the page, and the machine, back to the typing line
        manual = null
        attached = false
    }
    LaunchedEffect(caretLine) {
        // the caret moved (arrow keys, selection): if it left the screen, follow it
        val m = manual
        if (m != null) {
            val y = geo.activeTop + (caretLine - m) * lh
            if (y < 0f || y > geo.canvasH - lh) {
                manual = null
                attached = false
            }
        }
    }
    val scrollSpec: AnimationSpec<Float> =
        if (manual != null) snap() else spring(dampingRatio = 0.72f, stiffness = 320f)
    val scroll by animateFloatAsState(
        targetValue = (manual ?: caretLine.toFloat()).coerceIn(0f, maxScroll),
        animationSpec = scrollSpec,
        label = "platen",
    )

    val hammer = remember { Animatable(0f) }
    LaunchedEffect(strikeTick) {
        if (strikeTick > 0) {
            hammer.animateTo(1f, tween(28))
            hammer.animateTo(0f, tween(95))
        }
    }

    val hintAlpha by animateFloatAsState(if (text.isEmpty()) 1f else 0f, tween(450), label = "hint")
    // 1 = the machine sits at the typing line and the page rolls under it (typing);
    // 0 = the page is held still and the machine stands wherever the caret really is (after a tap / scroll)
    val follow by animateFloatAsState(
        if (attached) 0f else 1f, tween(260, easing = LinearOutSlowInEasing), label = "follow",
    )

    // Cursor blink: flipped twice a second instead of animated every frame, and solid while you type or move
    var cursorOn by remember { mutableStateOf(true) }
    LaunchedEffect(strikeTick, caret) {
        cursorOn = true
        while (true) {
            kotlinx.coroutines.delay(530)
            cursorOn = !cursorOn
        }
    }

    // Measured lines are kept, so a redraw only has to paint them
    val layoutCache = remember(styles, inner, measurer) { HashMap<String, TextLayoutResult>() }
    fun layoutFor(line: String, rtl: Boolean): TextLayoutResult {
        val key = (if (rtl) "1" else "0") + line
        return layoutCache.getOrPut(key) {
            if (layoutCache.size > 300) layoutCache.clear()
            measureLine(measurer, line, rtl, styles, inner)
        }
    }

    val grainBrush = remember(colors.dark) { PaperGrain.brush(colors.dark) }
    val nearLimit = charCount >= limit * 0.9f

    Canvas(
        modifier
            .fillMaxSize()
            .onSizeChanged {
                canvasW = it.width
                onInnerWidth((it.width - 2 * padPx).toInt().coerceAtLeast(0))
            }
            // tap: put the caret there
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    if (!drag.hit(p, 8.dp.toPx())) {
                        val off = geo.offsetAt(p)
                        manual = geo.scroll // do not let the page jump under the finger
                        attached = true     // call the machine to the tapped spot
                        placeCb.value(off)
                    }
                    tapCb.value()
                }
            }
            // drag: move the photo if it was grabbed, otherwise scroll the page
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { p ->
                        drag.active = drag.hit(p, 20.dp.toPx())
                        drag.scrolling = !drag.active
                    },
                    onDragEnd = { drag.active = false; drag.scrolling = false },
                    onDragCancel = { drag.active = false; drag.scrolling = false },
                    onDrag = { change, amount ->
                        if (drag.active) {
                            change.consume()
                            val nx = (drag.x + amount.x / drag.inner).coerceIn(drag.minX, drag.maxX)
                            val ny = (drag.y + amount.y / drag.lh).coerceIn(drag.minY, drag.maxY)
                            drag.x = nx
                            drag.y = ny
                            moveCb.value(nx, ny)
                        } else if (drag.scrolling) {
                            change.consume()
                            val cur = manual ?: geo.scroll
                            manual = (cur - amount.y / geo.lh).coerceIn(0f, geo.maxScroll)
                            attached = false // scrolling sends the machine back to rest
                        }
                    },
                )
            }
            // long press (+ drag): select a word, then stretch the selection
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { p ->
                        if (!drag.hit(p, 8.dp.toPx())) {
                            val off = geo.offsetAt(p)
                            val w = geo.wordAround(off)
                            geo.anchorS = w.first
                            geo.anchorE = w.second
                            geo.selecting = true
                            manual = geo.scroll
                            attached = true
                            longCb.value()
                            selectCb.value(w.first, w.second)
                        }
                    },
                    onDragEnd = { geo.selecting = false },
                    onDragCancel = { geo.selecting = false },
                    onDrag = { change, _ ->
                        if (geo.selecting) {
                            change.consume()
                            val cur = geo.offsetAt(change.position)
                            selectCb.value(minOf(geo.anchorS, cur), maxOf(geo.anchorE, cur))
                        }
                    },
                )
            },
    ) {
        val h = size.height
        val tipToRail = Geo.TIP_TO_RAIL.dp.toPx()
        val below = lh + 6.dp.toPx() + tipToRail + 44.dp.toPx()
        val activeTop = (h - below).coerceAtMost(h * 0.58f).coerceAtLeast(lh * 1.2f)
        // the machine stands on the caret's own line (pinned at the edge if that line is scrolled away)
        val maxTop = (h - below).coerceAtLeast(0f)
        val wantTop = activeTop + (1f - follow) * (caretLine - scroll) * lh
        val capTop = wantTop.coerceIn(0f, maxTop)
        val railY = capTop + lh + 6.dp.toPx() + tipToRail
        val headCx = headX.value
        geo.activeTop = activeTop
        geo.scroll = scroll
        geo.canvasH = h

        // paper grain + soft edge shading
        if (grain) drawRect(grainBrush)
        drawRect(
            Brush.verticalGradient(
                0f to Color.Black.copy(alpha = if (colors.dark) 0.18f else 0.05f),
                0.18f to Color.Transparent,
                0.82f to Color.Transparent,
                1f to Color.Black.copy(alpha = if (colors.dark) 0.22f else 0.07f),
            ),
        )

        // ---- selection highlight
        if (!selection.collapsed && inner > 0) {
            val sa = minOf(selection.start, selection.end)
            val sb = maxOf(selection.start, selection.end)
            for (i in lines.indices) {
                val ls = starts[i]
                val le = ls + lines[i].length
                if (sb <= ls || sa > le) continue
                val y = activeTop - (scroll - i) * lh
                if (y < -lh || y > h) continue
                val from = maxOf(sa, ls) - ls
                val to = minOf(sb, le) - ls
                if (from >= to) continue
                val layout = layoutFor(lines[i], dirs[i])
                val path = layout.getPathForRange(from, to)
                translate(padPx, y + (lh - layout.size.height) / 2f) {
                    drawPath(path, colors.accent.copy(alpha = 0.30f))
                }
            }
        }

        // Photo taped to the paper: rolls away with the platen and can be dragged anywhere on the page
        drag.present = false
        if (image != null && inner > 0) {
            val innerF = inner.toFloat()
            val ps = PhotoFrame.size(image.width, image.height, innerF, photoScale)
            val pw = ps.width
            val ph = ps.height
            val relX = photoX ?: PhotoFrame.DEFAULT_X
            val relY = photoY ?: PhotoFrame.defaultY(pw, ph, lh)
            val y0 = activeTop - scroll * lh
            val left = padPx + relX * innerF
            val top = y0 + relY * lh
            drag.present = true
            drag.l = left - PhotoFrame.SIDE * pw
            drag.r = left + pw + PhotoFrame.SIDE * pw
            drag.t = top - PhotoFrame.TAPE_UP * pw
            drag.b = top + ph + PhotoFrame.BOTTOM * pw
            drag.x = relX
            drag.y = relY
            drag.inner = innerF
            drag.lh = lh
            drag.minX = -0.04f
            drag.maxX = (1f - pw / innerF).coerceAtLeast(0f) + 0.04f
            drag.minY = -((ph + PhotoFrame.BOTTOM * pw) / lh) - 3f
            drag.maxY = lines.size.toFloat() + 1f
            if (drag.b > 0f && drag.t < h) drawTapedPhoto(image, left, top, pw, ph)
        }

        // Hints that dissolve once typing starts (language follows the active keyboard)
        if (hintAlpha > 0.01f && inner > 0) {
            val t1 = if (defaultRtl) HINT_FA_1 else HINT_EN_1
            val t2 = if (defaultRtl) HINT_FA_2 else HINT_EN_2
            val a = measureLine(measurer, t1, defaultRtl, styles, inner)
            val b = measureLine(measurer, t2, defaultRtl, styles, inner)
            val ya = activeTop - lh + (lh - a.size.height) / 2
            val yb = activeTop + (lh - b.size.height) / 2
            drawText(a, topLeft = Offset(padPx, ya), alpha = 0.32f * hintAlpha)
            drawText(b, topLeft = Offset(padPx, yb), alpha = 0.32f * hintAlpha)
        }

        // Ink: every line at its place on the rolling platen
        if (inner > 0) {
            val fade = 56.dp.toPx()
            for (i in lines.indices) {
                val line = lines[i]
                if (line.isEmpty()) continue
                val y = activeTop - (scroll - i) * lh
                if (y < -lh || y > h) continue
                val alpha = (y / fade).coerceIn(0f, 1f)
                if (alpha <= 0f) continue
                val layout = layoutFor(line, dirs[i])
                val ty = y + (lh - layout.size.height) / 2f
                // tiny second strike gives the slightly bled look of a ribbon
                drawText(layout, topLeft = Offset(padPx + 0.5f, ty + 0.4f), alpha = alpha * 0.28f)
                drawText(layout, topLeft = Offset(padPx, ty), alpha = alpha)
            }
        }

        // Cursor: a short "=" on the machine when it stands on the caret's line, otherwise a thin caret
        // drawn on the page itself, so you always see where you are.
        val caretY = activeTop + (caretLine - scroll) * lh
        if (kotlin.math.abs(caretY - capTop) >= 1.5f && caretY > -lh && caretY < h) {
            val edgeX = if (activeRtl) headCx + blockW / 2 else headCx - blockW / 2
            drawRoundRect(
                colors.accent.copy(alpha = if (cursorOn) 0.9f else 0.12f),
                Offset(edgeX - 1.dp.toPx(), caretY + lh * 0.16f),
                Size(2.dp.toPx(), lh * 0.68f),
                CornerRadius(1.dp.toPx()),
            )
        }
        if (kotlin.math.abs(caretY - capTop) < 1.5f) {
            val cursorAlpha = if (cursorOn) 0.95f else 0.12f
            val cursorLeft = headCx - blockW / 2
            val barH = 2.4.dp.toPx()
            val barGap = 3.2.dp.toPx()
            val barsTop = capTop + lh * 0.55f - (2 * barH + barGap) / 2f
            for (k in 0..1) {
                drawRoundRect(
                    colors.accent.copy(alpha = cursorAlpha),
                    Offset(cursorLeft, barsTop + k * (barH + barGap)),
                    Size(blockW, barH),
                    CornerRadius(1.dp.toPx()),
                )
            }
        }

        // Rail and carriage
        drawRail(colors, railY)
        val amber = 0.25f + 0.75f * hammer.value
        drawCarriage(
            colors, headCx, railY,
            liftPx = hammer.value * 9.dp.toPx(),
            amber = amber, green = saved, red = nearLimit,
        )
    }
}
