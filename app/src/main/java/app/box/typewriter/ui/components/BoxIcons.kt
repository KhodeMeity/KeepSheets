package app.box.typewriter.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.box.typewriter.ui.theme.LocalBoxColors

/**
 * A small thin-line icon set (24x24 grid, round caps) drawn from path data, so the whole app shares
 * one light, minimal look instead of the default Material glyphs.
 */
enum class BoxIcon(vararg val paths: String) {
    ArrowLeft("M19 12H5", "M12 19l-7-7 7-7"),
    ChevronDown("M6 9l6 6 6-6"),
    Share("M4 12v7a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-7", "M16 7l-4-4-4 4", "M12 3v12"),
    Eye("M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z", "M12 9.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5z"),
    Pencil("M12 20h9", "M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z"),
    Image(
        "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z",
        "M9 8.5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3z",
        "M21 15l-5-5L5 21",
    ),
    Camera(
        "M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3l-2.5-3z",
        "M12 10a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7z",
    ),
    Sun(
        "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z",
        "M12 2v2", "M12 20v2", "M4.9 4.9l1.4 1.4", "M17.7 17.7l1.4 1.4",
        "M2 12h2", "M20 12h2", "M6.3 17.7l-1.4 1.4", "M19.1 4.9l-1.4 1.4",
    ),
    Moon("M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9z"),
    Paper(
        "M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z",
        "M14 2v4a2 2 0 0 0 2 2h4",
    ),
    TextFile(
        "M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z",
        "M14 2v4a2 2 0 0 0 2 2h4", "M8 13h8", "M8 17h5",
    ),
    Type("M4 7V4h16v3", "M9 20h6", "M12 4v16"),
    Hash("M4 9h16", "M4 15h16", "M10 3L8 21", "M16 3l-2 18"),
    Trash(
        "M3 6h18", "M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6",
        "M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2",
    ),
    Plus("M5 12h14", "M12 5v14"),
    Home("M3 10l9-7 9 7v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", "M9 22V12h6v10"),
    Sliders(
        "M4 21v-7", "M4 10V3", "M12 21v-9", "M12 8V3", "M20 21v-5", "M20 12V3",
        "M1 14h6", "M9 8h6", "M17 16h6",
    ),
    Undo("M9 14L4 9l5-5", "M4 9h10.5a5.5 5.5 0 0 1 5.5 5.5 5.5 5.5 0 0 1-5.5 5.5H11"),
    Redo("M15 14l5-5-5-5", "M20 9H9.5A5.5 5.5 0 0 0 4 14.5 5.5 5.5 0 0 0 9.5 20H13"),
    Check("M20 6L9 17l-5-5"),
    Close("M18 6L6 18", "M6 6l12 12"),
}

@Composable
fun BoxIconImage(
    icon: BoxIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    strokeWidth: Float = 1.6f,
) {
    val paths = remember(icon) { icon.paths.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 24f
        scale(s, Offset.Zero) {
            paths.forEach { p ->
                drawPath(
                    p, tint,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

/** Round, borderless icon button: sinks slightly while pressed, tints softly when [active]. */
@Composable
fun BoxIconButton(
    icon: BoxIcon,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    tint: Color = LocalBoxColors.current.ink.copy(alpha = 0.85f),
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
) {
    val c = LocalBoxColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.86f else 1f, tween(80), label = "iconPress")
    Box(
        modifier
            .size(size)
            .graphicsLayer { scaleX = s; scaleY = s }
            .clip(CircleShape)
            .background(if (active) c.accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(
                interactionSource = interaction, indication = null, enabled = enabled,
                role = Role.Button, onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BoxIconImage(
            icon, (if (active) c.accent else tint).copy(alpha = if (enabled) 1f else 0.28f), size = iconSize,
        )
    }
}
