package app.box.typewriter.ui.home

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.box.typewriter.BoxApp
import app.box.typewriter.data.Note
import app.box.typewriter.data.NoteOps
import app.box.typewriter.data.Settings
import app.box.typewriter.ui.components.BoxDialog
import app.box.typewriter.ui.components.BoxIcon
import app.box.typewriter.ui.components.BoxIconButton
import app.box.typewriter.ui.components.BoxIconImage
import app.box.typewriter.ui.components.BoxSheet
import app.box.typewriter.ui.components.ColorDots
import app.box.typewriter.ui.components.LabelChip
import app.box.typewriter.ui.components.LabelDialog
import app.box.typewriter.ui.components.NoteColors
import app.box.typewriter.ui.components.drawCarriage
import app.box.typewriter.ui.components.drawRail
import app.box.typewriter.ui.editor.firstStrongRtl
import app.box.typewriter.ui.theme.LocalBoxColors
import app.box.typewriter.ui.theme.ResolvedFonts
import app.box.typewriter.util.ChecklistFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Section(val label: String) { Notes("Notes"), Archive("Archive"), Trash("Trash") }

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val boxApp = app as BoxApp

    val notes: StateFlow<List<Note>> = boxApp.db.noteDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) { boxApp.noteOps.purgeOldTrash() }
    }

    /** Runs a note operation off the main thread. */
    fun act(block: suspend NoteOps.() -> Unit) {
        viewModelScope.launch(Dispatchers.IO) { boxApp.noteOps.block() }
    }
}

@Composable
fun HomeScreen(
    settings: Settings,
    onSettings: ((Settings) -> Settings) -> Unit,
    fonts: ResolvedFonts,
    onNewNote: () -> Unit,
    onNewList: () -> Unit,
    onOpenNote: (Long, String) -> Unit,
    vm: HomeViewModel = viewModel(),
) {
    val c = LocalBoxColors.current
    val notes by vm.notes.collectAsState()
    var section by remember { mutableStateOf(Section.Notes) }
    var query by remember { mutableStateOf("") }
    var filterTopic by remember { mutableStateOf<String?>(null) }
    var filterColor by remember { mutableStateOf<Int?>(null) }
    var filterKind by remember { mutableStateOf<String?>(null) } // "list" | "photo"
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var colorSheet by remember { mutableStateOf(false) }
    var labelDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmEmpty by remember { mutableStateOf(false) }

    BackHandler(enabled = selected.isNotEmpty()) { selected = emptySet() }

    val topics = remember(notes) {
        notes.filter { it.trashedAt == null }
            .mapNotNull { n -> n.topic?.takeIf { it.isNotBlank() } }.distinct().sorted()
    }
    val usedColors = remember(notes) {
        notes.filter { it.trashedAt == null && it.color != 0 }.map { it.color }.distinct().sorted()
    }
    val hasLists = remember(notes) { notes.any { it.trashedAt == null && it.kind == "list" } }
    val hasPhotos = remember(notes) { notes.any { it.trashedAt == null && it.imagePath != null } }
    LaunchedEffect(topics, usedColors) {
        if (filterTopic != null && filterTopic !in topics) filterTopic = null
        if (filterColor != null && filterColor !in usedColors) filterColor = null
    }

    val shown = remember(notes, section, query, filterTopic, filterColor, filterKind) {
        val q = query.trim()
        notes.filter { n ->
            val inSection = when (section) {
                Section.Notes -> n.trashedAt == null && !n.archived
                Section.Archive -> n.trashedAt == null && n.archived
                Section.Trash -> n.trashedAt != null
            }
            inSection &&
                (filterTopic == null || n.topic == filterTopic) &&
                (filterColor == null || n.color == filterColor) &&
                (filterKind == null || (filterKind == "list" && n.kind == "list") ||
                    (filterKind == "photo" && n.imagePath != null)) &&
                (q.isEmpty() || n.text.contains(q, ignoreCase = true) ||
                    (n.topic?.contains(q, ignoreCase = true) == true))
        }
    }
    val pinnedList = remember(shown) { shown.filter { it.pinned } }
    val others = remember(shown) { shown.filter { !it.pinned } }
    val anyLive = remember(notes) { notes.any { it.trashedAt == null && !it.archived } }
    val selNotes = remember(notes, selected) { notes.filter { it.id in selected } }

    fun toggle(id: Long) {
        selected = if (id in selected) selected - id else selected + id
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            if (selected.isNotEmpty()) {
                SelectionBar(
                    section = section,
                    count = selected.size,
                    allPinned = selNotes.isNotEmpty() && selNotes.all { it.pinned },
                    onClose = { selected = emptySet() },
                    onPin = { pin ->
                        val ids = selected.toList()
                        vm.act { setPinned(ids, pin) }
                        selected = emptySet()
                    },
                    onColor = { colorSheet = true },
                    onLabel = { labelDialog = true },
                    onArchive = { archive ->
                        val ids = selected.toList()
                        vm.act { setArchived(ids, archive) }
                        selected = emptySet()
                    },
                    onDuplicate = {
                        val ids = selected.toList()
                        vm.act { duplicate(ids) }
                        selected = emptySet()
                    },
                    onTrash = {
                        val ids = selected.toList()
                        vm.act { trash(ids) }
                        selected = emptySet()
                    },
                    onRestore = {
                        val ids = selected.toList()
                        vm.act { restore(ids) }
                        selected = emptySet()
                    },
                    onDeleteForever = { confirmDelete = true },
                )
            } else {
                HomeHeader(
                    fonts = fonts,
                    grid = settings.gridView,
                    onToggleGrid = { onSettings { it.copy(gridView = !it.gridView) } },
                )
                SearchField(query = query, onChange = { query = it })
            }

            // Notes / Archive / Trash
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Section.values().forEach { s ->
                    LabelChip(s.label, section == s) {
                        section = s
                        selected = emptySet()
                    }
                }
                if (section == Section.Trash && shown.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    LabelChip("Empty trash", false) { confirmEmpty = true }
                }
            }

            // filters
            if (section != Section.Trash && (topics.isNotEmpty() || usedColors.isNotEmpty() || hasLists || hasPhotos)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val anyFilter = filterTopic != null || filterColor != null || filterKind != null
                    LabelChip("All", !anyFilter) {
                        filterTopic = null
                        filterColor = null
                        filterKind = null
                    }
                    if (hasLists) LabelChip("Lists", filterKind == "list") {
                        filterKind = if (filterKind == "list") null else "list"
                    }
                    if (hasPhotos) LabelChip("Photos", filterKind == "photo") {
                        filterKind = if (filterKind == "photo") null else "photo"
                    }
                    topics.forEach { t ->
                        LabelChip("#$t", filterTopic == t) { filterTopic = if (filterTopic == t) null else t }
                    }
                    usedColors.forEach { ci ->
                        val fill = NoteColors.base(ci) ?: Color.Transparent
                        val sel = filterColor == ci
                        Box(
                            Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(fill)
                                .border(if (sel) 2.5.dp else 1.dp, if (sel) c.accent else c.ink.copy(alpha = 0.3f), CircleShape)
                                .clickable { filterColor = if (sel) null else ci },
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(if (settings.gridView) 2 else 1),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 150.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (shown.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        if (section == Section.Notes && !anyLive && query.isBlank()) {
                            RailInvitation(onNewNote)
                        } else {
                            EmptyHint(
                                when {
                                    query.isNotBlank() || filterTopic != null || filterColor != null || filterKind != null ->
                                        "Nothing matches."
                                    section == Section.Archive -> "Archived notes show up here."
                                    section == Section.Trash -> "The trash is empty. Deleted notes stay here for 7 days."
                                    else -> "No notes yet."
                                },
                            )
                        }
                    }
                }
                if (pinnedList.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("PINNED") }
                    items(pinnedList, key = { it.id }) { n ->
                        NoteCard(
                            n, fonts, selected = n.id in selected,
                            onClick = {
                                if (selected.isNotEmpty() || section == Section.Trash) toggle(n.id)
                                else onOpenNote(n.id, n.kind)
                            },
                            onLongClick = { toggle(n.id) },
                        )
                    }
                    if (others.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("OTHERS") }
                }
                items(others, key = { it.id }) { n ->
                    NoteCard(
                        n, fonts, selected = n.id in selected,
                        onClick = {
                            if (selected.isNotEmpty() || section == Section.Trash) toggle(n.id)
                            else onOpenNote(n.id, n.kind)
                        },
                        onLongClick = { toggle(n.id) },
                    )
                }
            }
        }

        if (section == Section.Notes && selected.isEmpty()) {
            Row(
                Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FabButton(BoxIcon.Checklist, "New checklist", small = true, onClick = onNewList)
                FabButton(BoxIcon.Plus, "New note", small = false, onClick = onNewNote)
            }
        }
    }

    if (colorSheet) {
        BoxSheet(onDismiss = { colorSheet = false }, title = "COLOUR") {
            ColorDots(
                selected = selNotes.map { it.color }.distinct().singleOrNull() ?: -1,
                onPick = { ci ->
                    val ids = selected.toList()
                    vm.act { setColor(ids, ci) }
                    colorSheet = false
                    selected = emptySet()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (labelDialog) {
        LabelDialog(
            topics = topics,
            current = selNotes.map { it.topic }.distinct().singleOrNull(),
            onDismiss = { labelDialog = false },
            onPick = { t ->
                val ids = selected.toList()
                vm.act { setTopic(ids, t) }
                selected = emptySet()
            },
        )
    }
    if (confirmDelete) {
        BoxDialog(
            onDismiss = { confirmDelete = false },
            title = "Delete forever?",
            message = "These notes cannot be restored.",
            confirmLabel = "Delete",
            dismissLabel = "Keep",
            onConfirm = {
                val ids = selected.toList()
                vm.act { deleteForever(ids) }
                selected = emptySet()
                confirmDelete = false
            },
        )
    }
    if (confirmEmpty) {
        BoxDialog(
            onDismiss = { confirmEmpty = false },
            title = "Empty the trash?",
            message = "Every note in the trash is deleted for good.",
            confirmLabel = "Empty",
            dismissLabel = "Keep",
            onConfirm = {
                vm.act { emptyTrash() }
                confirmEmpty = false
            },
        )
    }
}

@Composable
private fun HomeHeader(fonts: ResolvedFonts, grid: Boolean, onToggleGrid: () -> Unit) {
    val c = LocalBoxColors.current
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 10.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "KEEP SHEETS",
            fontFamily = fonts.chrome, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            fontSize = 22.sp, letterSpacing = 0.12.em, color = c.ink,
            modifier = Modifier.weight(1f),
        )
        BoxIconButton(
            if (grid) BoxIcon.ListView else BoxIcon.Grid,
            if (grid) "Show as list" else "Show as grid",
            onToggleGrid,
        )
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val c = LocalBoxColors.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(c.keyFace)
            .border(1.dp, c.outline, shape)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxIconImage(BoxIcon.Search, c.ink.copy(alpha = 0.5f), size = 18.dp)
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = c.ink, fontSize = 15.sp, textDirection = TextDirection.Content),
            cursorBrush = SolidColor(c.accent),
            modifier = Modifier.weight(1f).padding(vertical = 12.dp),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) {
                        Text("Search notes", fontSize = 15.sp, color = c.ink.copy(alpha = 0.4f))
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            BoxIconButton(BoxIcon.Close, "Clear search", { onChange("") }, size = 40.dp, iconSize = 18.dp)
        }
    }
}

@Composable
private fun SelectionBar(
    section: Section,
    count: Int,
    allPinned: Boolean,
    onClose: () -> Unit,
    onPin: (Boolean) -> Unit,
    onColor: () -> Unit,
    onLabel: () -> Unit,
    onArchive: (Boolean) -> Unit,
    onDuplicate: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
) {
    val c = LocalBoxColors.current
    Row(
        Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxIconButton(BoxIcon.Close, "Cancel selection", onClose)
        Text("$count", fontSize = 18.sp, color = c.ink, modifier = Modifier.padding(start = 6.dp).weight(1f))
        when (section) {
            Section.Notes -> {
                BoxIconButton(BoxIcon.Pin, if (allPinned) "Unpin" else "Pin", { onPin(!allPinned) }, active = allPinned, size = 40.dp)
                BoxIconButton(BoxIcon.Drop, "Colour", onColor, size = 40.dp)
                BoxIconButton(BoxIcon.Hash, "Label", onLabel, size = 40.dp)
                BoxIconButton(BoxIcon.Archive, "Archive", { onArchive(true) }, size = 40.dp)
                BoxIconButton(BoxIcon.Copy, "Make a copy", onDuplicate, size = 40.dp)
                BoxIconButton(BoxIcon.Trash, "Move to trash", onTrash, size = 40.dp)
            }
            Section.Archive -> {
                BoxIconButton(BoxIcon.Restore, "Unarchive", { onArchive(false) }, size = 40.dp)
                BoxIconButton(BoxIcon.Drop, "Colour", onColor, size = 40.dp)
                BoxIconButton(BoxIcon.Hash, "Label", onLabel, size = 40.dp)
                BoxIconButton(BoxIcon.Trash, "Move to trash", onTrash, size = 40.dp)
            }
            Section.Trash -> {
                BoxIconButton(BoxIcon.Restore, "Restore", onRestore, size = 40.dp)
                BoxIconButton(BoxIcon.Trash, "Delete forever", onDeleteForever, size = 40.dp, tint = c.ledRed)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val c = LocalBoxColors.current
    Text(
        text, fontSize = 11.sp, letterSpacing = 1.6.sp, color = c.ink.copy(alpha = 0.45f),
        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
    )
}

@Composable
private fun EmptyHint(text: String) {
    val c = LocalBoxColors.current
    Box(Modifier.fillMaxWidth().padding(vertical = 60.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 14.sp, color = c.ink.copy(alpha = 0.5f), textAlign = TextAlign.Center)
    }
}

@Composable
private fun FabButton(icon: BoxIcon, description: String, small: Boolean, onClick: () -> Unit) {
    val c = LocalBoxColors.current
    val d = if (small) 48.dp else 60.dp
    Box(
        Modifier
            .shadow(8.dp, CircleShape)
            .size(d)
            .clip(CircleShape)
            .background(if (small) c.panel else c.accent)
            .border(1.dp, if (small) c.outline else c.accent, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BoxIconImage(icon, if (small) c.ink else c.onAccent, size = if (small) 22.dp else 26.dp, strokeWidth = 2f)
    }
}

/** A note as a card: tinted by its colour, with a preview, label and pin. */
@Composable
private fun NoteCard(
    note: Note,
    fonts: ResolvedFonts,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val c = LocalBoxColors.current
    val shape = RoundedCornerShape(18.dp)
    val bg = NoteColors.tint(note.color, c.panel, c.dark)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, if (selected) c.accent else c.outline, shape)
            .pointerInput(note.id) {
                detectTapGestures(onTap = { onClick() }, onLongPress = { onLongClick() })
            }
            .padding(14.dp),
    ) {
        Column(Modifier.padding(end = if (note.pinned || selected) 18.dp else 0.dp)) {
            if (note.kind == "list") ListPreview(note, fonts) else TextPreview(note, fonts)
            if (note.topic != null || note.imagePath != null) {
                Row(
                    Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (note.imagePath != null) BoxIconImage(BoxIcon.Image, c.ink.copy(alpha = 0.5f), size = 15.dp)
                    if (!note.topic.isNullOrBlank()) {
                        Text(
                            "#${note.topic}", fontSize = 11.sp, color = c.accent,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        if (selected) {
            Box(
                Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(c.accent),
                contentAlignment = Alignment.Center,
            ) { BoxIconImage(BoxIcon.Check, c.onAccent, size = 12.dp, strokeWidth = 2.4f) }
        } else if (note.pinned) {
            BoxIconImage(BoxIcon.Pin, c.accent, size = 16.dp, modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun TextPreview(note: Note, fonts: ResolvedFonts) {
    val c = LocalBoxColors.current
    val lines = remember(note.text) { note.text.lines().filter { it.isNotBlank() }.map { it.trim() } }
    val rtl = firstStrongRtl(note.text) == true
    val family = if (rtl) fonts.persian else fonts.latin
    val weight = if (rtl) fonts.persianWeight else null
    val dir = TextStyle(textDirection = TextDirection.Content, textAlign = TextAlign.Start)
    if (lines.isEmpty()) {
        Text("(photo)", fontSize = 13.sp, color = c.ink.copy(alpha = 0.45f))
        return
    }
    Text(
        lines.first(), style = dir, fontFamily = family, fontWeight = weight,
        fontSize = 15.sp, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
    )
    if (lines.size > 1) {
        Text(
            lines.drop(1).take(5).joinToString("\n"), style = dir, fontFamily = family, fontWeight = weight,
            fontSize = 12.5.sp, color = c.ink.copy(alpha = 0.72f), maxLines = 5, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun ListPreview(note: Note, fonts: ResolvedFonts) {
    val c = LocalBoxColors.current
    val parsed = remember(note.text) { ChecklistFormat.parse(note.text) }
    val title = parsed.first
    val items = parsed.second
    val rtl = firstStrongRtl(note.text) == true
    val family = if (rtl) fonts.persian else fonts.latin
    val weight = if (rtl) fonts.persianWeight else null
    val dir = TextStyle(textDirection = TextDirection.Content, textAlign = TextAlign.Start)
    if (title.isNotBlank()) {
        Text(
            title, style = dir, fontFamily = family, fontWeight = weight,
            fontSize = 15.sp, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 4.dp),
        )
    }
    items.take(5).forEach { it ->
        Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .size(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (it.done) c.accent else Color.Transparent)
                    .border(1.2.dp, if (it.done) c.accent else c.ink.copy(alpha = 0.45f), RoundedCornerShape(3.dp)),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                it.text, style = dir, fontFamily = family, fontWeight = weight,
                fontSize = 12.5.sp,
                color = c.ink.copy(alpha = if (it.done) 0.45f else 0.8f),
                textDecoration = if (it.done) TextDecoration.LineThrough else null,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (items.size > 5) {
        Text("+${items.size - 5} more", fontSize = 11.sp, color = c.ink.copy(alpha = 0.45f), modifier = Modifier.padding(top = 4.dp))
    }
}

/** Rail + head with a "+" above it. Touching it strikes the typebar, then opens a fresh page. */
@Composable
private fun RailInvitation(onNew: () -> Unit) {
    val c = LocalBoxColors.current
    val scope = rememberCoroutineScope()
    val hammer = remember { Animatable(0f) }
    val idle = rememberInfiniteTransition(label = "idle")
    val pulse by idle.animateFloat(
        1f, 1.1f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "plus",
    )
    val led by idle.animateFloat(
        0.15f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "led",
    )

    Box(
        Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                scope.launch {
                    hammer.animateTo(1f, tween(60))
                    hammer.animateTo(0f, tween(90))
                    onNew()
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val railY = size.height * 0.62f
            drawRail(c, railY)
            drawCarriage(
                c, size.width / 2f, railY,
                liftPx = hammer.value * 9.dp.toPx(),
                amber = led, green = true, red = false,
            )
        }
        Box(
            Modifier
                .padding(top = 22.dp)
                .scale(pulse)
                .size(40.dp)
                .border(1.5.dp, c.ink.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            BoxIconImage(BoxIcon.Plus, c.ink, size = 22.dp, strokeWidth = 1.8f)
        }
    }
}

