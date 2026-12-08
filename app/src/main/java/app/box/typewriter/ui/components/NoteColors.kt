package app.box.typewriter.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** The note colours (index 0 = no colour). A note card / page is tinted with a soft wash of its colour. */
object NoteColors {
    val names = listOf(
        "Default", "Red", "Orange", "Yellow", "Green", "Teal", "Blue", "Purple", "Pink", "Brown", "Gray",
    )
    private val base = listOf(
        0L, 0xFFE57373, 0xFFFFB74D, 0xFFFFD54F, 0xFF81C784, 0xFF4DB6AC,
        0xFF64B5F6, 0xFFBA68C8, 0xFFF06292, 0xFFA1887F, 0xFF90A4AE,
    )
    val count: Int get() = base.size

    fun base(index: Int): Color? = if (index in 1 until base.size) Color(base[index]) else null

    /** [bg] washed with the colour; unchanged for the default colour. */
    fun tint(index: Int, bg: Color, dark: Boolean): Color {
        val b = base(index) ?: return bg
        return lerp(bg, b, if (dark) 0.28f else 0.42f)
    }
}
