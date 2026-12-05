package app.box.typewriter.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import app.box.typewriter.ui.editor.LINE_HEIGHT_FACTOR
import app.box.typewriter.ui.editor.LineStyles
import app.box.typewriter.ui.editor.computeDirections
import app.box.typewriter.ui.editor.measureLine
import app.box.typewriter.ui.editor.naturalWidth
import app.box.typewriter.ui.theme.BoxColors
import app.box.typewriter.ui.theme.ResolvedFonts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Exporter {
        private fun exportsDir(ctx: Context) = File(ctx.cacheDir, "exports").apply { mkdirs() }
    private fun stamp() = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())

    fun shareText(ctx: Context, text: String) {
        val f = File(exportsDir(ctx), "KeepSheets-note-${stamp()}.txt")
        f.writeText(text, Charsets.UTF_8)
        share(ctx, f, "text/plain")
    }

    fun share(ctx: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, "Share note").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /**
     * Renders the whole note as one tall, paper-styled PNG (1080px wide).
     * The picture is an exact scaled copy of the editor: [refRatio] is the editor's font size divided by
     * its text width, and the photo sits where it was dragged ([photoX] / [photoY], null = default).
     */
    suspend fun renderPng(
        ctx: Context,
        text: String,
        imagePath: String?,
        colors: BoxColors,
        fonts: ResolvedFonts,
        grain: Boolean,
        refRatio: Float,
        photoX: Float?,
        photoY: Float?,
        photoScale: Float?,
        defaultRtl: Boolean,
    ): File = withContext(Dispatchers.Default) {
        val density = Density(1f, 1f) // 1sp == 1px keeps the export resolution independent of the phone
        val measurer = TextMeasurer(createFontFamilyResolver(ctx), density, LayoutDirection.Ltr, 32)

        val width = 1080
        val pad = 88f
        val inner = (width - 2 * pad).toInt()
        val lines = text.trimEnd().split('\n')
        val dirs = computeDirections(lines, defaultRtl)

        fun stylesFor(px: Float) = LineStyles(
            latin = TextStyle(
                fontFamily = fonts.latin, fontSize = px.sp, color = colors.ink, letterSpacing = 0.05.em,
            ),
            persian = TextStyle(
                fontFamily = fonts.persian, fontWeight = fonts.persianWeight,
                fontSize = (px * 1.05f).sp, color = colors.ink,
            ),
        )

        var px = if (refRatio > 0f) inner * refRatio else 40f
        var styles = stylesFor(px)
        val widest = lines.indices.maxOfOrNull { naturalWidth(measurer, lines[it], dirs[it], styles) } ?: 0f
        if (widest > inner) {
            px *= inner / widest * 0.98f
            styles = stylesFor(px)
        }
        val lh = px * LINE_HEIGHT_FACTOR

        val photo: ImageBitmap? = imagePath?.let { BitmapFactory.decodeFile(it) }?.asImageBitmap()
        var pw = 0f
        var ph = 0f
        var photoLeft = 0f
        var photoTopRel = 0f // top edge of the photo relative to the top of the first line
        if (photo != null) {
            val ps = PhotoFrame.size(photo.width, photo.height, inner.toFloat(), photoScale)
            pw = ps.width
            ph = ps.height
            photoLeft = pad + (photoX ?: PhotoFrame.DEFAULT_X) * inner
            photoTopRel = (photoY ?: PhotoFrame.defaultY(pw, ph, lh)) * lh
        }
        // If the photo sits above the first line, push the text down to make room for it.
        val shift = if (photo != null) PhotoFrame.topShift(photoTopRel, pw) else 0f
        val textTop = pad + shift
        val textBottom = textTop + lines.size * lh
        val photoBottom = if (photo != null) textTop + photoTopRel + ph + (PhotoFrame.BOTTOM + 0.05f) * pw else 0f

        val height = maxOf((maxOf(textBottom, photoBottom) + pad + 70f).toInt(), 1350)
        val image = ImageBitmap(width, height)

        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat())) {
            drawRect(colors.paper)
            if (grain) drawRect(PaperGrain.brush(colors.dark))

            if (photo != null) {
                drawTapedPhoto(photo, photoLeft, textTop + photoTopRel, pw, ph)
            }

            var y = textTop
            for (i in lines.indices) {
                val line = lines[i]
                if (line.isNotEmpty()) {
                    val layout = measureLine(measurer, line, dirs[i], styles, inner)
                    val ty = y + (lh - layout.size.height) / 2f
                    drawText(layout, topLeft = Offset(pad + 0.8f, ty + 0.6f), alpha = 0.28f)
                    drawText(layout, topLeft = Offset(pad, ty))
                }
                y += lh
            }

            val mark = measurer.measure(
                "KEEP SHEETS",
                TextStyle(
                    fontFamily = fonts.chrome, fontSize = 26.sp,
                    color = colors.ink.copy(alpha = 0.35f), letterSpacing = 0.3.em,
                ),
                softWrap = false, maxLines = 1,
            )
            drawText(mark, topLeft = Offset(width - pad - mark.size.width, height - 56f - mark.size.height / 2f))
        }

        val out = File(exportsDir(ctx), "KeepSheets-note-${stamp()}.png")
        out.outputStream().use { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        out
    }
}
