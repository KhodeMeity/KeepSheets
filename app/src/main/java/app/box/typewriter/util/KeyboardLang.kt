package app.box.typewriter.util

import android.content.Context
import android.view.inputmethod.InputMethodManager
import java.util.Locale

/** Looks at the keyboard that is active right now (Persian, English, ...). */
object KeyboardLang {
    private val RTL = setOf("fa", "ar", "ur", "he", "iw", "ps", "ckb", "ku", "sd", "yi")

    /** true = a right-to-left keyboard (e.g. Persian), false = another language, null = unknown. */
    @Suppress("DEPRECATION")
    fun isRtl(ctx: Context): Boolean? {
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return null
        val subtype = runCatching { imm.currentInputMethodSubtype }.getOrNull() ?: return null
        var tag: String = subtype.languageTag ?: ""
        if (tag.isBlank()) tag = subtype.locale ?: ""
        if (tag.isBlank()) return null
        val lang = tag.replace('_', '-').substringBefore('-').lowercase(Locale.ROOT)
        return lang in RTL
    }
}
