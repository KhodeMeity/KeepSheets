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
import app.box.typewriter.data.ListMarker
import app.box.typewriter.data.PaperType
import app.box.typewriter.data.PersianFont
import app.box.typewriter.data.Settings
import app.box.typewriter.data.ThemeMode
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import app.box.typewriter.ui.components.BoxIcon
import app.box.typewriter.ui.components.BoxIconImage
import app.box.typewriter.ui.components.PinPad
import app.box.typewriter.util.AppLock
import app.box.typewriter.util.Backup
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    val scope = rememberCoroutineScope()
    // 0 = closed, 1 = choose a PIN, 2 = repeat it, 3 = enter the current PIN to switch the lock off
    var pinStep by remember { mutableStateOf(0) }
    var firstPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { Backup.export(ctx, uri) }
                    .onSuccess { Toast.makeText(ctx, "Backed up $it notes", Toast.LENGTH_LONG).show() }
                    .onFailure { Toast.makeText(ctx, "Backup failed", Toast.LENGTH_LONG).show() }
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { Backup.restore(ctx, uri) }
                    .onSuccess { Toast.makeText(ctx, "Restored $it notes", Toast.LENGTH_LONG).show() }
                    .onFailure { Toast.makeText(ctx, "This is not a valid backup", Toast.LENGTH_LONG).show() }
            }
        }
    }

    if (pinStep != 0) {
        Dialog(onDismissRequest = { pinStep = 0; firstPin = ""; pinError = false }) {
            val shape = RoundedCornerShape(26.dp)
            Box(
                Modifier
                    .clip(shape)
                    .background(c.panel)
                    .border(1.dp, c.outline, shape)
                    .padding(horizontal = 28.dp, vertical = 30.dp),
                contentAlignment = Alignment.Center,
            ) {
                PinPad(
                    title = when (pinStep) {
                        1 -> "Choose a PIN"
                        2 -> "Repeat the PIN"
                        else -> "Enter your PIN"
                    },
                    subtitle = when (pinStep) {
                        1 -> "4 digits, asked when the app opens"
                        2 -> "Type the same 4 digits again"
                        else -> "to switch the lock off"
                    },
                    error = pinError,
                    onComplete = { pin ->
                        when (pinStep) {
                            1 -> {
                                firstPin = pin
                                pinError = false
                                pinStep = 2
                            }
                            2 -> {
                                if (pin == firstPin) {
                                    val hash = AppLock.create(pin)
                                    onSettings { it.copy(pinHash = hash) }
                                    AppLock.locked = false
                                    pinStep = 0
                                    firstPin = ""
                                    pinError = false
                                } else {
                                    pinError = true
                                    firstPin = ""
                                    pinStep = 1
                                }
                            }
                            else -> {
                                val stored = settings.pinHash
                                if (stored != null && AppLock.verify(pin, stored)) {
                                    onSettings { it.copy(pinHash = null) }
                                    pinStep = 0
                                    pinError = false
                                } else {
                                    pinError = true
                                }
                            }
                        }
                    },
                )
            }
        }
    }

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
        ToggleRow("Key sounds", "A soft key click on every key", settings.sound) { v ->
            onSettings { it.copy(sound = v) }
        }
        ToggleRow("Haptics", "A tiny tick under your fingertip", settings.haptics) { v ->
            onSettings { it.copy(haptics = v) }
        }

        Section("WRITING")
        ToggleRow("Auto-list on Enter", "Enter continues a \u2022 \u25AA 1. \u2192 marker; Enter on an empty one ends the list", settings.autoList) { v ->
            onSettings { it.copy(autoList = v) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ListMarker.entries.forEach { m ->
                val sel = settings.listMarker == m
                KeyCap(selected = sel, onClick = { onSettings { it.copy(listMarker = m) } }) {
                    Text(m.glyph, fontSize = 16.sp, color = if (sel) c.onAccent else c.ink)
                    Spacer(Modifier.width(8.dp))
                    Text(m.label, fontSize = 12.sp, color = (if (sel) c.onAccent else c.ink).copy(alpha = 0.75f))
                }
            }
        }

        Section("SECURITY")
        ToggleRow("App lock", "Ask for a 4-digit PIN when the app opens", settings.pinHash != null) { v ->
            pinError = false
            firstPin = ""
            pinStep = if (v) 1 else 3
        }

        Section("BACKUP")
        ActionRow(BoxIcon.Download, "Back up notes", "Save every note and photo in one .zip file") {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
            backupLauncher.launch("KeepSheets-backup-$stamp.zip")
        }
        ActionRow(BoxIcon.Upload, "Restore from backup", "Adds the notes from a backup file") {
            restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ActionRow(icon: BoxIcon, title: String, subtitle: String, onClick: () -> Unit) {
    val c = LocalBoxColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxIconImage(icon, c.ink.copy(alpha = 0.75f), size = 22.dp)
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(title, fontSize = 15.sp, color = c.ink)
            Text(subtitle, fontSize = 12.sp, color = c.ink.copy(alpha = 0.45f))
        }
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
