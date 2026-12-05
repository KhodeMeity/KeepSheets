package app.box.typewriter.util

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * The taped photo, shared by the editor and the PNG export so both look identical.
 * Everything is expressed relative to the text width / line height, so the exported picture is an
 * exact scaled copy of what the editor shows.
 */
object PhotoFrame {
    const val WIDTH_FRAC = 0.55f   // default photo width = this * text width
    const val MIN_SCALE = 0.2f
    const val MAX_SCALE = 1.0f
    const val MAX_H_FRAC = 1.2f    // photo height never exceeds this * text width
    const val SIDE = 0.04f         // white border, as a fraction of the photo width
    const val TOP = 0.04f
    const val BOTTOM = 0.11f
    const val TAPE_W = 0.25f
    const val TAPE_H = 0.0875f
    const val TAPE_UP = 0.075f
    const val RADIUS = 0.013f
    const val DEFAULT_X = 0.03f    // default left edge (fraction of text width)
    const val GAP_LINES = 0.25f    // default gap between the frame and the first line, in lines

    /** [scale]: photo width as a fraction of the text width (null = default). */
    fun size(imgW: Int, imgH: Int, inner: Float, scale: Float? = null): Size {
        var w = inner * (scale ?: WIDTH_FRAC).coerceIn(MIN_SCALE, MAX_SCALE)
        var h = w * imgH / imgW
        val maxH = inner * MAX_H_FRAC
        if (h > maxH) {
            h = maxH
            w = h * imgW / imgH
        }
        return Size(w, h)
    }

    /** How far the text must be pushed down so a photo that sits above the first line still fits. */
    fun topShift(photoTopRel: Float, w: Float): Float =
        maxOf(0f, -(photoTopRel - TAPE_UP * w - 0.03f * w))

    /** Default top edge, in lines relative to the top of the first line: just above the text. */
    fun defaultY(w: Float, h: Float, lh: Float): Float = -((h + BOTTOM * w) / lh) - GAP_LINES
}

/** Draws the photo (top-left of the picture itself at [left],[top]) with its white frame, shadow and tape. */
fun DrawScope.drawTapedPhoto(image: ImageBitmap, left: Float, top: Float, w: Float, h: Float) {
    val side = PhotoFrame.SIDE * w
    val topPad = PhotoFrame.TOP * w
    val botPad = PhotoFrame.BOTTOM * w
    val frameW = w + 2 * side
    val frameH = h + topPad + botPad
    val radius = CornerRadius(PhotoFrame.RADIUS * w)
    rotate(-2f, Offset(left + w / 2, top + h / 2)) {
        drawRoundRect(
            Color.Black.copy(alpha = 0.16f),
            Offset(left - side + 0.013f * w, top - topPad + 0.019f * w),
            Size(frameW, frameH),
            radius,
        )
        drawRoundRect(
            Color(0xFFFDFCF8),
            Offset(left - side, top - topPad),
            Size(frameW, frameH),
            radius,
        )
        drawImage(
            image,
            dstOffset = IntOffset(left.toInt(), top.toInt()),
            dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
        )
        drawRect(
            Color(0xAAE9DFB8),
            Offset(left + w / 2 - PhotoFrame.TAPE_W * w / 2, top - PhotoFrame.TAPE_UP * w),
            Size(PhotoFrame.TAPE_W * w, PhotoFrame.TAPE_H * w),
        )
    }
}
