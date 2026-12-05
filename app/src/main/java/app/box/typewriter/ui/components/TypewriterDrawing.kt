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
    const val HAMMER_ARM = 20f
    const val HAMMER_HEAD = 3f
    const val BODY_W = 44f
    const val BODY_H = 20f

    /** Distance from the typebar's resting tip down to the centre of the rail. */
    const val TIP_TO_RAIL = HAMMER_ARM + HAMMER_HEAD + BODY_H / 2
}

/**
 * The guide rail: one slim rod that fades out towards both edges, so it has no ends, caps or markers.
 */
fun DrawScope.drawRail(c: BoxColors, y: Float) {
    val w = size.width
    val h = 3.5.dp.toPx()
    val fade = 0.12f
    val rod = c.rodMid
    // a very soft shadow under the rod
    drawRoundRect(
        Brush.horizontalGradient(
            0f to Color.Transparent,
            fade to Color.Black.copy(alpha = if (c.dark) 0.30f else 0.08f),
            1f - fade to Color.Black.copy(alpha = if (c.dark) 0.30f else 0.08f),
            1f to Color.Transparent,
        ),
        Offset(0f, y - h / 2 + 2.5.dp.toPx()), Size(w, h), CornerRadius(h / 2),
    )
    drawRoundRect(
        Brush.horizontalGradient(
            0f to Color.Transparent,
            fade to rod.copy(alpha = 0.92f),
            1f - fade to rod.copy(alpha = 0.92f),
            1f to Color.Transparent,
        ),
        Offset(0f, y - h / 2), Size(w, h), CornerRadius(h / 2),
    )
}

/**
 * The carriage: a small, quiet pill on the rod with a single status dot, and a hairline typebar rising from it.
 * [liftPx] pushes the typehead upward (the strike).
 * Dot: lights up on every key, stays softly lit while the note is saved, turns red when nearly out of paper.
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
    val pill = lerp(c.paper, Color.White, if (c.dark) 0.10f else 0.55f)
    val dotOff = if (c.dark) Color(0xFF2A2A2C) else c.ink.copy(alpha = 0.22f)

    // ---- typebar: hairline stem and a tiny rounded head
    val armW = 1.6.dp.toPx()
    val headW = 9.dp.toPx()
    val headH = Geo.HAMMER_HEAD.dp.toPx()
    val armLen = Geo.HAMMER_ARM.dp.toPx()
    val tipY = bodyTop - armLen - headH - liftPx
    drawRoundRect(
        c.rodMid,
        Offset(cx - armW / 2, tipY + headH / 2),
        Size(armW, bodyTop - (tipY + headH / 2) + 1.dp.toPx()),
        CornerRadius(armW / 2),
    )
    drawRoundRect(c.rodMid, Offset(cx - headW / 2, tipY), Size(headW, headH), CornerRadius(headH / 2))

    // ---- pill: one soft shadow, body, hairline edge
    drawRoundRect(
        Color.Black.copy(alpha = if (c.dark) 0.30f else 0.09f),
        Offset(cx - bw / 2, bodyTop + 2.5.dp.toPx()), Size(bw, bh), CornerRadius(bh / 2),
    )
    drawRoundRect(pill, Offset(cx - bw / 2, bodyTop), Size(bw, bh), CornerRadius(bh / 2))
    drawRoundRect(
        c.outline, Offset(cx - bw / 2, bodyTop), Size(bw, bh), CornerRadius(bh / 2),
        style = Stroke(0.8.dp.toPx()),
    )

    // ---- the single status dot
    val glow = maxOf(amber.coerceIn(0f, 1f), if (green) 0.55f else 0f)
    val dot = if (red) c.ledRed else lerp(dotOff, c.ledAmber, glow)
    val r = 2.6.dp.toPx()
    if (red || glow > 0.3f) drawCircle(dot.copy(alpha = 0.28f), r * 2.2f, Offset(cx, railY))
    drawCircle(dot, r, Offset(cx, railY))
}
