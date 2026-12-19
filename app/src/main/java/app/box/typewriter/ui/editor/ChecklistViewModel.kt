package app.box.typewriter.ui.editor

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.box.typewriter.BoxApp
import app.box.typewriter.data.Note
import app.box.typewriter.util.CheckItem
import app.box.typewriter.util.ChecklistFormat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** One checklist note: a title and items. Saved automatically (debounced) as a note of kind "list". */
class ChecklistViewModel(app: Application, private val handle: SavedStateHandle) : AndroidViewModel(app) {
    private val boxApp = app as BoxApp
    private val dao get() = boxApp.db.noteDao()

    private var noteId: Long = handle.get<Long>("noteId") ?: -1L
    private var createdAt = System.currentTimeMillis()
    private var nextId = 1L

    var loaded by mutableStateOf(false)
        private set
    var title by mutableStateOf("")
        private set
    val items = mutableStateListOf<CheckItem>()
    var topic by mutableStateOf<String?>(null)
        private set
    var color by mutableIntStateOf(0)
        private set
    var pinned by mutableStateOf(false)
        private set
    var showDone by mutableStateOf(true)

    val topics: StateFlow<List<String>> = dao.observeAll()
        .map { list -> list.mapNotNull { n -> n.topic?.takeIf { it.isNotBlank() } }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val mutex = Mutex()
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            val n = if (noteId > 0) dao.get(noteId) else null
            if (n != null) {
                createdAt = n.createdAt
                val parsed = ChecklistFormat.parse(n.text)
                title = parsed.first
                items.addAll(parsed.second)
                nextId = (parsed.second.maxOfOrNull { it.id } ?: 0L) + 1
                topic = n.topic
                color = n.color
                pinned = n.pinned
            } else {
                noteId = -1L
            }
            loaded = true
        }
    }

    fun serialized(): String = ChecklistFormat.serialize(title, items.toList())

    private fun indexOf(id: Long) = items.indexOfFirst { it.id == id }

    fun updateTitle(t: String) {
        title = t.replace('\n', ' ')
        touch()
    }

    fun setText(id: Long, t: String) {
        val i = indexOf(id)
        if (i >= 0) {
            items[i] = items[i].copy(text = t.replace('\n', ' '))
            touch()
        }
    }

    fun toggle(id: Long) {
        val i = indexOf(id)
        if (i >= 0) {
            items[i] = items[i].copy(done = !items[i].done)
            touch()
        }
    }

    /** Adds an empty item after [afterId] (or at the end of the open items) and returns its id. */
    fun addAfter(afterId: Long?): Long {
        val id = nextId++
        if (afterId == null) {
            val last = items.indexOfLast { !it.done }
            items.add(last + 1, CheckItem(id, "", false, 0))
        } else {
            val i = indexOf(afterId)
            val indent = if (i >= 0) items[i].indent else 0
            items.add(if (i >= 0) i + 1 else items.size, CheckItem(id, "", false, indent))
        }
        touch()
        return id
    }

    fun remove(id: Long) {
        items.removeAll { it.id == id }
        touch()
    }

    /** Moves an item up (-1) or down (+1) among the items with the same done state. */
    fun move(id: Long, delta: Int) {
        val i = indexOf(id)
        if (i < 0) return
        val done = items[i].done
        var j = i + delta
        while (j in items.indices && items[j].done != done) j += delta
        if (j in items.indices) {
            val tmp = items[i]
            items[i] = items[j]
            items[j] = tmp
            touch()
        }
    }

    fun setIndent(id: Long, indent: Int) {
        val i = indexOf(id)
        if (i >= 0) {
            items[i] = items[i].copy(indent = indent.coerceIn(0, 1))
            touch()
        }
    }

    fun uncheckAll() {
        for (i in items.indices) {
            if (items[i].done) items[i] = items[i].copy(done = false)
        }
        touch()
    }

    fun deleteDone() {
        items.removeAll { it.done }
        touch()
    }

    fun changeTopic(t: String?) {
        topic = t?.trim()?.takeIf { it.isNotEmpty() }
        touch()
    }

    fun changeColor(i: Int) {
        color = i
        touch()
    }

    // ---- saving ------------------------------------------------------------------------------------
    private fun isEmpty() = title.isBlank() && items.all { it.text.isBlank() }

    private fun touch() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(400)
            persist(serialized(), topic, color, isEmpty())
        }
    }

    /** Safe to call when the screen goes away: runs on the application scope. */
    fun flush() {
        saveJob?.cancel()
        val text = serialized()
        val t = topic
        val c = color
        val e = isEmpty()
        boxApp.appScope.launch { persist(text, t, c, e) }
    }

    private suspend fun flushNow() {
        saveJob?.cancel()
        persist(serialized(), topic, color, isEmpty())
    }

    private suspend fun persist(text: String, topic: String?, color: Int, empty: Boolean) = mutex.withLock {
        val now = System.currentTimeMillis()
        if (noteId <= 0) {
            if (!empty) {
                noteId = dao.insert(
                    Note(text = text, createdAt = createdAt, updatedAt = now, topic = topic, color = color, kind = "list"),
                )
                handle["noteId"] = noteId
            }
        } else if (empty) {
            dao.delete(noteId)
            noteId = -1L
            handle["noteId"] = -1L
        } else {
            val cur = dao.get(noteId)
            if (cur != null) dao.update(cur.copy(text = text, updatedAt = now, topic = topic, color = color))
        }
    }

    // ---- note actions ------------------------------------------------------------------------------
    fun togglePin() {
        viewModelScope.launch {
            flushNow()
            if (noteId > 0) {
                val v = !pinned
                boxApp.noteOps.setPinned(listOf(noteId), v)
                pinned = v
            }
        }
    }

    fun duplicateThen(done: () -> Unit) {
        viewModelScope.launch {
            flushNow()
            if (noteId > 0) boxApp.noteOps.duplicate(listOf(noteId))
            done()
        }
    }

    fun archiveThen(done: () -> Unit) {
        viewModelScope.launch {
            flushNow()
            if (noteId > 0) boxApp.noteOps.setArchived(listOf(noteId), true)
            done()
        }
    }

    fun trashThen(done: () -> Unit) {
        viewModelScope.launch {
            flushNow()
            if (noteId > 0) boxApp.noteOps.trash(listOf(noteId))
            done()
        }
    }

    /** Turns the checklist back into a typewriter page and reports the note id. */
    fun convertToTextThen(done: (Long) -> Unit) {
        viewModelScope.launch {
            flushNow()
            if (noteId > 0) {
                val cur = dao.get(noteId)
                if (cur != null) {
                    dao.update(
                        cur.copy(
                            text = boxApp.noteOps.fitToSheet(ChecklistFormat.toPlainText(cur.text)), kind = "text",
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                }
                done(noteId)
            } else {
                done(-1L)
            }
        }
    }
}
