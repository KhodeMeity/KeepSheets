package app.box.typewriter.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.box.typewriter.ui.components.BoxIcon
import app.box.typewriter.ui.components.BoxIconButton
import app.box.typewriter.ui.components.BoxIconImage
import app.box.typewriter.ui.components.LabelChip
import app.box.typewriter.ui.components.LabelDialog
import app.box.typewriter.ui.components.NoteActionsSheet
import app.box.typewriter.ui.components.NoteColors
import app.box.typewriter.ui.components.SheetRow
import app.box.typewriter.ui.components.ToastHost
import app.box.typewriter.ui.components.rememberToastState
import app.box.typewriter.ui.theme.LocalBoxColors
import app.box.typewriter.ui.theme.ResolvedFonts
import app.box.typewriter.util.CheckItem
import app.box.typewriter.util.ChecklistFormat
import app.box.typewriter.util.Exporter

@Composable
fun ChecklistScreen(
    fonts: ResolvedFonts,
    onBack: () -> Unit,
    onOpenText: (Long) -> Unit,
    vm: ChecklistViewModel = viewModel(),
) {
    val c0 = LocalBoxColors.current
    val color = vm.color
    val c = remember(c0, color) { c0.copy(paper = NoteColors.tint(color, c0.paper, c0.dark)) }
    val ctx = LocalContext.current
    val toast = rememberToastState()
    val topics by vm.topics.collectAsState()
    var actions by remember { mutableStateOf(false) }
    var labelDialog by remember { mutableStateOf(false) }
    var focusedId by remember { mutableStateOf<Long?>(null) }
    var pendingFocus by remember { mutableStateOf<Long?>(null) }

    DisposableEffect(Unit) { onDispose { vm.flush() } }
    BackHandler(enabled = actions) { actions = false }

    val active = vm.items.filter { !it.done }
    val done = vm.items.filter { it.done }

    CompositionLocalProvider(LocalBoxColors provides c) {
        Box(Modifier.fillMaxSize().background(c.desk)) {
            Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
                Row(
                    Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BoxIconButton(BoxIcon.ArrowLeft, "Back", onBack)
                    Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterEnd) {
                        if (!vm.topic.isNullOrBlank()) {
                            Text("#${vm.topic}", fontSize = 14.sp, color = c.accent, maxLines = 1)
                        }
                    }
                    BoxIconButton(BoxIcon.More, "More", { actions = true })
                }

                val shape = RoundedCornerShape(22.dp)
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                        .clip(shape)
                        .background(c.paper)
                        .border(1.dp, c.outline, shape),
                ) {
                    if (vm.loaded) {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                        ) {
                            item(key = "title") {
                                TitleField(vm.title, fonts) { vm.updateTitle(it) }
                            }
                            items(active, key = { it.id }) { item ->
                                ChecklistRow(
                                    item = item,
                                    fonts = fonts,
                                    focused = focusedId == item.id,
                                    requestFocus = pendingFocus == item.id,
                                    canUp = active.firstOrNull()?.id != item.id,
                                    canDown = active.lastOrNull()?.id != item.id,
                                    onFocus = { focusedId = item.id },
                                    onFocusConsumed = { pendingFocus = null },
                                    onText = { vm.setText(item.id, it) },
                                    onToggle = { vm.toggle(item.id) },
                                    onNext = { pendingFocus = vm.addAfter(item.id) },
                                    onUp = { vm.move(item.id, -1) },
                                    onDown = { vm.move(item.id, 1) },
                                    onIndent = { vm.setIndent(item.id, 1) },
                                    onOutdent = { vm.setIndent(item.id, 0) },
                                    onDelete = { vm.remove(item.id) },
                                )
                            }
                            item(key = "add") {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { pendingFocus = vm.addAfter(null) }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BoxIconImage(BoxIcon.Plus, c.ink.copy(alpha = 0.5f), size = 22.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text("List item", fontSize = 16.sp, color = c.ink.copy(alpha = 0.45f))
                                }
                            }
                            if (done.isNotEmpty()) {
                                item(key = "doneHeader") {
                                    Row(
                                        Modifier.fillMaxWidth().padding(top = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        BoxIconButton(
                                            if (vm.showDone) BoxIcon.ChevronDown else BoxIcon.ChevronUp,
                                            if (vm.showDone) "Hide completed" else "Show completed",
                                            { vm.showDone = !vm.showDone },
                                            size = 40.dp, iconSize = 20.dp,
                                        )
                                        Text(
                                            "${done.size} completed", fontSize = 13.sp,
                                            color = c.ink.copy(alpha = 0.55f), modifier = Modifier.weight(1f),
                                        )
                                        LabelChip("Uncheck all", false) { vm.uncheckAll() }
                                        LabelChip("Delete", false) { vm.deleteDone() }
                                    }
                                }
                                if (vm.showDone) {
                                    items(done, key = { it.id }) { item ->
                                        ChecklistRow(
                                            item = item, fonts = fonts, focused = false, requestFocus = false,
                                            canUp = false, canDown = false,
                                            onFocus = {}, onFocusConsumed = {},
                                            onText = { vm.setText(item.id, it) },
                                            onToggle = { vm.toggle(item.id) },
                                            onNext = {}, onUp = {}, onDown = {}, onIndent = {}, onOutdent = {},
                                            onDelete = { vm.remove(item.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            ToastHost(toast, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 62.dp))
        }

        if (actions) {
            NoteActionsSheet(
                onDismiss = { actions = false },
                pinned = vm.pinned,
                color = vm.color,
                onPin = { actions = false; vm.togglePin() },
                onColor = { vm.changeColor(it) },
                onLabel = { actions = false; labelDialog = true },
                onDuplicate = { actions = false; vm.duplicateThen { toast.show("Copy created") } },
                onArchive = { actions = false; vm.archiveThen(onBack) },
                onTrash = { actions = false; vm.trashThen(onBack) },
                top = {
                    SheetRow(BoxIcon.TextFile, "Share as text") {
                        actions = false
                        Exporter.shareText(ctx, ChecklistFormat.toPlainText(vm.serialized()))
                    }
                    SheetRow(BoxIcon.Paper, "Markdown (.md)") {
                        actions = false
                        Exporter.shareMarkdown(ctx, vm.serialized(), isList = true)
                    }
                    SheetRow(BoxIcon.Paper, "PDF") {
                        actions = false
                        Exporter.sharePdf(ctx, ChecklistFormat.toPlainText(vm.serialized()))
                    }
                    SheetRow(BoxIcon.Pencil, "Convert to text note", "Back to a typewriter page") {
                        actions = false
                        vm.convertToTextThen { id -> if (id > 0) onOpenText(id) else onBack() }
                    }
                },
            )
        }
        if (labelDialog) {
            LabelDialog(
                topics = topics,
                current = vm.topic,
                onDismiss = { labelDialog = false },
                onPick = { vm.changeTopic(it) },
            )
        }
    }
}

@Composable
private fun TitleField(value: String, fonts: ResolvedFonts, onChange: (String) -> Unit) {
    val c = LocalBoxColors.current
    val rtl = firstStrongRtl(value) == true
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = TextStyle(
            color = c.ink, fontSize = 22.sp,
            fontFamily = if (rtl) fonts.persian else fonts.latin,
            fontWeight = if (rtl) fonts.persianWeight else null,
            textDirection = TextDirection.Content, textAlign = TextAlign.Start,
        ),
        cursorBrush = SolidColor(c.accent),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text("Title", fontSize = 22.sp, color = c.ink.copy(alpha = 0.35f))
                inner()
            }
        },
    )
}

@Composable
private fun CheckBox(checked: Boolean, onClick: () -> Unit) {
    val c = LocalBoxColors.current
    val shape = RoundedCornerShape(7.dp)
    Box(
        Modifier
            .size(24.dp)
            .clip(shape)
            .background(if (checked) c.accent else Color.Transparent)
            .border(1.6.dp, if (checked) c.accent else c.ink.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) BoxIconImage(BoxIcon.Check, c.onAccent, size = 16.dp, strokeWidth = 2.4f)
    }
}

@Composable
private fun ChecklistRow(
    item: CheckItem,
    fonts: ResolvedFonts,
    focused: Boolean,
    requestFocus: Boolean,
    canUp: Boolean,
    canDown: Boolean,
    onFocus: () -> Unit,
    onFocusConsumed: () -> Unit,
    onText: (String) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onIndent: () -> Unit,
    onOutdent: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = LocalBoxColors.current
    val fr = remember { FocusRequester() }
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            runCatching { fr.requestFocus() }
            onFocusConsumed()
        }
    }
    val rtl = firstStrongRtl(item.text) == true
    Column(Modifier.padding(start = (item.indent * 26).dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CheckBox(item.done, onToggle)
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = item.text,
                onValueChange = { t ->
                    if ('\n' in t) {          // Enter = next item
                        onText(t.replace("\n", ""))
                        onNext()
                    } else {
                        onText(t)
                    }
                },
                textStyle = TextStyle(
                    color = c.ink.copy(alpha = if (item.done) 0.5f else 1f),
                    fontSize = 17.sp,
                    fontFamily = if (rtl) fonts.persian else fonts.latin,
                    fontWeight = if (rtl) fonts.persianWeight else null,
                    textDirection = TextDirection.Content,
                    textAlign = TextAlign.Start,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                ),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp)
                    .focusRequester(fr)
                    .onFocusChanged { if (it.isFocused) onFocus() },
            )
        }
        if (focused) {
            Row(Modifier.padding(start = 30.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                BoxIconButton(BoxIcon.ArrowUp, "Move up", onUp, enabled = canUp, size = 38.dp, iconSize = 18.dp)
                BoxIconButton(BoxIcon.ArrowDown, "Move down", onDown, enabled = canDown, size = 38.dp, iconSize = 18.dp)
                if (item.indent == 0) {
                    BoxIconButton(BoxIcon.Indent, "Indent", onIndent, size = 38.dp, iconSize = 18.dp)
                } else {
                    BoxIconButton(BoxIcon.Outdent, "Outdent", onOutdent, size = 38.dp, iconSize = 18.dp)
                }
                BoxIconButton(BoxIcon.Trash, "Delete item", onDelete, size = 38.dp, iconSize = 18.dp)
            }
        }
    }
}
