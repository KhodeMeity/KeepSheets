package app.box.typewriter.util

/** Undo / redo for the page. A quick burst of one-letter edits is merged into a single step. */
class EditHistory(private val limit: Int = 150) {
    class Snap(val text: String, val start: Int, val end: Int)

    private val undoStack = ArrayList<Snap>()
    private val redoStack = ArrayList<Snap>()
    private var lastAt = 0L

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /** Call with the state *before* a change. [merge] = a one-character edit that may join the previous step. */
    fun record(before: Snap, now: Long, merge: Boolean) {
        val joins = merge && undoStack.isNotEmpty() && now - lastAt < 900L
        if (!joins) {
            undoStack.add(before)
            if (undoStack.size > limit) undoStack.removeAt(0)
        }
        lastAt = now
        redoStack.clear()
    }

    fun undo(current: Snap): Snap? {
        if (undoStack.isEmpty()) return null
        redoStack.add(current)
        lastAt = 0L
        return undoStack.removeAt(undoStack.lastIndex)
    }

    fun redo(current: Snap): Snap? {
        if (redoStack.isEmpty()) return null
        undoStack.add(current)
        lastAt = 0L
        return redoStack.removeAt(redoStack.lastIndex)
    }
}
