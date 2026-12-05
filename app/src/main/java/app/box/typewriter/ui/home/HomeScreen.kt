package app.box.typewriter.ui.home

import android.app.Application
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.box.typewriter.BoxApp
import app.box.typewriter.data.Note
import app.box.typewriter.ui.components.BoxDialog
import app.box.typewriter.ui.components.BoxIcon
import app.box.typewriter.ui.components.BoxIconButton
import app.box.typewriter.ui.components.BoxIconImage
import app.box.typewriter.ui.components.drawCarriage
import app.box.typewriter.ui.components.drawRail
import app.box.typewriter.ui.editor.firstStrongRtl
import app.box.typewriter.ui.theme.LocalBoxColors
import app.box.typewriter.ui.theme.ResolvedFonts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = (app as BoxApp).db.noteDao()

    val notes: StateFlow<List<Note>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun delete(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.get(id)?.imagePath?.let { File(it).delete() }
            dao.delete(id)
        }
    }
}

@Composable
fun HomeScreen(
    fonts: ResolvedFonts,
    onNewNote: () -> Unit,
    onOpenNote: (Long) -> Unit,
    vm: HomeViewModel = viewModel(),
) {
    val c = LocalBoxColors.current
    val notes by vm.notes.collectAsState()
    var pendingDelete by remember { mutableStateOf<Note?>(null) }
    var filter by remember { mutableStateOf<String?>(null) }
    val topics = remember(notes) {
        notes.mapNotNull { n -> n.topic?.takeIf { it.isNotBlank() } }.distinct().sorted()
    }
    LaunchedEffect(topics) { if (filter != null && filter !in topics) filter = null }
    val shown = remember(notes, filter) {
        val f = filter
        if (f == null) notes else notes.filter { it.topic == f }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // header
        Column(Modifier.padding(start = 24.dp, top = 20.dp, end = 24.dp)) {
            Text(
                "KEEP SHEETS",
                fontFamily = fonts.chrome, fontWeight = FontWeight.Bold,
                fontSize = 28.sp, letterSpacing = 0.12.em, color = c.ink,
            )
            Text(
                "A blank page is waiting.",
                fontFamily = fonts.chrome, fontSize = 13.sp, letterSpacing = 0.05.em,
                color = c.ink.copy(alpha = 0.42f),
            )
        }

        // the rail
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            RailInvitation(onNewNote)
        }

        // recent notes
        if (notes.isNotEmpty()) {
            Text(
                "RECENT",
                Modifier.padding(start = 24.dp, bottom = 6.dp),
                fontFamily = fonts.chrome, fontSize = 11.sp, letterSpacing = 0.25.em,
                color = c.ink.copy(alpha = 0.45f),
            )
            if (topics.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TopicChip("All", filter == null) { filter = null }
                    topics.forEach { t ->
                        TopicChip("#$t", filter == t) { filter = if (filter == t) null else t }
                    }
                }
            }
            LazyColumn(Modifier.fillMaxWidth().height(200.dp)) {
                items(shown, key = { it.id }) { note ->
                    NoteRow(note, fonts, onOpen = { onOpenNote(note.id) }, onDelete = { pendingDelete = note })
                }
            }
        }
    }

    pendingDelete?.let { n ->
        BoxDialog(
            onDismiss = { pendingDelete = null },
            title = "Tear out this page?",
            message = "The note will be deleted for good.",
            confirmLabel = "Tear out",
            dismissLabel = "Keep",
            onConfirm = { vm.delete(n.id); pendingDelete = null },
        )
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

@Composable
private fun NoteRow(note: Note, fonts: ResolvedFonts, onOpen: () -> Unit, onDelete: () -> Unit) {
    val c = LocalBoxColors.current
    val preview = remember(note.text) {
        note.text.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: ""
    }
    val rtl = remember(preview) { firstStrongRtl(preview) == true }
    val date = remember(note.updatedAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(note.updatedAt))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 24.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                preview.ifEmpty { "(photo)" },
                fontFamily = if (rtl) fonts.persian else fonts.latin,
                fontWeight = if (rtl) fonts.persianWeight else FontWeight.Normal,
                fontSize = 15.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (note.topic.isNullOrBlank()) date else "$date  \u00B7  #${note.topic}",
                fontFamily = fonts.chrome, fontSize = 11.sp, color = c.ink.copy(alpha = 0.4f),
            )
        }
        BoxIconButton(
            BoxIcon.Trash, "Delete", onDelete,
            tint = c.ink.copy(alpha = 0.45f), size = 40.dp, iconSize = 20.dp,
        )
    }
}

@Composable
private fun TopicChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalBoxColors.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) c.accent else Color.Transparent)
            .border(1.dp, if (selected) c.accent else c.ink.copy(alpha = 0.25f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 13.sp, color = if (selected) c.onAccent else c.ink, maxLines = 1)
    }
}
