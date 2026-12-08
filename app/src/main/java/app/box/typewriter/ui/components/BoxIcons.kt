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
 * A soft, minimal line-icon set (24x24 grid, 1.8 stroke, round caps and joins, generous corner radii)
 * drawn from path data, so the whole app shares one calm look instead of the default Material glyphs.
 */
enum class BoxIcon(vararg val paths: String) {
    ArrowLeft("M14.5 5.5L8 12l6.5 6.5"),
    ChevronDown("M7.5 10l4.5 4.5 4.5-4.5"),
    Share(
        "M12 15V4", "M8.5 7.5L12 4l3.5 3.5",
        "M7 11H6.5A2.5 2.5 0 0 0 4 13.5V17.5A2.5 2.5 0 0 0 6.5 20H17.5A2.5 2.5 0 0 0 20 17.5V13.5A2.5 2.5 0 0 0 17.5 11H17",
    ),
    Eye(
        "M3 12c2-3.8 5.2-6 9-6s7 2.2 9 6c-2 3.8-5.2 6-9 6s-7-2.2-9-6z",
        "M12 9.6a2.4 2.4 0 1 0 0 4.8 2.4 2.4 0 0 0 0-4.8z",
    ),
    Pencil("M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z", "M14.5 5.5l3 3"),
    Image(
        "M6 3.5H18A2.5 2.5 0 0 1 20.5 6V18A2.5 2.5 0 0 1 18 20.5H6A2.5 2.5 0 0 1 3.5 18V6A2.5 2.5 0 0 1 6 3.5z",
        "M9 8a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3z",
        "M3.5 16l4.8-4.6a2 2 0 0 1 2.7 0L20.5 20",
    ),
    Camera(
        "M9 4.5H15L16.4 6.5H18A2.5 2.5 0 0 1 20.5 9V17.5A2.5 2.5 0 0 1 18 20H6A2.5 2.5 0 0 1 3.5 17.5V9A2.5 2.5 0 0 1 6 6.5H7.6L9 4.5z",
        "M12 9.8a3.2 3.2 0 1 0 0 6.4 3.2 3.2 0 0 0 0-6.4z",
    ),
    Sun(
        "M12 8.4a3.6 3.6 0 1 0 0 7.2 3.6 3.6 0 0 0 0-7.2z",
        "M12 3.2v1.8", "M12 19v1.8", "M3.2 12h1.8", "M19 12h1.8",
        "M5.8 5.8l1.3 1.3", "M16.9 16.9l1.3 1.3", "M5.8 18.2l1.3-1.3", "M16.9 7.1l1.3-1.3",
    ),
    Moon("M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"),
    Paper(
        "M8 3.5H13.2L19 9.3V17.5A3 3 0 0 1 16 20.5H8A3 3 0 0 1 5 17.5V6.5A3 3 0 0 1 8 3.5z",
        "M13 3.8V7.5A1.5 1.5 0 0 0 14.5 9H18.8",
    ),
    TextFile(
        "M8 3.5H13.2L19 9.3V17.5A3 3 0 0 1 16 20.5H8A3 3 0 0 1 5 17.5V6.5A3 3 0 0 1 8 3.5z",
        "M13 3.8V7.5A1.5 1.5 0 0 0 14.5 9H18.8", "M8.5 13h7", "M8.5 16.5h4.5",
    ),
    Type("M5.5 7.5V6A1 1 0 0 1 6.5 5H17.5A1 1 0 0 1 18.5 6V7.5", "M12 5v14", "M9.5 19h5"),
    Hash("M4.5 9.2h15", "M4.5 14.8h15", "M9.8 4L8.6 20", "M15.4 4l-1.2 16"),
    Trash(
        "M4.5 7h15",
        "M6.5 7l.8 11.2a2 2 0 0 0 2 1.8h5.4a2 2 0 0 0 2-1.8L17.5 7",
        "M9.5 7V5.5A1.5 1.5 0 0 1 11 4h2a1.5 1.5 0 0 1 1.5 1.5V7",
    ),
    Plus("M12 5.5v13", "M5.5 12h13"),
    Home(
        "M4 11.2l7.1-6.2a1.4 1.4 0 0 1 1.8 0L20 11.2",
        "M6 10v8A2.5 2.5 0 0 0 8.5 20.5H15.5A2.5 2.5 0 0 0 18 18V10",
        "M10 20.5v-4.5a2 2 0 0 1 4 0v4.5",
    ),
    Sliders(
        "M4 8h6", "M16 8h4", "M13 5.6a2.4 2.4 0 1 0 0 4.8 2.4 2.4 0 0 0 0-4.8z",
        "M4 16h2", "M12 16h8", "M9 13.6a2.4 2.4 0 1 0 0 4.8 2.4 2.4 0 0 0 0-4.8z",
    ),
    Undo("M9 6.5L4.8 10.7 9 14.9", "M5 10.7h9.2a4.8 4.8 0 0 1 0 9.6H11"),
    Redo("M15 6.5l4.2 4.2L15 14.9", "M19 10.7H9.8a4.8 4.8 0 0 0 0 9.6H13"),
    Check("M5.5 12.5l4.2 4.2L18.5 8"),
    Search("M11 4.5a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13z", "M16 16l4.5 4.5"),
    Grid(
        "M5.8 4H9.2A1.8 1.8 0 0 1 11 5.8V9.2A1.8 1.8 0 0 1 9.2 11H5.8A1.8 1.8 0 0 1 4 9.2V5.8A1.8 1.8 0 0 1 5.8 4z",
        "M14.8 4H18.2A1.8 1.8 0 0 1 20 5.8V9.2A1.8 1.8 0 0 1 18.2 11H14.8A1.8 1.8 0 0 1 13 9.2V5.8A1.8 1.8 0 0 1 14.8 4z",
        "M5.8 13H9.2A1.8 1.8 0 0 1 11 14.8V18.2A1.8 1.8 0 0 1 9.2 20H5.8A1.8 1.8 0 0 1 4 18.2V14.8A1.8 1.8 0 0 1 5.8 13z",
        "M14.8 13H18.2A1.8 1.8 0 0 1 20 14.8V18.2A1.8 1.8 0 0 1 18.2 20H14.8A1.8 1.8 0 0 1 13 18.2V14.8A1.8 1.8 0 0 1 14.8 13z",
    ),
    ListView(
        "M8.5 6.5H20", "M8.5 12H20", "M8.5 17.5H20",
        "M4.5 6.4v.2", "M4.5 11.9v.2", "M4.5 17.4v.2",
    ),
    Pin("M9 4.5h6l-.9 5.2 2.9 2.8H7l2.9-2.8L9 4.5z", "M12 12.5V19.5"),
    Archive(
        "M5 7.5H19A1 1 0 0 1 20 8.5V9.5A1 1 0 0 1 19 10.5H5A1 1 0 0 1 4 9.5V8.5A1 1 0 0 1 5 7.5z",
        "M5.5 10.5V17A2.5 2.5 0 0 0 8 19.5H16A2.5 2.5 0 0 0 18.5 17V10.5", "M10 14h4",
    ),
    Drop("M12 3.5s6 6.2 6 10.3a6 6 0 0 1-12 0c0-4.1 6-10.3 6-10.3z"),
    Restore("M3.5 12a8.5 8.5 0 1 0 2.6-6.1L3.5 8.5", "M3.5 3.5v5h5"),
    Copy(
        "M9.5 8H17.5A2.5 2.5 0 0 1 20 10.5V18A2.5 2.5 0 0 1 17.5 20.5H9.5A2.5 2.5 0 0 1 7 18V10.5A2.5 2.5 0 0 1 9.5 8z",
        "M5 15V6.5A2.5 2.5 0 0 1 7.5 4H15",
    ),
    Lock(
        "M6.5 10.5H17.5A1.5 1.5 0 0 1 19 12V18.5A2 2 0 0 1 17 20.5H7A2 2 0 0 1 5 18.5V12A1.5 1.5 0 0 1 6.5 10.5z",
        "M8 10.5V8a4 4 0 0 1 8 0v2.5",
    ),
    ChevronUp("M7.5 14l4.5-4.5 4.5 4.5"),
    More(
        "M12 4.9a1.1 1.1 0 1 0 0 2.2 1.1 1.1 0 0 0 0-2.2z",
        "M12 10.9a1.1 1.1 0 1 0 0 2.2 1.1 1.1 0 0 0 0-2.2z",
        "M12 16.9a1.1 1.1 0 1 0 0 2.2 1.1 1.1 0 0 0 0-2.2z",
    ),
    Checklist(
        "M4 6.2l1.4 1.4 2.4-2.6", "M11 6.5h9", "M4 12.2l1.4 1.4 2.4-2.6", "M11 12.5h9",
        "M4 18.2l1.4 1.4 2.4-2.6", "M11 18.5h9",
    ),
    Download("M12 4v11", "M8 11.5l4 4 4-4", "M5 19.5h14"),
    Upload("M12 16V5", "M8 8.5L12 5l4 3.5", "M5 19.5h14"),
    Indent("M4.5 6h15", "M11 12h8.5", "M4.5 18h15", "M4.5 9.5l3 2.5-3 2.5"),
    Outdent("M4.5 6h15", "M11 12h8.5", "M4.5 18h15", "M7.5 9.5L4.5 12l3 2.5"),
    ArrowUp("M12 19V5", "M6.5 10.5L12 5l5.5 5.5"),
    ArrowDown("M12 5v14", "M6.5 13.5L12 19l5.5-5.5"),
    Close("M6.5 6.5l11 11", "M17.5 6.5l-11 11"),
}

@Composable
fun BoxIconImage(
    icon: BoxIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    strokeWidth: Float = 1.8f,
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
    tint: Color = LocalBoxColors.current.ink.copy(alpha = 0.78f),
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
