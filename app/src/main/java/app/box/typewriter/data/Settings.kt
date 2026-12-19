package app.box.typewriter.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) { System("System"), Day("Day"), Night("Night") }

/** [day] / [night] are ARGB colours of the sheet. */
enum class PaperType(val label: String, val day: Long, val night: Long) {
    Cream("Cream", 0xFFF4F1EA, 0xFF18181A),
    Rose("Rose", 0xFFF5E6E8, 0xFF1E1719),
    Plain("Plain", 0xFFFAFAF7, 0xFF141416),
}

enum class LatinFont(val label: String) {
    CourierPrime("Courier Prime"),
    SpecialElite("Special Elite"),
    JetBrainsMono("JetBrains Mono"),
}

/**
 * [hasLatin] = the file also draws Latin letters / digits. Fonts without them (decorative Persian-only
 * faces) lean on the system font for any Latin character, so mixed lines still render.
 */
enum class PersianFont(val label: String, val hasLatin: Boolean = true) {
    IranSansX("IRANSansX"),
    Kahroba("Kahroba"),
    Leila("Leila"),
    Roozname("Roozname"),
    MfSadu("MF Sadu"),
    Waw("Waw"),
    IranYekanX("IRANYekan X"),
    Kalameh("Kalameh"),
    Tajrid("Tajrid"),
    Meem("Meem"),
    Pofak("Pofak"),
    Bavan("Bavan"),
    Hamrah("Hamrah"),
    Nimkat("Nimkat"),
    Onvan("Onvan"),
    Pesteh("Pesteh"),
    Gofteh("Gofteh"),
    ShivehSharp("Shiveh Sharp"),
    ShivehStencil("Shiveh Stencil"),
    ShivehSticky("Shiveh Sticky"),
    Dabir("Dabir", hasLatin = false),
    DabirJadoo("Dabir Jadoo", hasLatin = false),
    DabirMashq("Dabir Mashq", hasLatin = false),
    MyBabyCutie("MyBaby Cutie", hasLatin = false),
    MyBabyChubby("MyBaby Chubby", hasLatin = false),
    MyBabyMini("MyBaby Mini", hasLatin = false),
    Toodeh("Toodeh", hasLatin = false),
}

/** Marker that Enter continues on the next line when auto-list is on. */
enum class ListMarker(val label: String, val glyph: String) {
    Bullet("Dot", "\u2022"),
    Square("Square", "\u25AA"),
    Numbered("1. 2. 3.", "1."),
    Arrow("Arrow", "\u2192"),
}

data class Settings(
    val themeMode: ThemeMode = ThemeMode.System,
    val paper: PaperType = PaperType.Cream,
    val grain: Boolean = true,
    val latinFont: LatinFont = LatinFont.CourierPrime,
    val persianFont: PersianFont = PersianFont.IranSansX,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    /** Home screen: two-column cards (true) or one-column list (false). */
    val gridView: Boolean = true,
    /** Salted hash of the app-lock PIN; null = no lock. */
    val pinHash: String? = null,
    /** Enter continues a list marker (bullet / square / number / arrow) on the next line. */
    val autoList: Boolean = false,
    /** Marker used when a list is started from the toolbar. */
    val listMarker: ListMarker = ListMarker.Bullet,
)

private val Context.dataStore by preferencesDataStore(name = "box_settings")

private val K_THEME = stringPreferencesKey("theme")
private val K_PAPER = stringPreferencesKey("paper")
private val K_GRAIN = booleanPreferencesKey("grain")
private val K_LATIN = stringPreferencesKey("latin_font")
private val K_PERSIAN = stringPreferencesKey("persian_font")
private val K_SOUND = booleanPreferencesKey("sound")
private val K_HAPTICS = booleanPreferencesKey("haptics")
private val K_GRID = booleanPreferencesKey("grid_view")
private val K_PIN = stringPreferencesKey("pin_hash")
private val K_AUTOLIST = booleanPreferencesKey("auto_list")
private val K_LISTMARKER = stringPreferencesKey("list_marker")

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default

private fun Preferences.toSettings() = Settings(
    themeMode = this[K_THEME].toEnum(ThemeMode.System),
    paper = this[K_PAPER].toEnum(PaperType.Cream),
    grain = this[K_GRAIN] ?: true,
    latinFont = this[K_LATIN].toEnum(LatinFont.CourierPrime),
    persianFont = this[K_PERSIAN].toEnum(PersianFont.IranSansX),
    sound = this[K_SOUND] ?: true,
    haptics = this[K_HAPTICS] ?: true,
    gridView = this[K_GRID] ?: true,
    pinHash = this[K_PIN],
    autoList = this[K_AUTOLIST] ?: false,
    listMarker = this[K_LISTMARKER].toEnum(ListMarker.Bullet),
)

class SettingsRepository(private val context: Context) {
    val settings: Flow<Settings> = context.dataStore.data.map { it.toSettings() }

    suspend fun update(transform: (Settings) -> Settings) {
        context.dataStore.edit { p ->
            val n = transform(p.toSettings())
            p[K_THEME] = n.themeMode.name
            p[K_PAPER] = n.paper.name
            p[K_GRAIN] = n.grain
            p[K_LATIN] = n.latinFont.name
            p[K_PERSIAN] = n.persianFont.name
            p[K_SOUND] = n.sound
            p[K_HAPTICS] = n.haptics
            p[K_GRID] = n.gridView
            p[K_AUTOLIST] = n.autoList
            p[K_LISTMARKER] = n.listMarker.name
            val pin = n.pinHash
            if (pin != null) p[K_PIN] = pin else p.remove(K_PIN)
        }
    }
}
