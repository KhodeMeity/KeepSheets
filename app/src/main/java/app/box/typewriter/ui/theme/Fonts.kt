package app.box.typewriter.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.box.typewriter.R
import app.box.typewriter.data.LatinFont
import app.box.typewriter.data.PersianFont
import app.box.typewriter.data.Settings

/** Everything the UI needs to draw text for the current settings. */
@Immutable
data class ResolvedFonts(
    val latin: FontFamily,
    val persian: FontFamily,
    val persianWeight: FontWeight,
    /** Always Courier Prime (or monospace fallback) - used for app chrome such as the "BOX" title. */
    val chrome: FontFamily,
)

/**
 * Latin fonts are optional resources looked up by name so the project compiles with or without the
 * TTFs (see README.md). Missing files fall back to the system monospace font.
 */
private fun optionalFamily(ctx: Context, vararg specs: Pair<String, FontWeight>): FontFamily {
    val fonts = specs.mapNotNull { (name, weight) ->
        val id = ctx.resources.getIdentifier(name, "font", ctx.packageName)
        if (id != 0) Font(id, weight) else null
    }
    return if (fonts.isEmpty()) FontFamily.Monospace else FontFamily(fonts)
}

private val courierNames = arrayOf(
    "courier_prime_regular" to FontWeight.Normal,
    "courier_prime_bold" to FontWeight.Bold,
)

fun latinFamily(ctx: Context, f: LatinFont): FontFamily = when (f) {
    LatinFont.CourierPrime -> optionalFamily(ctx, *courierNames)
    LatinFont.SpecialElite -> optionalFamily(ctx, "special_elite_regular" to FontWeight.Normal)
    LatinFont.JetBrainsMono -> optionalFamily(
        ctx,
        "jetbrains_mono_regular" to FontWeight.Normal,
        "jetbrains_mono_bold" to FontWeight.Bold,
    )
}

/** The Persian typefaces you supplied. Declared weights follow the file names, not the OS/2 table. */
fun persianFamily(f: PersianFont): FontFamily = when (f) {
    PersianFont.IranSansX -> FontFamily(Font(R.font.iransansx_medium, FontWeight.Medium))
    PersianFont.Kahroba -> FontFamily(
        Font(R.font.kahroba_thin, FontWeight.Thin),
        Font(R.font.kahroba_light, FontWeight.Light),
        Font(R.font.kahroba_medium, FontWeight.Medium),
        Font(R.font.kahroba_bold, FontWeight.Bold),
        Font(R.font.kahroba_black, FontWeight.Black),
    )
    PersianFont.Leila -> FontFamily(
        Font(R.font.leila_regular, FontWeight.Normal),
        Font(R.font.leila_bold, FontWeight.Bold),
    )
    PersianFont.Roozname -> FontFamily(Font(R.font.roozname, FontWeight.Normal))
    PersianFont.MfSadu -> FontFamily(
        Font(R.font.mf_sadu_thin, FontWeight.Thin),
        Font(R.font.mf_sadu_light, FontWeight.Light),
        Font(R.font.mf_sadu_regular, FontWeight.Normal),
        Font(R.font.mf_sadu_medium, FontWeight.Medium),
        Font(R.font.mf_sadu_bold, FontWeight.Bold),
    )
    PersianFont.Waw -> FontFamily(
        Font(R.font.waw_extralight, FontWeight.ExtraLight),
        Font(R.font.waw_demibold, FontWeight.SemiBold),
        Font(R.font.waw_bold, FontWeight.Bold),
        Font(R.font.waw_extrabold, FontWeight.ExtraBold),
        Font(R.font.waw_black, FontWeight.Black),
    )
    PersianFont.IranYekanX -> FontFamily(
        Font(R.font.iranyekanx_light, FontWeight.Light),
        Font(R.font.iranyekanx_regular, FontWeight.Normal),
        Font(R.font.iranyekanx_medium, FontWeight.Medium),
        Font(R.font.iranyekanx_bold, FontWeight.Bold),
    )
    PersianFont.Kalameh -> FontFamily(
        Font(R.font.kalameh_light, FontWeight.Light),
        Font(R.font.kalameh_regular, FontWeight.Normal),
        Font(R.font.kalameh_medium, FontWeight.Medium),
        Font(R.font.kalameh_bold, FontWeight.Bold),
    )
    PersianFont.Tajrid -> FontFamily(
        Font(R.font.tajrid_light, FontWeight.Light),
        Font(R.font.tajrid_regular, FontWeight.Normal),
        Font(R.font.tajrid_medium, FontWeight.Medium),
        Font(R.font.tajrid_bold, FontWeight.Bold),
    )
    PersianFont.Meem -> FontFamily(
        Font(R.font.meem_light, FontWeight.Light),
        Font(R.font.meem_regular, FontWeight.Normal),
        Font(R.font.meem_medium, FontWeight.Medium),
        Font(R.font.meem_bold, FontWeight.Bold),
    )
    PersianFont.Pofak -> FontFamily(
        Font(R.font.pofak_light, FontWeight.Light),
        Font(R.font.pofak_regular, FontWeight.Normal),
        Font(R.font.pofak_demibold, FontWeight.SemiBold),
        Font(R.font.pofak_black, FontWeight.Black),
    )
    PersianFont.Bavan -> FontFamily(
        Font(R.font.bavan_light, FontWeight.Light),
        Font(R.font.bavan_regular, FontWeight.Normal),
        Font(R.font.bavan_bold, FontWeight.Bold),
    )
    PersianFont.Hamrah -> FontFamily(Font(R.font.hamrah, FontWeight.Normal))
    PersianFont.Nimkat -> FontFamily(Font(R.font.nimkat, FontWeight.Normal))
    PersianFont.Onvan -> FontFamily(Font(R.font.onvan, FontWeight.Normal))
    PersianFont.Pesteh -> FontFamily(Font(R.font.pesteh, FontWeight.Normal))
    PersianFont.Gofteh -> FontFamily(Font(R.font.gofteh_heavy, FontWeight.Normal))
    PersianFont.ShivehSharp -> FontFamily(Font(R.font.shiveh_sharp, FontWeight.Normal))
    PersianFont.ShivehStencil -> FontFamily(Font(R.font.shiveh_stencil, FontWeight.Normal))
    PersianFont.ShivehSticky -> FontFamily(Font(R.font.shiveh_sticky, FontWeight.Normal))
    PersianFont.Dabir -> FontFamily(Font(R.font.dabir, FontWeight.Normal))
    PersianFont.DabirJadoo -> FontFamily(Font(R.font.dabir_jadoo, FontWeight.Normal))
    PersianFont.DabirMashq -> FontFamily(Font(R.font.dabir_mashq, FontWeight.Normal))
    PersianFont.MyBabyCutie -> FontFamily(
        Font(R.font.mybaby_cutie, FontWeight.Normal),
        Font(R.font.mybaby_cheeky, FontWeight.Bold),
    )
    PersianFont.MyBabyChubby -> FontFamily(Font(R.font.mybaby_chubby, FontWeight.Normal))
    PersianFont.MyBabyMini -> FontFamily(Font(R.font.mybaby_mini, FontWeight.Normal))
    PersianFont.Toodeh -> FontFamily(Font(R.font.toodeh, FontWeight.Normal))
}

/** Weight used for typed ink - picked per family because several have no "Regular" cut. */
fun persianInkWeight(f: PersianFont): FontWeight = when (f) {
    PersianFont.IranSansX -> FontWeight.Medium
    PersianFont.Kahroba -> FontWeight.Medium
    PersianFont.Leila -> FontWeight.Normal
    PersianFont.Roozname -> FontWeight.Normal
    PersianFont.MfSadu -> FontWeight.Normal
    PersianFont.Waw -> FontWeight.SemiBold
    // multi-weight families that ship a real Regular cut; the single-file faces are declared as Normal
    else -> FontWeight.Normal
}

/**
 * Font choices for a selected piece of text: every Latin and Persian face, addressed by a stable id
 * ("L:" / "P:" + enum name) that is stored with the span, so backups survive adding fonts later.
 */
object SpanFonts {
    fun idOf(f: LatinFont) = "L:" + f.name
    fun idOf(f: PersianFont) = "P:" + f.name

    fun latinOf(id: String?): LatinFont? =
        if (id != null && id.startsWith("L:")) LatinFont.entries.firstOrNull { it.name == id.substring(2) } else null

    fun persianOf(id: String?): PersianFont? =
        if (id != null && id.startsWith("P:")) PersianFont.entries.firstOrNull { it.name == id.substring(2) } else null

    /** Family + weight for [id]; null when the id is unknown (a font from a newer build): the line font is kept. */
    fun resolve(ctx: Context, id: String?): Pair<FontFamily, FontWeight>? {
        latinOf(id)?.let { return latinFamily(ctx, it) to FontWeight.Normal }
        persianOf(id)?.let { return persianFamily(it) to persianInkWeight(it) }
        return null
    }

    fun label(id: String?): String? = latinOf(id)?.label ?: persianOf(id)?.label
}

fun resolveFonts(ctx: Context, s: Settings) = ResolvedFonts(
    latin = latinFamily(ctx, s.latinFont),
    persian = persianFamily(s.persianFont),
    persianWeight = persianInkWeight(s.persianFont),
    chrome = latinFamily(ctx, LatinFont.CourierPrime),
)

@Composable
fun rememberFonts(s: Settings): ResolvedFonts {
    val ctx = LocalContext.current
    return remember(s.latinFont, s.persianFont) { resolveFonts(ctx, s) }
}
