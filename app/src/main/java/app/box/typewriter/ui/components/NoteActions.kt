package app.box.typewriter.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.box.typewriter.ui.theme.LocalBoxColors

/** A row of colour dots; index 0 is the "no colour" ring. */
@Composable
fun ColorDots(selected: Int, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalBoxColors.current
    Row(
        modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until NoteColors.count) {
            val fill = NoteColors.base(i)
            val sel = i == selected
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(fill ?: Color.Transparent)
                    .border(if (sel) 2.5.dp else 1.dp, if (sel) c.accent else c.ink.copy(alpha = 0.3f), CircleShape)
                    .semantics { contentDescription = NoteColors.names[i] }
                    .clickable { onPick(i) },
                contentAlignment = Alignment.Center,
            ) {
                if (sel) BoxIconImage(BoxIcon.Check, if (fill == null) c.ink else Color.White, size = 16.dp, strokeWidth = 2.2f)
            }
        }
    }
}

/**
 * The "more" sheet shared by the typewriter page and the checklist: [top] holds the screen's own rows
 * (share, export, convert...), the rest is the common set: pin, colour, label, duplicate, archive, trash.
 */
@Composable
fun NoteActionsSheet(
    onDismiss: () -> Unit,
    pinned: Boolean,
    color: Int,
    onPin: () -> Unit,
    onColor: (Int) -> Unit,
    onLabel: () -> Unit,
    onDuplicate: () -> Unit,
    onArchive: () -> Unit,
    onTrash: () -> Unit,
    top: @Composable ColumnScope.() -> Unit = {},
) {
    val c = LocalBoxColors.current
    BoxSheet(onDismiss = onDismiss, title = "NOTE") {
        Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
            top()
            Text(
                "COLOUR", fontSize = 11.sp, letterSpacing = 1.6.sp, color = c.ink.copy(alpha = 0.45f),
                modifier = Modifier.padding(start = 8.dp, top = 10.dp),
            )
            ColorDots(color, onColor, Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            SheetRow(BoxIcon.Pin, if (pinned) "Unpin" else "Pin to top", onClick = onPin)
            SheetRow(BoxIcon.Hash, "Label", onClick = onLabel)
            SheetRow(BoxIcon.Copy, "Make a copy", onClick = onDuplicate)
            SheetRow(BoxIcon.Archive, "Archive", onClick = onArchive)
            SheetRow(BoxIcon.Trash, "Move to trash", "Removed for good after 7 days", onClick = onTrash)
        }
    }
}

/** Pick an existing label or type a new one. [onPick] gets null to remove the label. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelDialog(
    topics: List<String>,
    current: String?,
    onDismiss: () -> Unit,
    onPick: (String?) -> Unit,
) {
    val c = LocalBoxColors.current
    var name by remember { mutableStateOf("") }
    BoxDialog(
        onDismiss = onDismiss,
        title = "Label",
        confirmLabel = "Save",
        dismissLabel = "Cancel",
        onConfirm = {
            if (name.isNotBlank()) onPick(name.trim())
            onDismiss()
        },
        message = "Pick one, or type a new label.",
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        ) {
            if (current != null) {
                LabelChip("No label", false) { onPick(null); onDismiss() }
            }
            topics.forEach { t ->
                LabelChip("#$t", t == current) { onPick(t); onDismiss() }
            }
        }
        BoxTextField(value = name, onValueChange = { if (it.length <= 24) name = it }, placeholder = "New label")
    }
}

@Composable
fun LabelChip(label: String, selected: Boolean, onClick: () -> Unit) {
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
