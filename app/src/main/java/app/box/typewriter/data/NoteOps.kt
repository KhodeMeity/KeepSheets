package app.box.typewriter.data

import app.box.typewriter.BoxApp
import java.io.File

/** Everything you can do to existing notes from a list or an editor: pin, colour, label, archive, trash... */
class NoteOps(private val app: BoxApp) {
    private val dao get() = app.db.noteDao()

    /** Page text trimmed to what one sheet can hold. */
    fun fitToSheet(text: String): String = if (text.length > NOTE_CHAR_LIMIT) text.take(NOTE_CHAR_LIMIT) else text

    private suspend fun change(ids: Collection<Long>, f: (Note) -> Note) {
        for (id in ids) {
            val n = dao.get(id) ?: continue
            dao.update(f(n))
        }
    }

    suspend fun setPinned(ids: Collection<Long>, pinned: Boolean) = change(ids) { it.copy(pinned = pinned) }

    /** Replaces the formatting (spans / headers JSON) of one note. */
    suspend fun setRich(id: Long, spans: String?, headers: String?) =
        change(listOf(id)) { it.copy(spans = spans, headers = headers) }

    suspend fun setColor(ids: Collection<Long>, color: Int) = change(ids) { it.copy(color = color) }

    suspend fun setTopic(ids: Collection<Long>, topic: String?) =
        change(ids) { it.copy(topic = topic?.trim()?.takeIf { t -> t.isNotEmpty() }) }

    suspend fun setArchived(ids: Collection<Long>, archived: Boolean) =
        change(ids) { it.copy(archived = archived, pinned = if (archived) false else it.pinned) }

    suspend fun trash(ids: Collection<Long>) =
        change(ids) { it.copy(trashedAt = System.currentTimeMillis(), pinned = false) }

    suspend fun restore(ids: Collection<Long>) = change(ids) { it.copy(trashedAt = null) }

    suspend fun deleteForever(ids: Collection<Long>) {
        for (id in ids) {
            dao.get(id)?.imagePath?.let { File(it).delete() }
            dao.delete(id)
        }
    }

    suspend fun emptyTrash() = deleteForever(dao.trashed().map { it.id })

    /** Trash older than a week goes away by itself. */
    suspend fun purgeOldTrash(days: Int = 7) {
        val limit = System.currentTimeMillis() - days * 24L * 60 * 60 * 1000
        deleteForever(dao.trashedBefore(limit).map { it.id })
    }

    /** Copies notes (and their photos) as fresh, un-pinned notes. Returns the new ids. */
    suspend fun duplicate(ids: Collection<Long>): List<Long> {
        val out = ArrayList<Long>()
        for (id in ids) {
            val n = dao.get(id) ?: continue
            var newImage: String? = null
            n.imagePath?.let { p ->
                val src = File(p)
                if (src.exists()) {
                    val dst = File(src.parentFile, "img_${System.nanoTime()}.jpg")
                    runCatching { src.copyTo(dst, overwrite = true) }
                    if (dst.exists()) newImage = dst.absolutePath
                }
            }
            val now = System.currentTimeMillis()
            out += dao.insert(
                n.copy(
                    id = 0, imagePath = newImage, createdAt = now, updatedAt = now,
                    pinned = false, archived = false, trashedAt = null,
                ),
            )
        }
        return out
    }
}
