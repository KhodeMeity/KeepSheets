package app.box.typewriter.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.box.typewriter.data.LatinFont
import app.box.typewriter.data.PaperType
import app.box.typewriter.data.PersianFont
import app.box.typewriter.data.Settings
import app.box.typewriter.data.ThemeMode
import app.box.typewriter.ui.components.BoxToggle
import app.box.typewriter.ui.components.KeyCap
import app.box.typewriter.ui.theme.LocalBoxColors
import app.box.typewriter.ui.theme.ResolvedFonts
import app.box.typewriter.ui.theme.latinFamily
import app.box.typewriter.ui.theme.persianFamily
import app.box.typewriter.ui.theme.persianInkWeight
import app.box.typewriter.util.PaperGrain
import androidx.compose.foundation.Canvas

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    settings: Settings,
    fonts: ResolvedFonts,
    onSettings: ((Settings) -> Settings) -> Unit,
) {
    val c = LocalBoxColors.current
    val ctx = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "STUDIO", fontFamily = fonts.chrome, fontWeight = FontWeight.Bold,
            fontSize = 30.sp, letterSpacing = 0.18.em, color = c.ink,
        )
        Text(
            "Tune the machine.", fontFamily = fonts.chrome, fontSize = 13.sp,
            letterSpacing = 0.05.em, color = c.ink.copy(alpha = 0.42f),
        )
        Spacer(Modifier.height(8.dp))

        // live preview sheet
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.paper)
                .border(1.dp, c.outline, RoundedCornerShape(16.dp)),
        ) {
            if (settings.grain) {
                val brush = remember(c.dark) { PaperGrain.brush(c.dark) }
                Canvas(Modifier.matchParentSize()) { drawRect(brush) }
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "The quick brown fox types again.",
                    fontFamily = fonts.latin, fontSize = 17.sp, letterSpacing = 0.05.em, color = c.ink,
                )
                Text(
                    "این یک یادداشت با ماشین تحریر است.",
                    modifier = Modifier.fillMaxWidth(),
                    fontFamily = fonts.persian, fontWeight = fonts.persianWeight,
                    fontSize = 18.sp, color = c.ink,
                    style = androidx.compose.ui.text.TextStyle(textDirection = TextDirection.Rtl, textAlign = TextAlign.Start),
                )
            }
        }

        Section("THEME")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ThemeMode.entries.forEach { m ->
                val sel = settings.themeMode == m
                KeyCap(selected = sel, onClick = { onSettings { it.copy(themeMode = m) } }) {
                    Text(m.label, fontSize = 14.sp, color = if (sel) c.onAccent else c.ink)
                }
            }
        }

        Section("PAPER")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PaperType.entries.forEach { p ->
                val sel = settings.paper == p
                KeyCap(selected = sel, onClick = { onSettings { it.copy(paper = p) } }) {
                    Box(
                        Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(if (c.dark) p.night else p.day))
                            .border(1.dp, c.metalEdge, CircleShape),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(p.label, fontSize = 14.sp, color = if (sel) c.onAccent else c.ink)
                }
            }
        }
        ToggleRow("Paper grain", "A fine fibre texture on the sheet", settings.grain) { v ->
            onSettings { it.copy(grain = v) }
        }

        Section("LATIN TYPEFACE")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LatinFont.entries.forEach { f ->
                val family = remember(f) { latinFamily(ctx, f) }
                val sel = settings.latinFont == f
                KeyCap(selected = sel, onClick = { onSettings { it.copy(latinFont = f) } }) {
                    Text(f.label, fontFamily = family, fontSize = 14.sp, color = if (sel) c.onAccent else c.ink)
                }
            }
        }

        Section("PERSIAN TYPEFACE")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PersianFont.entries.forEach { f ->
                val family = remember(f) { persianFamily(f) }
                val sel = settings.persianFont == f
                KeyCap(selected = sel, onClick = { onSettings { it.copy(persianFont = f) } }) {
                    Text(f.label, fontSize = 12.sp, color = (if (sel) c.onAccent else c.ink).copy(alpha = 0.75f))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "سلام", fontFamily = family, fontWeight = persianInkWeight(f),
                        fontSize = 16.sp, color = if (sel) c.onAccent else c.ink,
                    )
                }
            }
        }

        Section("FEEDBACK")
        ToggleRow("Key sounds", "Clack, thud and the carriage bell", settings.sound) { v ->
            onSettings { it.copy(sound = v) }
        }
        ToggleRow("Haptics", "A tiny tick under your fingertip", settings.haptics) { v ->
            onSettings { it.copy(haptics = v) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Section(title: String) {
    val c = LocalBoxColors.current
    Spacer(Modifier.height(10.dp))
    Text(
        title, fontSize = 11.sp, letterSpacing = 0.25.em,
        color = c.ink.copy(alpha = 0.45f), fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalBoxColors.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = c.ink)
            Text(subtitle, fontSize = 12.sp, color = c.ink.copy(alpha = 0.45f))
        }
        BoxToggle(checked = checked, onCheckedChange = onChange)
    }
}
