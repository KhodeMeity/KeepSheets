package app.box.typewriter.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** Most characters one sheet can hold. */
const val NOTE_CHAR_LIMIT = 5000

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val imagePath: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    /** Optional topic (label) used to group notes on the home screen. */
    val topic: String? = null,
    /** Photo position: left edge as a fraction of the text width, top edge in text lines from the first line. */
    val imgX: Float? = null,
    val imgY: Float? = null,
    /** Photo width as a fraction of the text width (null = default). */
    val imgScale: Float? = null,
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false,
    @ColumnInfo(defaultValue = "0") val archived: Boolean = false,
    /** Set when the note is in the trash; trashed notes are removed for good after 7 days. */
    val trashedAt: Long? = null,
    /** 0 = default, 1.. = a colour from NoteColors. */
    @ColumnInfo(defaultValue = "0") val color: Int = 0,
    /** "text" (typewriter page) or "list" (checklist). */
    @ColumnInfo(defaultValue = "'text'") val kind: String = "text",
    /** Inline colour / size / font spans as JSON (see RichCodec); null = none. */
    val spans: String? = null,
    /** Large / small header blocks as JSON (see RichCodec); null = none. */
    val headers: String? = null,
)

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun get(id: Long): Note?

    @Insert
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM notes")
    suspend fun all(): List<Note>

    @Query("SELECT * FROM notes WHERE trashedAt IS NOT NULL")
    suspend fun trashed(): List<Note>

    @Query("SELECT * FROM notes WHERE trashedAt IS NOT NULL AND trashedAt < :before")
    suspend fun trashedBefore(before: Long): List<Note>
}

@Database(entities = [Note::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN topic TEXT")
        db.execSQL("ALTER TABLE notes ADD COLUMN imgX REAL")
        db.execSQL("ALTER TABLE notes ADD COLUMN imgY REAL")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN imgScale REAL")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN pinned INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE notes ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE notes ADD COLUMN trashedAt INTEGER")
        db.execSQL("ALTER TABLE notes ADD COLUMN color INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE notes ADD COLUMN kind TEXT NOT NULL DEFAULT 'text'")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN spans TEXT")
        db.execSQL("ALTER TABLE notes ADD COLUMN headers TEXT")
    }
}
