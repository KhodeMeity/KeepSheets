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
}

/** Weight used for typed ink - picked per family because several have no "Regular" cut. */
fun persianInkWeight(f: PersianFont): FontWeight = when (f) {
    PersianFont.IranSansX -> FontWeight.Medium
    PersianFont.Kahroba -> FontWeight.Medium
    PersianFont.Leila -> FontWeight.Normal
    PersianFont.Roozname -> FontWeight.Normal
    PersianFont.MfSadu -> FontWeight.Normal
    PersianFont.Waw -> FontWeight.SemiBold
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
