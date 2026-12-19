package app.box.typewriter.util

/**
 * Undo / redo for the page, stored as small deltas (what was removed, what was put in, where) instead of a
 * copy of the whole page per step, so a 5,000-character sheet stays cheap. A quick burst of one-letter
 * typing or backspacing is merged into a single step, and the history is bounded both by the number of
 * steps and by the total number of characters it keeps.
 *
 * Formatting (headers, colours, sizes, fonts) rides along as references to the immutable [Rich] values
 * from before and after the step, so undo restores it together with the text.
 */
class EditHistory(private val limit: Int = 200, private val charBudget: Int = 40_000) {
    private class Step(
        var pos: Int,
        var removed: String,
        var inserted: String,
        val selBeforeStart: Int,
        val selBeforeEnd: Int,
        var selAfterStart: Int,
        var selAfterEnd: Int,
        val richBefore: Rich,
        var richAfter: Rich,
    ) {
        val weight get() = removed.length + inserted.length
    }

    /** The page after an undo / redo. */
    class Applied(val text: String, val selStart: Int, val selEnd: Int, val rich: Rich)

    private val undoStack = ArrayList<Step>()
    private val redoStack = ArrayList<Step>()
    private var used = 0
    private var lastAt = 0L

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /**
     * Records the change from [old] to [new]. [merge] = a one-character edit that may join the previous step;
     * a formatting-only change passes the same text twice.
     */
    fun record(
        old: String,
        new: String,
        selBeforeStart: Int,
        selBeforeEnd: Int,
        selAfterStart: Int,
        selAfterEnd: Int,
        richBefore: Rich,
        richAfter: Rich,
        now: Long,
        merge: Boolean,
    ) {
        val d = RichEdit.diff(old, new)
        if (d.none && richBefore == richAfter) return
        val removed = old.substring(d.pos, d.pos + d.removed)
        val inserted = new.substring(d.pos, d.pos + d.inserted)
        redoStack.clear()

        val last = undoStack.lastOrNull()
        if (merge && last != null && now - lastAt < 900L && joins(last, d.pos, removed, inserted)) {
            used -= last.weight
            if (removed.isEmpty() && last.removed.isEmpty() && inserted.isNotEmpty()) {
                last.inserted += inserted // typing on
            } else if (inserted.isEmpty() && last.inserted.isEmpty()) {
                if (d.pos + removed.length == last.pos) { // backspace
                    last.removed = removed + last.removed
                    last.pos = d.pos
                } else { // forward delete
                    last.removed += removed
                }
            }
            last.selAfterStart = selAfterStart
            last.selAfterEnd = selAfterEnd
            last.richAfter = richAfter
            used += last.weight
        } else {
            val s = Step(d.pos, removed, inserted, selBeforeStart, selBeforeEnd, selAfterStart, selAfterEnd, richBefore, richAfter)
            undoStack.add(s)
            used += s.weight
            while (undoStack.size > 1 && (undoStack.size > limit || used > charBudget)) {
                used -= undoStack.removeAt(0).weight
            }
        }
        lastAt = now
    }

    private fun joins(last: Step, pos: Int, removed: String, inserted: String): Boolean = when {
        removed.isEmpty() && inserted.isNotEmpty() ->
            last.removed.isEmpty() && last.inserted.isNotEmpty() && pos == last.pos + last.inserted.length
        inserted.isEmpty() && removed.isNotEmpty() ->
            last.inserted.isEmpty() && last.removed.isNotEmpty() &&
                (pos + removed.length == last.pos || pos == last.pos)
        else -> false
    }

    fun undo(text: String): Applied? {
        if (undoStack.isEmpty()) return null
        val s = undoStack.removeAt(undoStack.lastIndex)
        used -= s.weight
        redoStack.add(s)
        lastAt = 0L
        val from = s.pos.coerceIn(0, text.length)
        val to = (s.pos + s.inserted.length).coerceIn(from, text.length)
        return Applied(text.replaceRange(from, to, s.removed), s.selBeforeStart, s.selBeforeEnd, s.richBefore)
    }

    fun redo(text: String): Applied? {
        if (redoStack.isEmpty()) return null
        val s = redoStack.removeAt(redoStack.lastIndex)
        undoStack.add(s)
        used += s.weight
        lastAt = 0L
        val from = s.pos.coerceIn(0, text.length)
        val to = (s.pos + s.removed.length).coerceIn(from, text.length)
        return Applied(text.replaceRange(from, to, s.inserted), s.selAfterStart, s.selAfterEnd, s.richAfter)
    }
}
