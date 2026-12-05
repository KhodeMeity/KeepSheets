package app.box.typewriter.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import app.box.typewriter.data.PaperType

@Immutable
data class BoxColors(
    val dark: Boolean,
    val desk: Color,
    val paper: Color,
    val ink: Color,
    val inkFaint: Color,
    val panel: Color,
    val outline: Color,
    val metalHi: Color,
    val metalLo: Color,
    val metalEdge: Color,
    val rodHi: Color,
    val rodMid: Color,
    val rodLo: Color,
    val accent: Color,
    val onAccent: Color,
    val keyFace: Color,
    val keySide: Color,
    val ledAmber: Color,
    val ledGreen: Color,
    val ledRed: Color,
    val ledOff: Color,
    val spotlight: Color,
)

val LocalBoxColors = staticCompositionLocalOf<BoxColors> { error("BoxTheme missing") }

fun boxColors(dark: Boolean, paper: PaperType): BoxColors =
    if (!dark) {
        val ink = Color(0xFF2B2B2B)
        BoxColors(
            dark = false,
            desk = Color(0xFFDDD8CC),
            paper = Color(paper.day),
            ink = ink,
            inkFaint = ink.copy(alpha = 0.38f),
            panel = Color(0xFFEBE7DC),
            outline = Color(0x22000000),
            metalHi = Color(0xFFD9D4C9),
            metalLo = Color(0xFF9C968A),
            metalEdge = Color(0xFF6F6A60),
            rodHi = Color(0xFF5E5E66),
            rodMid = Color(0xFF2B2B30),
            rodLo = Color(0xFF141416),
            accent = Color(0xFFB5532D),
            onAccent = Color(0xFFFFF8F0),
            keyFace = Color(0xFFF3EFE5),
            keySide = Color(0xFFB4AE9F),
            ledAmber = Color(0xFFE59A2E),
            ledGreen = Color(0xFF5FA05A),
            ledRed = Color(0xFFD0432F),
            ledOff = Color(0xFF6C675D),
            spotlight = Color(0xFFFFC27A),
        )
    } else {
        val ink = Color(0xFFE8E6E1)
        BoxColors(
            dark = true,
            desk = Color(0xFF0B0B0C),
            paper = Color(paper.night),
            ink = ink,
            inkFaint = ink.copy(alpha = 0.34f),
            panel = Color(0xFF141416),
            outline = Color(0x22FFFFFF),
            metalHi = Color(0xFF5A5A61),
            metalLo = Color(0xFF303035),
            metalEdge = Color(0xFF1A1A1D),
            rodHi = Color(0xFF6E6E77),
            rodMid = Color(0xFF36363C),
            rodLo = Color(0xFF0C0C0E),
            accent = Color(0xFFE0A15A),
            onAccent = Color(0xFF1B1208),
            keyFace = Color(0xFF2A2A2F),
            keySide = Color(0xFF070708),
            ledAmber = Color(0xFFFFB347),
            ledGreen = Color(0xFF7BD389),
            ledRed = Color(0xFFFF5A47),
            ledOff = Color(0xFF3A3A3F),
            spotlight = Color(0xFFFFC27A),
        )
    }

@Composable
fun BoxTheme(dark: Boolean, paper: PaperType, content: @Composable () -> Unit) {
    val c = boxColors(dark, paper)
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.accent, onPrimary = c.onAccent,
            background = c.desk, onBackground = c.ink,
            surface = c.panel, onSurface = c.ink,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = c.onAccent,
            background = c.desk, onBackground = c.ink,
            surface = c.panel, onSurface = c.ink,
        )
    }
    CompositionLocalProvider(LocalBoxColors provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
