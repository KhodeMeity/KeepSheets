package app.box.typewriter

import android.app.Application
import androidx.room.Room
import app.box.typewriter.data.AppDatabase
import app.box.typewriter.data.MIGRATION_1_2
import app.box.typewriter.data.MIGRATION_2_3
import app.box.typewriter.data.MIGRATION_3_4
import app.box.typewriter.data.MIGRATION_4_5
import app.box.typewriter.data.NoteOps
import app.box.typewriter.data.SettingsRepository
import app.box.typewriter.util.Haptics
import app.box.typewriter.util.TypeSounds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Tiny service locator: one database, one settings store, one SoundPool for the whole process. */
class BoxApp : Application() {
    /** Outlives view models - used to flush the last edit when the editor closes. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val db: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "box.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .build()
    }
    val settingsRepo: SettingsRepository by lazy { SettingsRepository(this) }
    val noteOps: NoteOps by lazy { NoteOps(this) }
    val sounds: TypeSounds by lazy { TypeSounds(this) }
    val haptics: Haptics by lazy { Haptics(this) }
}
