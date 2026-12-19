package app.box.typewriter.util

import android.content.Context
import android.net.Uri
import app.box.typewriter.BoxApp
import app.box.typewriter.data.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Local backup: every note (and its photo) in one .zip file the user keeps wherever they like. */
object Backup {
    private fun imagesDir(ctx: Context) = File(ctx.filesDir, "note_images").apply { mkdirs() }

    /** Writes all notes to [uri]; returns how many were saved. */
    suspend fun export(ctx: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val app = ctx.applicationContext as BoxApp
        val notes = app.db.noteDao().all()
        val arr = JSONArray()
        val out = ctx.contentResolver.openOutputStream(uri) ?: error("Cannot write the file")
        ZipOutputStream(out.buffered()).use { zip ->
            for (n in notes) {
                val o = JSONObject()
                o.put("text", n.text)
                o.put("createdAt", n.createdAt)
                o.put("updatedAt", n.updatedAt)
                o.put("kind", n.kind)
                o.put("pinned", n.pinned)
                o.put("archived", n.archived)
                o.put("color", n.color)
                if (n.topic != null) o.put("topic", n.topic)
                if (n.trashedAt != null) o.put("trashedAt", n.trashedAt)
                if (n.imgX != null) o.put("imgX", n.imgX.toDouble())
                if (n.imgY != null) o.put("imgY", n.imgY.toDouble())
                if (n.imgScale != null) o.put("imgScale", n.imgScale.toDouble())
                if (n.spans != null) o.put("spans", n.spans)
                if (n.headers != null) o.put("headers", n.headers)
                val img = n.imagePath?.let { File(it) }
                if (img != null && img.exists()) {
                    o.put("image", img.name)
                    zip.putNextEntry(ZipEntry("images/${img.name}"))
                    img.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                arr.put(o)
            }
            zip.putNextEntry(ZipEntry("notes.json"))
            zip.write(arr.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        notes.size
    }

    /** Adds the notes of a backup that are not already here; returns how many were added. */
    suspend fun restore(ctx: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val app = ctx.applicationContext as BoxApp
        val dao = app.db.noteDao()
        val dir = imagesDir(ctx)
        var json: String? = null
        val input = ctx.contentResolver.openInputStream(uri) ?: error("Cannot read the file")
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                when {
                    e.name == "notes.json" -> json = zip.readBytes().toString(Charsets.UTF_8)
                    e.name.startsWith("images/") && !e.isDirectory -> {
                        val name = File(e.name).name
                        val f = File(dir, name)
                        if (!f.exists()) f.outputStream().use { zip.copyTo(it) }
                    }
                }
                zip.closeEntry()
            }
        }
        val text = json ?: error("This is not a Keep Sheets backup")
        val arr = JSONArray(text)
        val existing = dao.all().map { it.createdAt to it.text }.toSet()
        var added = 0
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val kind = o.optString("kind", "text")
            val rawBody = o.optString("text", "")
            val body = if (kind == "text") app.noteOps.fitToSheet(rawBody) else rawBody
            val created = o.optLong("createdAt", System.currentTimeMillis())
            if ((created to body) in existing) continue
            val imgName = if (o.has("image")) o.getString("image") else null
            val imgFile = imgName?.let { File(dir, it) }
            dao.insert(
                Note(
                    text = body,
                    imagePath = imgFile?.takeIf { it.exists() }?.absolutePath,
                    createdAt = created,
                    updatedAt = o.optLong("updatedAt", created),
                    topic = if (o.has("topic")) o.getString("topic") else null,
                    imgX = if (o.has("imgX")) o.getDouble("imgX").toFloat() else null,
                    imgY = if (o.has("imgY")) o.getDouble("imgY").toFloat() else null,
                    imgScale = if (o.has("imgScale")) o.getDouble("imgScale").toFloat() else null,
                    pinned = o.optBoolean("pinned", false),
                    archived = o.optBoolean("archived", false),
                    trashedAt = if (o.has("trashedAt")) o.getLong("trashedAt") else null,
                    color = o.optInt("color", 0),
                    kind = kind,
                    // older backups have neither key: the note simply has no formatting
                    spans = if (o.has("spans")) o.getString("spans") else null,
                    headers = if (o.has("headers")) o.getString("headers") else null,
                ),
            )
            added++
        }
        added
    }
}
