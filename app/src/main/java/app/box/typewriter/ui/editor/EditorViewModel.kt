package app.box.typewriter.ui.editor

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.box.typewriter.BoxApp
import app.box.typewriter.data.Note
import app.box.typewriter.util.ChecklistFormat
import app.box.typewriter.util.ImageUtil
import app.box.typewriter.util.PhotoFrame
import app.box.typewriter.util.Rich
import app.box.typewriter.util.RichCodec
import app.box.typewriter.util.RichEdit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * Holds one note. The note row is only created once there is something to keep, and is removed again
 * if the page ends up empty. Saving is debounced while typing and flushed when the screen goes away.
 */
class EditorViewModel(app: Application, private val handle: SavedStateHandle) : AndroidViewModel(app) {
    private val boxApp = app as BoxApp
    private val dao get() = boxApp.db.noteDao()

    private var noteId: Long = handle.get<Long>("noteId") ?: -1L
    private var createdAt = System.currentTimeMillis()
    private var currentText = ""
    private var currentRich = Rich.Empty

    /** Headers / spans the note was opened with (valid once [initial] is non-null). */
    var initialRich: Rich = Rich.Empty
        private set

    private val _initial = MutableStateFlow<String?>(null) // null while loading
    val initial: StateFlow<String?> = _initial.asStateFlow()

    private val _imagePath = MutableStateFlow<String?>(null)
    val imagePath: StateFlow<String?> = _imagePath.asStateFlow()

    /** Photo position (null = default spot above the first line). */
    private val _photoX = MutableStateFlow<Float?>(null)
    val photoX: StateFlow<Float?> = _photoX.asStateFlow()
    private val _photoY = MutableStateFlow<Float?>(null)
    val photoY: StateFlow<Float?> = _photoY.asStateFlow()

    /** Photo width as a fraction of the text width (null = default). */
    private val _photoScale = MutableStateFlow<Float?>(null)
    val photoScale: StateFlow<Float?> = _photoScale.asStateFlow()

    private val _color = MutableStateFlow(0)
    val color: StateFlow<Int> = _color.asStateFlow()

    private val _pinned = MutableStateFlow(false)
    val pinned: StateFlow<Boolean> = _pinned.asStateFlow()

    private val _topic = MutableStateFlow<String?>(null)
    val topic: StateFlow<String?> = _topic.asStateFlow()

    /** Every topic used by any note, for the topic picker. */
    val topics: StateFlow<List<String>> = dao.observeAll()
        .map { list -> list.mapNotNull { n -> n.topic?.takeIf { it.isNotBlank() } }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _saved = MutableStateFlow(true)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    private val mutex = Mutex()
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            val note = if (noteId > 0) dao.get(noteId) else null
            if (note != null) {
                currentText = note.text
                initialRich = RichCodec.decode(note.spans, note.headers, note.text)
                currentRich = initialRich
                _imagePath.value = note.imagePath
                _photoX.value = note.imgX
                _photoY.value = note.imgY
                _photoScale.value = note.imgScale
                _color.value = note.color
                _pinned.value = note.pinned
                _topic.value = note.topic
                createdAt = note.createdAt
            } else {
                noteId = -1L
            }
            _initial.value = currentText
        }
    }

    /** [text] / [rich] are the page and its formatting as the editor has them; a sheet holds [NOTE_CHAR_LIMIT] characters. */
    fun onTextChanged(text: String, rich: Rich) {
        val fit = boxApp.noteOps.fitToSheet(text)
        currentText = fit
        currentRich = if (fit.length == text.length) rich else RichEdit.normalize(fit, rich)
        _saved.value = false
        scheduleSave()
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(500)
            persist()
        }
    }

    /** Safe to call from onDispose / onStop: runs on the application scope so it survives clear(). */
    fun flush() {
        saveJob?.cancel()
        boxApp.appScope.launch { persist() }
    }

    fun attachImage(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = ImageUtil.importImage(getApplication(), uri) ?: return@launch
            val old = _imagePath.value
            _imagePath.value = file.absolutePath
            _photoX.value = null // new picture, new proportions: back to the default spot
            _photoY.value = null
            _photoScale.value = null
            old?.let { File(it).delete() }
            _saved.value = false
            persist()
        }
    }

    fun removeImage() {
        viewModelScope.launch(Dispatchers.IO) {
            val old = _imagePath.value ?: return@launch
            _imagePath.value = null
            _photoX.value = null
            _photoY.value = null
            _photoScale.value = null
            File(old).delete()
            _saved.value = false
            persist()
        }
    }

    /** [x]: left edge as a fraction of the text width, [y]: top edge in lines from the first line. */
    fun movePhoto(x: Float, y: Float) {
        _photoX.value = x
        _photoY.value = y
        _saved.value = false
        scheduleSave()
    }

    fun setPhotoScale(scale: Float) {
        _photoScale.value = scale.coerceIn(PhotoFrame.MIN_SCALE, PhotoFrame.MAX_SCALE)
        _saved.value = false
        scheduleSave()
    }

    fun setColor(index: Int) {
        _color.value = index
        _saved.value = false
        scheduleSave()
    }

    private suspend fun flushNow() {
        saveJob?.cancel()
        persist()
    }

    fun togglePin() {
        viewModelScope.launch {
            flushNow()
            if (noteId > 0) {
                val v = !_pinned.value
                boxApp.noteOps.setPinned(listOf(noteId), v)
                _pinned.value = v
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

    /** Turns this page into a checklist (every line becomes an item) and reports the note id. */
    fun convertToChecklistThen(done: (Long) -> Unit) {
        viewModelScope.launch {
            flushNow()
            if (noteId > 0) {
                val cur = dao.get(noteId)
                if (cur != null) {
                    dao.update(
                        cur.copy(
                            text = ChecklistFormat.fromPlainText(cur.text), kind = "list",
                            spans = null, headers = null, // offsets mean nothing once the lines are rewritten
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

    fun setTopic(value: String?) {
        _topic.value = value?.trim()?.takeIf { it.isNotEmpty() }
        _saved.value = false
        scheduleSave()
    }

    private suspend fun persist() = mutex.withLock {
        val text = currentText
        val rich = currentRich
        val spansJson = RichCodec.encodeSpans(rich.spans)
        val headersJson = RichCodec.encodeHeaders(rich.headers)
        val img = _imagePath.value
        val topic = _topic.value
        val px = _photoX.value
        val py = _photoY.value
        val ps = _photoScale.value
        val col = _color.value
        val now = System.currentTimeMillis()
        val empty = text.isBlank() && img == null
        if (noteId <= 0) {
            if (!empty) {
                noteId = dao.insert(
                    Note(
                        text = text, imagePath = img, createdAt = createdAt, updatedAt = now,
                        topic = topic, imgX = px, imgY = py, imgScale = ps, color = col,
                        spans = spansJson, headers = headersJson,
                    ),
                )
                handle["noteId"] = noteId
            }
        } else if (empty) {
            dao.delete(noteId)
            noteId = -1L
            handle["noteId"] = -1L
        } else {
            // only touch what the editor owns; pinned / archived / trashed may have been changed meanwhile
            val cur = dao.get(noteId)
            if (cur != null) {
                dao.update(
                    cur.copy(
                        text = text, imagePath = img, updatedAt = now,
                        topic = topic, imgX = px, imgY = py, imgScale = ps, color = col,
                        spans = spansJson, headers = headersJson,
                    ),
                )
            }
        }
        _saved.value = currentText == text && currentRich == rich && _imagePath.value == img &&
            _topic.value == topic && _color.value == col && _photoX.value == px && _photoY.value == py &&
            _photoScale.value == ps
    }
}
