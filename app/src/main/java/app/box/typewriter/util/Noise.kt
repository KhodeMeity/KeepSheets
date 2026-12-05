package app.box.typewriter.util

import android.graphics.Bitmap
import android.graphics.Color as AColor
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.random.Random

/** Tileable paper grain: sparse, faint speckles (dark on day paper, light on night paper). */
object PaperGrain {
    private val cache = HashMap<Boolean, ShaderBrush>()

    fun brush(dark: Boolean): ShaderBrush = cache.getOrPut(dark) {
        val size = 160
        val rnd = Random(if (dark) 11 else 5)
        val px = IntArray(size * size)
        for (i in px.indices) {
            val r = rnd.nextFloat()
            px[i] = when {
                r < 0.30f -> {
                    val a = rnd.nextInt(5, 24)
                    if (dark) AColor.argb(a, 235, 228, 215) else AColor.argb(a, 70, 55, 40)
                }
                r < 0.305f -> { // rare fibre fleck
                    if (dark) AColor.argb(40, 235, 228, 215) else AColor.argb(46, 70, 55, 40)
                }
                else -> 0
            }
        }
        val bmp = Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}
