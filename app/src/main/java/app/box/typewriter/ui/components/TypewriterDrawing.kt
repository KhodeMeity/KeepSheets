package app.box.typewriter.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import app.box.typewriter.ui.theme.BoxColors

/** Shared geometry of the carriage, in dp. */
object Geo {
    const val HAMMER_ARM = 22f
    const val HAMMER_HEAD = 4f
    const val BODY_W = 58f
    const val BODY_H = 26f

    /** Distance from the typebar's resting tip down to the centre of the rail. */
    const val TIP_TO_RAIL = HAMMER_ARM + HAMMER_HEAD + BODY_H / 2
}

/** The guide rail: a dark round rod running edge to edge, with a cap at each end. */
fun DrawScope.drawRail(c: BoxColors, y: Float) {
    val w = size.width
    val h = 12.dp.toPx()
    val top = y - h / 2

    // soft shadow under the rod
    drawRoundRect(
        Color.Black.copy(alpha = if (c.dark) 0.5f else 0.16f),
        Offset(0f, top + 4.dp.toPx()), Size(w, h), CornerRadius(h / 2),
    )
    // the rod, shaded like a cylinder
    drawRect(
        Brush.verticalGradient(
            0f to c.rodHi, 0.38f to c.rodMid, 1f to c.rodLo,
            startY = top, endY = top + h,
        ),
        Offset(0f, top), Size(w, h),
    )
    drawLine(
        Color.White.copy(alpha = if (c.dark) 0.16f else 0.24f),
        Offset(0f, top + 2.2.dp.toPx()), Offset(w, top + 2.2.dp.toPx()), 1.dp.toPx(),
    )

    // end caps with a thin ring where they meet the rod
    val capW = 10.dp.toPx()
    val capH = 20.dp.toPx()
    listOf(0f, w - capW).forEach { x ->
        drawRoundRect(
            Brush.verticalGradient(
                0f to c.rodMid, 1f to c.rodLo, startY = y - capH / 2, endY = y + capH / 2,
            ),
            Offset(x, y - capH / 2), Size(capW, capH), CornerRadius(3.dp.toPx()),
        )
    }
    listOf(capW + 3.dp.toPx(), w - capW - 3.dp.toPx()).forEach { x ->
        drawLine(
            c.rodHi.copy(alpha = 0.55f), Offset(x, top - 1.dp.toPx()), Offset(x, top + h + 1.dp.toPx()),
            1.dp.toPx(),
        )
    }
}

private fun DrawScope.drawDot(center: Offset, color: Color, glow: Float) {
    val r = 2.7.dp.toPx()
    if (glow > 0f) drawCircle(color.copy(alpha = 0.30f * glow), r * 2.5f, center)
    drawCircle(color, r, center)
}

/**
 * The carriage: a soft pill that rides the rod, with three status dots and a thin T-bar typebar rising
 * from it. [liftPx] pushes the typehead upward (the strike).
 * Dots: amber = key activity, amber = saved (dark while unsaved), red = nearly out of paper.
 */
fun DrawScope.drawCarriage(
    c: BoxColors,
    cx: Float,
    railY: Float,
    liftPx: Float,
    amber: Float,
    green: Boolean,
    red: Boolean,
) {
    val bw = Geo.BODY_W.dp.toPx()
    val bh = Geo.BODY_H.dp.toPx()
    val bodyTop = railY - bh / 2
    val pill = lerp(c.paper, Color.White, if (c.dark) 0.12f else 0.5f)
    val dotOff = if (c.dark) Color(0xFF0B0B0C) else c.ink.copy(alpha = 0.9f)

    // ---- typebar: stem + flat head, with a small foot on the pill
    val armW = 2.6.dp.toPx()
    val headW = 15.dp.toPx()
    val headH = Geo.HAMMER_HEAD.dp.toPx()
    val armLen = Geo.HAMMER_ARM.dp.toPx()
    val tipY = bodyTop - armLen - headH - liftPx
    drawRoundRect(
        Brush.horizontalGradient(
            listOf(c.metalLo, c.metalHi, c.metalLo), startX = cx - armW / 2, endX = cx + armW / 2,
        ),
        Offset(cx - armW / 2, tipY + headH / 2),
        Size(armW, bodyTop - (tipY + headH / 2) + 2.dp.toPx()),
        CornerRadius(1.dp.toPx()),
    )
    drawRoundRect(
        c.rodMid, Offset(cx - headW / 2, tipY), Size(headW, headH), CornerRadius(1.5.dp.toPx()),
    )
    drawLine(
        Color.White.copy(alpha = 0.3f),
        Offset(cx - headW / 2 + 2.dp.toPx(), tipY + 0.8.dp.toPx()),
        Offset(cx + headW / 2 - 2.dp.toPx(), tipY + 0.8.dp.toPx()),
        0.8.dp.toPx(),
    )
    drawRoundRect(
        c.rodMid, Offset(cx - 5.dp.toPx(), bodyTop - 3.dp.toPx()), Size(10.dp.toPx(), 5.dp.toPx()),
        CornerRadius(2.dp.toPx()),
    )

    // ---- pill: layered soft shadow, body, top light, hairline edge
    for (i in 0..3) {
        val grow = i * 1.6.dp.toPx()
        drawRoundRect(
            Color.Black.copy(alpha = if (c.dark) 0.15f else 0.055f),
            Offset(cx - bw / 2 - grow, bodyTop + 2.dp.toPx() + grow * 0.6f),
            Size(bw + 2 * grow, bh + grow),
            CornerRadius(bh / 2 + grow),
        )
    }
    drawRoundRect(pill, Offset(cx - bw / 2, bodyTop), Size(bw, bh), CornerRadius(bh / 2))
    drawRoundRect(
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (c.dark) 0.10f else 0.55f), Color.Transparent),
            startY = bodyTop, endY = bodyTop + bh * 0.62f,
        ),
        Offset(cx - bw / 2, bodyTop), Size(bw, bh), CornerRadius(bh / 2),
    )
    drawRoundRect(
        c.outline, Offset(cx - bw / 2, bodyTop), Size(bw, bh), CornerRadius(bh / 2),
        style = Stroke(1.dp.toPx()),
    )

    // ---- status dots
    val gap = 10.dp.toPx()
    drawDot(Offset(cx - gap, railY), lerp(dotOff, c.ledAmber, amber.coerceIn(0f, 1f)), amber)
    drawDot(Offset(cx, railY), if (green) c.ledAmber else dotOff, if (green) 0.6f else 0f)
    drawDot(Offset(cx + gap, railY), if (red) c.ledRed else dotOff, if (red) 1f else 0f)
}
