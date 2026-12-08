package app.box.typewriter.ui.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.box.typewriter.BoxApp
import app.box.typewriter.data.LatinFont
import app.box.typewriter.data.PaperType
import app.box.typewriter.data.PersianFont
import app.box.typewriter.data.Settings
import app.box.typewriter.data.ThemeMode
import app.box.typewriter.ui.components.ArchedPaperShape
import app.box.typewriter.ui.components.BoxDialog
import app.box.typewriter.ui.components.BoxIcon
import app.box.typewriter.ui.components.BoxIconButton
import app.box.typewriter.ui.components.BoxIconImage
import app.box.typewriter.ui.components.BoxSheet
import app.box.typewriter.ui.components.BoxSlider
import app.box.typewriter.ui.components.BoxTextField
import app.box.typewriter.ui.components.KeyCap
import app.box.typewriter.ui.components.SheetRow
import app.box.typewriter.ui.components.ToastHost
import app.box.typewriter.ui.components.rememberToastState
import app.box.typewriter.ui.theme.LocalBoxColors
import app.box.typewriter.ui.theme.ResolvedFonts
import app.box.typewriter.ui.theme.latinFamily
import app.box.typewriter.ui.theme.persianFamily
import app.box.typewriter.ui.theme.persianInkWeight
import app.box.typewriter.ui.theme.rememberFonts
import app.box.typewriter.ui.components.LabelDialog
import app.box.typewriter.ui.components.NoteActionsSheet
import app.box.typewriter.ui.components.NoteColors
import app.box.typewriter.util.EditHistory
import app.box.typewriter.util.Exporter
import app.box.typewriter.util.KeyboardLang
import app.box.typewriter.util.PhotoFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

const val CHAR_LIMIT = 3000
private val RTL_LANGS = setOf("fa", "ar", "ur", "he")

private enum class Tray { Image, Topic, Paper, Font }
private enum class Feedback { Key, Back, Space, Return }

@Composable
fun EditorScreen(
    settings: Settings,
    onSettings: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    onOpenChecklist: (Long) -> Unit,
    vm: EditorViewModel = viewModel(),
) {
    val c = LocalBoxColors.current
    val fonts = rememberFonts(settings)
    val initial by vm.initial.collectAsState()
    val imagePath by vm.imagePath.collectAsState()
    val saved by vm.saved.collectAsState()

    DisposableEffect(Unit) { onDispose { vm.flush() } }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) vm.flush() }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val start = initial
    if (start == null) {
        Box(Modifier.fillMaxSize().background(c.desk))
    } else {
        EditorBody(start, imagePath, saved, settings, fonts, vm, onSettings, onBack, onOpenChecklist)
    }
}

@Composable
private fun EditorBody(
    initialText: String,
    imagePath: String?,
    saved: Boolean,
    settings: Settings,
    fonts: ResolvedFonts,
    vm: EditorViewModel,
    onSettings: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    onOpenChecklist: (Long) -> Unit,
) {
    val c0 = LocalBoxColors.current
    val noteColor by vm.color.collectAsState()
    val pinned by vm.pinned.collectAsState()
    // the note's colour washes the paper
    val c = remember(c0, noteColor) { c0.copy(paper = NoteColors.tint(noteColor, c0.paper, c0.dark)) }
    var labelDialog by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val app = ctx.applicationContext as BoxApp
    val density = LocalDensity.current
    val fontPx = with(density) { EDITOR_FONT_SP.sp.toPx() }
    val photoX by vm.photoX.collectAsState()
    val photoY by vm.photoY.collectAsState()
    val photoScale by vm.photoScale.collectAsState()
    val topic by vm.topic.collectAsState()
    val topics by vm.topics.collectAsState()
    var newTopicDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val toast = rememberToastState()
    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var tfv by remember { mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length))) }
    var strikeTick by remember { mutableIntStateOf(0) }
    var inner by remember { mutableIntStateOf(0) }
    var tray by remember { mutableStateOf<Tray?>(null) }
    // Existing notes open in reading mode; a blank new page opens ready to type.
    var reading by rememberSaveable { mutableStateOf(initialText.isNotBlank()) }
    val lastTray = remember { arrayOf(Tray.Font) }
    tray?.let { lastTray[0] = it }

    val measurer = rememberTextMeasurer(cacheSize = 96)
    val styles = remember(fonts, c.ink) {
        LineStyles(
            latin = TextStyle(
                fontFamily = fonts.latin, fontSize = EDITOR_FONT_SP.sp, color = c.ink, letterSpacing = 0.05.em,
            ),
            // Persian: no tracking (it would pull joined letters apart)
            persian = TextStyle(
                fontFamily = fonts.persian, fontWeight = fonts.persianWeight,
                fontSize = (EDITOR_FONT_SP * 1.05f).sp, color = c.ink, letterSpacing = 0.sp,
            ),
        )
    }
    // Direction / hint language follow the keyboard that is active right now (Persian or English...)
    var defaultRtl by remember { mutableStateOf(Locale.getDefault().language in RTL_LANGS) }
    LaunchedEffect(Unit) {
        while (true) {
            val kb = KeyboardLang.isRtl(ctx)
            if (kb != null && kb != defaultRtl) defaultRtl = kb
            kotlinx.coroutines.delay(300)
        }
    }

    val image by produceState<ImageBitmap?>(null, imagePath) {
        value = withContext(Dispatchers.IO) {
            imagePath?.let { BitmapFactory.decodeFile(it) }?.asImageBitmap()
        }
    }

    fun fire(kind: Feedback) {
        if (settings.sound) when (kind) {
            Feedback.Key -> app.sounds.key()
            Feedback.Back -> app.sounds.key(backspace = true)
            Feedback.Space -> app.sounds.space()
            Feedback.Return -> app.sounds.carriageReturn()
        }
        if (settings.haptics) when (kind) {
            Feedback.Key, Feedback.Back -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            Feedback.Space -> app.haptics.space()
            Feedback.Return -> app.haptics.carriageReturn()
        }
    }

    // A page that arrives with long lines (converted from a checklist, restored...) is wrapped once.
    var didInitialWrap by remember { mutableStateOf(false) }
    LaunchedEffect(inner) {
        if (inner > 0 && !didInitialWrap) {
            didInitialWrap = true
            val cur = tfv.text
            if (cur.isNotEmpty()) {
                val w = wrapAroundEdit(cur, tfv.selection.end, 0, cur.length, inner.toFloat(), defaultRtl) { str, rtl ->
                    naturalWidth(measurer, str, rtl, styles)
                }
                if (w.changed) {
                    tfv = TextFieldValue(w.text, TextRange(w.caret))
                    vm.onTextChanged(w.text)
                }
            }
        }
    }
    val words = remember(tfv.text) { tfv.text.split(Regex("\\s+")).count { it.isNotBlank() } }
    val history = remember { EditHistory() }
    var historyTick by remember { mutableIntStateOf(0) }
    val onType: (TextFieldValue) -> Unit = onType@{ nv ->
        val old = tfv.text
        if (nv.text == old) { // caret / selection / composition change only: honour it
            tfv = nv
            return@onType
        }
        var t = nv.text
        var caret = nv.selection.end
        if (t.length > CHAR_LIMIT) {
            t = t.take(CHAR_LIMIT)
            caret = minOf(caret, t.length)
            toast.show("Out of paper: $CHAR_LIMIT characters max")
        }
        if (t == old) { // out of paper
            tfv = TextFieldValue(old, tfv.selection)
            return@onType
        }
        val grew = t.length > old.length
        val typed: Char? = if (grew) t.getOrNull(caret - 1) else null
        history.record(
            EditHistory.Snap(old, tfv.selection.start, tfv.selection.end),
            System.currentTimeMillis(),
            merge = kotlin.math.abs(t.length - old.length) <= 1,
        )
        historyTick++

        // the span of the new text that differs from the old text (the edit may be anywhere on the page)
        val maxCommon = minOf(old.length, t.length)
        var pre = 0
        while (pre < maxCommon && old[pre] == t[pre]) pre++
        var suf = 0
        while (suf < maxCommon - pre && old[old.length - 1 - suf] == t[t.length - 1 - suf]) suf++
        val from = pre
        val to = t.length - suf

        var wrapped = false
        var outText = t
        var outCaret = caret
        if (to > from && inner > 0) {
            val w = wrapAroundEdit(t, caret, from, to, inner.toFloat(), defaultRtl) { str, rtl ->
                naturalWidth(measurer, str, rtl, styles)
            }
            if (w.changed) {
                wrapped = true
                outText = w.text
                outCaret = w.caret
            }
        }
        tfv = if (outText != nv.text) TextFieldValue(outText, TextRange(outCaret)) else nv
        vm.onTextChanged(outText)
        if (grew) strikeTick++
        fire(
            when {
                typed == '\n' || wrapped -> Feedback.Return
                typed == ' ' -> Feedback.Space
                grew -> Feedback.Key
                else -> Feedback.Back
            },
        )
    }

    // --- selection actions (copy / cut / paste / select all) --------------------------------------
    val clipboard = remember { ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
    val doCopy: () -> Unit = {
        val sel = tfv.selection
        if (!sel.collapsed) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Keep Sheets", tfv.text.substring(sel.min, sel.max)))
            tfv = TextFieldValue(tfv.text, TextRange(sel.max))
            toast.show("Copied")
        }
    }
    val doCut: () -> Unit = {
        val sel = tfv.selection
        if (!sel.collapsed) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Keep Sheets", tfv.text.substring(sel.min, sel.max)))
            onType(TextFieldValue(tfv.text.removeRange(sel.min, sel.max), TextRange(sel.min)))
        }
    }
    val doPaste: () -> Unit = {
        val clip = clipboard.primaryClip
        val pasted = if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(ctx)?.toString()
        } else {
            null
        }
        if (!pasted.isNullOrEmpty()) {
            val sel = tfv.selection
            val merged = tfv.text.replaceRange(sel.min, sel.max, pasted)
            onType(TextFieldValue(merged, TextRange(sel.min + pasted.length)))
        }
    }
    val doUndo: () -> Unit = {
        val sn = history.undo(EditHistory.Snap(tfv.text, tfv.selection.start, tfv.selection.end))
        if (sn != null) {
            tfv = TextFieldValue(sn.text, TextRange(sn.start, sn.end))
            vm.onTextChanged(sn.text)
            historyTick++
        }
    }
    val doRedo: () -> Unit = {
        val sn = history.redo(EditHistory.Snap(tfv.text, tfv.selection.start, tfv.selection.end))
        if (sn != null) {
            tfv = TextFieldValue(sn.text, TextRange(sn.start, sn.end))
            vm.onTextChanged(sn.text)
            historyTick++
        }
    }
    val doSelectAll: () -> Unit = {
        tfv = TextFieldValue(tfv.text, TextRange(0, tfv.text.length))
    }
    val onToggleReading: () -> Unit = {
        if (!reading) tfv = TextFieldValue(tfv.text, TextRange(tfv.text.length))
        reading = !reading
    }

    // --- photo pickers -------------------------------------------------------------------------
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) vm.attachImage(uri)
    }
    val cameraFile = remember { File(ctx.cacheDir, "camera/capture.jpg") }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) vm.attachImage(Uri.fromFile(cameraFile))
    }

    // --- sharing -------------------------------------------------------------------------------
    val shareText: () -> Unit = {
        if (tfv.text.isBlank()) toast.show("Nothing typed yet.")
        else Exporter.shareText(ctx, tfv.text)
    }
    val shareImage: () -> Unit = {
        if (tfv.text.isBlank() && imagePath == null) {
            toast.show("Nothing typed yet.")
        } else {
            scope.launch {
                runCatching {
                    val f = Exporter.renderPng(
                        ctx, tfv.text, imagePath, c, fonts, settings.grain,
                        refRatio = if (inner > 0) fontPx / inner else 0f,
                        photoX = photoX, photoY = photoY, photoScale = photoScale, defaultRtl = defaultRtl,
                    )
                    Exporter.share(ctx, f, "image/png")
                }.onFailure { toast.show("Could not render the image.") }
            }
        }
    }

    BackHandler(enabled = tray != null) { tray = null }
    LaunchedEffect(reading) {
        if (reading) {
            tray = null
            focusManager.clearFocus()
            keyboard?.hide()
        } else {
            kotlinx.coroutines.delay(350)
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    if (newTopicDialog) {
        var name by remember { mutableStateOf("") }
        val nameFocus = remember { FocusRequester() }
        val closeDialog: () -> Unit = {
            newTopicDialog = false
            scope.launch {
                kotlinx.coroutines.delay(250)
                runCatching { focusRequester.requestFocus() }
                keyboard?.show()
            }
        }
        val save: () -> Unit = {
            vm.setTopic(name)
            closeDialog()
        }
        BoxDialog(
            onDismiss = closeDialog,
            title = "New topic",
            message = "Group notes under a short name.",
            confirmLabel = "Save",
            dismissLabel = "Cancel",
            onConfirm = save,
        ) {
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(120)
                runCatching { nameFocus.requestFocus() }
            }
            BoxTextField(
                value = name,
                onValueChange = { if (it.length <= 24) name = it },
                placeholder = "e.g. Ideas",
                focusRequester = nameFocus,
                onDone = save,
            )
        }
    }

    val paperShape = remember { ArchedPaperShape() }
    var shareSheet by remember { mutableStateOf(false) }
    if (shareSheet) {
        NoteActionsSheet(
            onDismiss = { shareSheet = false },
            pinned = pinned,
            color = noteColor,
            onPin = { shareSheet = false; vm.togglePin() },
            onColor = { vm.setColor(it) },
            onLabel = { shareSheet = false; labelDialog = true },
            onDuplicate = { shareSheet = false; vm.duplicateThen { toast.show("Copy created") } },
            onArchive = { shareSheet = false; vm.archiveThen(onBack) },
            onTrash = { shareSheet = false; vm.trashThen(onBack) },
            top = {
                SheetRow(BoxIcon.TextFile, "Text file", "The whole note as plain .txt") {
                    shareSheet = false
                    shareText()
                }
                SheetRow(BoxIcon.Image, "Picture", "The page as a .png, paper and photo included") {
                    shareSheet = false
                    shareImage()
                }
                SheetRow(BoxIcon.Paper, "PDF", "A4 pages, Persian and English") {
                    shareSheet = false
                    if (tfv.text.isBlank()) toast.show("Nothing typed yet.") else Exporter.sharePdf(ctx, tfv.text)
                }
                SheetRow(BoxIcon.TextFile, "Markdown (.md)", "First line becomes the heading") {
                    shareSheet = false
                    if (tfv.text.isBlank()) toast.show("Nothing typed yet.")
                    else Exporter.shareMarkdown(ctx, tfv.text, isList = false)
                }
                SheetRow(BoxIcon.Checklist, "Convert to checklist", "Every line becomes an item") {
                    shareSheet = false
                    vm.convertToChecklistThen(onOpenChecklist)
                }
            },
        )
    }
    if (labelDialog) {
        LabelDialog(
            topics = topics,
            current = topic,
            onDismiss = { labelDialog = false },
            onPick = { vm.setTopic(it) },
        )
    }

    Box(Modifier.fillMaxSize().background(c.desk)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
        ) {
            EditorTopBar(
                count = tfv.text.length, words = words, fonts = fonts, topic = topic,
                reading = reading, onToggleReading = onToggleReading,
                canUndo = historyTick >= 0 && history.canUndo, canRedo = historyTick >= 0 && history.canRedo,
                onUndo = doUndo, onRedo = doRedo,
                onBack = onBack, onShare = { shareSheet = true },
            )

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .shadow(8.dp, paperShape)
                    .clip(paperShape)
                    .background(c.paper),
            ) {
                if (reading) {
                    ReadingPaper(
                        text = tfv.text, colors = c, grain = settings.grain, styles = styles, measurer = measurer,
                        image = image, photoX = photoX, photoY = photoY, photoScale = photoScale,
                        defaultRtl = defaultRtl,
                        onInnerWidth = { inner = it },
                        onCopy = { str ->
                            clipboard.setPrimaryClip(ClipData.newPlainText("Keep Sheets", str))
                            toast.show("Copied")
                        },
                        onOpenLink = { uri ->
                            runCatching {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }.onFailure { toast.show("Nothing can open this link") }
                        },
                    )
                } else {
                    TypewriterPaper(
                        text = tfv.text, selection = tfv.selection,
                        colors = c, grain = settings.grain, styles = styles, measurer = measurer,
                        image = image, photoX = photoX, photoY = photoY, photoScale = photoScale,
                        onPhotoMove = { x, y -> vm.movePhoto(x, y) },
                        strikeTick = strikeTick, charCount = tfv.text.length, limit = CHAR_LIMIT,
                        saved = saved, defaultRtl = defaultRtl,
                        onInnerWidth = { inner = it },
                        onTap = {
                            runCatching { focusRequester.requestFocus() }
                            keyboard?.show()
                        },
                        onPlaceCaret = { off -> tfv = TextFieldValue(tfv.text, TextRange(off)) },
                        onSelect = { a, b -> tfv = TextFieldValue(tfv.text, TextRange(a, b)) },
                        onLongPress = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                    )
                    // Invisible input sink: the IME talks to this, the paper does the drawing.
                    BasicTextField(
                        value = tfv,
                        onValueChange = onType,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(1.dp)
                            .alpha(0f)
                            .focusRequester(focusRequester),
                        textStyle = TextStyle(color = Color.Transparent),
                        cursorBrush = SolidColor(Color.Transparent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Text,
                        ),
                    )
                }
            }

            AnimatedVisibility(
                visible = !reading && !tfv.selection.collapsed,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                SelectionBar(onCopy = doCopy, onCut = doCut, onPaste = doPaste, onSelectAll = doSelectAll)
            }

            AnimatedVisibility(
                visible = tray != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                val trayShape = RoundedCornerShape(22.dp)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 4.dp)
                        .clip(trayShape)
                        .background(c.panel)
                        .border(1.dp, c.outline, trayShape),
                ) {
                    when (tray ?: lastTray[0]) {
                        Tray.Font -> FontTray(settings, onSettings)
                        Tray.Paper -> PaperTray(settings, onSettings)
                        Tray.Topic -> TopicTray(
                            current = topic, topics = topics,
                            onPick = { vm.setTopic(it) },
                            onNew = { newTopicDialog = true },
                        )
                        Tray.Image -> ImageTray(
                            hasImage = imagePath != null,
                            scale = photoScale ?: PhotoFrame.WIDTH_FRAC,
                            onScale = { vm.setPhotoScale(it) },
                            onGallery = {
                                pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onCamera = {
                                cameraFile.parentFile?.mkdirs()
                                runCatching { cameraFile.createNewFile() }
                                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", cameraFile)
                                takePhoto.launch(uri)
                            },
                            onRemove = { vm.removeImage() },
                        )
                    }
                }
            }

            KeyboardToolbar(
                tray = tray,
                dark = c.dark,
                reading = reading,
                onHideKeyboard = {
                    tray = null
                    focusManager.clearFocus()
                    keyboard?.hide()
                },
                onToggle = { t -> tray = if (tray == t) null else t },
                onToggleTheme = {
                    onSettings { it.copy(themeMode = if (c.dark) ThemeMode.Day else ThemeMode.Night) }
                },
            )
        }

        ToastHost(
            toast,
            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 62.dp),
        )
    }
}

// ---------------------------------------------------------------------------------------------------
// Top bar
// ---------------------------------------------------------------------------------------------------

@Composable
private fun EditorTopBar(
    count: Int,
    words: Int,
    fonts: ResolvedFonts,
    topic: String?,
    reading: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleReading: () -> Unit,
    onBack: () -> Unit,
    onShare: () -> Unit,
) {
    val c = LocalBoxColors.current
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxIconButton(BoxIcon.ArrowLeft, "Back", onBack)
        if (!reading) {
            BoxIconButton(BoxIcon.Undo, "Undo", onUndo, enabled = canUndo, size = 40.dp, iconSize = 20.dp)
            BoxIconButton(BoxIcon.Redo, "Redo", onRedo, enabled = canRedo, size = 40.dp, iconSize = 20.dp)
        }
        Box(Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.CenterEnd) {
            if (!topic.isNullOrBlank()) {
                val rtl = firstStrongRtl(topic) == true
                Text(
                    text = "#$topic",
                    fontFamily = if (rtl) fonts.persian else fonts.latin,
                    fontWeight = if (rtl) fonts.persianWeight else null,
                    fontSize = 14.sp,
                    color = c.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = String.format(Locale.US, "%,d w \u00B7 %,d/%,d", words, count, CHAR_LIMIT),
            fontFamily = fonts.chrome,
            fontSize = 12.sp,
            color = if (count >= CHAR_LIMIT * 0.9f) c.accent else c.ink.copy(alpha = 0.7f),
        )
        BoxIconButton(
            if (reading) BoxIcon.Pencil else BoxIcon.Eye,
            if (reading) "Edit" else "Read",
            onToggleReading,
        )
        BoxIconButton(BoxIcon.More, "More", onShare)
    }
}

// ---------------------------------------------------------------------------------------------------
// Floating toolbar + trays (trays are plain layout, not popups, so the keyboard keeps focus)
// ---------------------------------------------------------------------------------------------------

@Composable
private fun KeyboardToolbar(
    tray: Tray?,
    dark: Boolean,
    reading: Boolean,
    onHideKeyboard: () -> Unit,
    onToggle: (Tray) -> Unit,
    onToggleTheme: () -> Unit,
) {
    val c = LocalBoxColors.current
    val pill = RoundedCornerShape(30.dp)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(10.dp, pill)
                .clip(pill)
                .background(c.panel)
                .border(1.dp, c.outline, pill)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!reading) {
                BoxIconButton(BoxIcon.ChevronDown, "Hide keyboard", onHideKeyboard, size = 48.dp)
                BoxIconButton(BoxIcon.Image, "Photo", { onToggle(Tray.Image) }, active = tray == Tray.Image, size = 48.dp)
            }
            BoxIconButton(BoxIcon.Hash, "Topic", { onToggle(Tray.Topic) }, active = tray == Tray.Topic, size = 48.dp)
            BoxIconButton(BoxIcon.Paper, "Paper", { onToggle(Tray.Paper) }, active = tray == Tray.Paper, size = 48.dp)
            BoxIconButton(BoxIcon.Type, "Typeface", { onToggle(Tray.Font) }, active = tray == Tray.Font, size = 48.dp)
            BoxIconButton(
                if (dark) BoxIcon.Sun else BoxIcon.Moon, "Day / night", onToggleTheme, size = 48.dp,
            )
        }
    }
}

@Composable
private fun SelectionBar(onCopy: () -> Unit, onCut: () -> Unit, onPaste: () -> Unit, onSelectAll: () -> Unit) {
    val c = LocalBoxColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(c.panel)
            .border(1.dp, c.outline, RoundedCornerShape(22.dp))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KeyCap(selected = false, onClick = onCopy) { Text("Copy", fontSize = 14.sp, color = c.ink) }
        KeyCap(selected = false, onClick = onCut) { Text("Cut", fontSize = 14.sp, color = c.ink) }
        KeyCap(selected = false, onClick = onPaste) { Text("Paste", fontSize = 14.sp, color = c.ink) }
        KeyCap(selected = false, onClick = onSelectAll) { Text("Select all", fontSize = 14.sp, color = c.ink) }
    }
}

@Composable
private fun TrayRow(content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun FontTray(settings: Settings, onSettings: ((Settings) -> Settings) -> Unit) {
    val c = LocalBoxColors.current
    val ctx = LocalContext.current
    TrayRow {
        LatinFont.entries.forEach { f ->
            val family = remember(f) { latinFamily(ctx, f) }
            val sel = settings.latinFont == f
            KeyCap(selected = sel, onClick = { onSettings { it.copy(latinFont = f) } }) {
                Text(f.label, fontFamily = family, fontSize = 14.sp, color = if (sel) c.onAccent else c.ink)
            }
        }
        Box(Modifier.width(1.dp).height(28.dp).background(c.outline))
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
}

@Composable
private fun TopicTray(
    current: String?,
    topics: List<String>,
    onPick: (String?) -> Unit,
    onNew: () -> Unit,
) {
    val c = LocalBoxColors.current
    val all = remember(topics, current) { (topics + listOfNotNull(current)).distinct() }
    TrayRow {
        KeyCap(selected = false, onClick = onNew) {
            Text("+ New topic", fontSize = 14.sp, color = c.ink)
        }
        if (current != null) {
            KeyCap(selected = false, onClick = { onPick(null) }) {
                Text("No topic", fontSize = 14.sp, color = c.ink)
            }
        }
        all.forEach { t ->
            val sel = t == current
            KeyCap(selected = sel, onClick = { onPick(t) }) {
                Text(t, fontSize = 14.sp, color = if (sel) c.onAccent else c.ink)
            }
        }
    }
}

@Composable
private fun PaperTray(settings: Settings, onSettings: ((Settings) -> Settings) -> Unit) {
    val c = LocalBoxColors.current
    TrayRow {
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
        KeyCap(selected = settings.grain, onClick = { onSettings { it.copy(grain = !it.grain) } }) {
            Text("Grain", fontSize = 14.sp, color = if (settings.grain) c.onAccent else c.ink)
        }
    }
}

@Composable
private fun ImageTray(
    hasImage: Boolean,
    scale: Float,
    onScale: (Float) -> Unit,
    onGallery: () -> Unit,
    onCamera: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = LocalBoxColors.current
    TrayRow {
        KeyCap(selected = false, onClick = onGallery) {
            BoxIconImage(BoxIcon.Image, c.ink, size = 18.dp)
            Spacer(Modifier.width(8.dp))
            Text("Gallery", fontSize = 14.sp, color = c.ink)
        }
        KeyCap(selected = false, onClick = onCamera) {
            BoxIconImage(BoxIcon.Camera, c.ink, size = 18.dp)
            Spacer(Modifier.width(8.dp))
            Text("Camera", fontSize = 14.sp, color = c.ink)
        }
        if (hasImage) {
            KeyCap(selected = false, onClick = onRemove) {
                BoxIconImage(BoxIcon.Trash, c.ink, size = 18.dp)
                Spacer(Modifier.width(8.dp))
                Text("Remove photo", fontSize = 14.sp, color = c.ink)
            }
            Text("Size", fontSize = 12.sp, color = c.ink.copy(alpha = 0.6f))
            BoxSlider(
                value = scale.coerceIn(PhotoFrame.MIN_SCALE, PhotoFrame.MAX_SCALE),
                onValueChange = onScale,
                range = PhotoFrame.MIN_SCALE..PhotoFrame.MAX_SCALE,
                modifier = Modifier.width(170.dp),
            )
            Text(
                "Drag the photo on the page to move it",
                fontSize = 12.sp, color = c.ink.copy(alpha = 0.5f),
            )
        }
    }
}
