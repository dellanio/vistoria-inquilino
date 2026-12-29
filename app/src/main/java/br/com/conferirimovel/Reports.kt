package br.com.conferirimovel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.io.OutputStream

fun preview(file: File, limit: Int): Bitmap {
    val info = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, info)
    val largest = maxOf(info.outWidth, info.outHeight)
    if (largest < 1) throw IOException("A imagem não pôde ser lida.")
    var sample = 1
    while (largest / sample > limit) sample *= 2
    val bitmap = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: throw IOException("Falha ao abrir a foto.")
    val exif = ExifInterface(file)
    val matrix = Matrix()
    if (exif.isFlipped) matrix.postScale(-1f, 1f)
    matrix.postRotate(exif.rotationDegrees.toFloat())
    if (matrix.isIdentity) return bitmap
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        .also { if (it !== bitmap) bitmap.recycle() }
}

// Alguns adaptadores nativos de PDF consomem a exceção de escrita.
// Guarde a primeira falha para que o chamador não registre uma cópia incompleta.
private class CheckedSink(private val output: OutputStream) : OutputStream() {
    var failure: IOException? = null
        private set
    override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
    override fun write(b: ByteArray, off: Int, len: Int) {
        failure?.let { throw it }
        try {
            output.write(b, off, len)
        } catch (e: IOException) {
            failure = e
            throw e
        }
    }
}

object Reports {
    fun write(archive: Archive, i: Inspection, only: Boolean, date: String, out: OutputStream) {
        require(i.toRecheck == 0) { "Revise os itens vinculados ao laudo anterior." }
        val title = if (only) "Ressalvas à vistoria de entrada" else "Registro de entrada"
        val doc = PdfDocument()
        val pen = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val dark = Color.rgb(25, 40, 36)
        val green = Color.rgb(0, 74, 61)
        val ink = Color.rgb(70, 85, 79)
        var page: PdfDocument.Page? = null
        var number = 0
        var y = 0f
        fun font(size: Float, strong: Boolean = false, color: Int = dark) {
            pen.textSize = size
            pen.typeface = if (strong) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            pen.color = color
        }
        fun finish() {
            page?.let { doc.finishPage(it) }
            page = null
        }
        fun newPage() {
            finish()
            number++
            val p = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, number).create())
            page = p
            font(11f, true, green)
            p.canvas.drawText(title, 40f, 36f, pen)
            font(10f, false, ink)
            p.canvas.drawText("Pág. " + number, 506f, 36f, pen)
            p.canvas.drawLine(40f, 47f, 555f, 47f, pen)
            p.canvas.drawLine(40f, 795f, 555f, 795f, pen)
            p.canvas.drawText("Conferir imóvel   ·   " + i.id.take(8) + "   ·   " + displayTime(date), 40f, 814f, pen)
            y = 70f
        }
        fun roomFor(height: Float) {
            if (y + height > 785f) newPage()
        }
        fun paragraph(value: String, size: Float = 11f, bold: Boolean = false, color: Int = dark) {
            font(size, bold, color)
            val lines = ReportRules.wrap(value, 512f) { pen.measureText(it) }
            lines.forEach { line ->
                roomFor(size * 1.5f)
                font(size, bold, color)
                checkNotNull(page).canvas.drawText(line, 40f, y, pen)
                y += size * 1.45f
            }
        }
        try {
            newPage()
            paragraph(i.property, 19f, true, green)
            paragraph("Início do registro em " + displayTime(i.created))
            paragraph("Emissão em " + displayTime(date))
            if (i.date.isNotBlank()) paragraph("Prazo informado pelo usuário — " + i.date)
            if (i.channel.isNotBlank()) paragraph("Canal informado — " + i.channel)
            if (only) {
                paragraph("Solicito a inclusão destas " + i.disputes + " ressalva(s) no registro de entrada.")
            } else {
                paragraph("Itens conferidos — " + i.checked + " de " + i.items.size + ". Ressalvas — " + i.disputes)
                if (i.checked < i.items.size) paragraph("Registro parcial. Há itens não conferidos.", bold = true)
            }
            i.source?.let { source ->
                archive.verified(i, source)
                paragraph("Laudo de referência · anexado em " + displayTime(source.created), 10f)
                paragraph("SHA-256  " + source.sha, 9f)
            }
            y += 6f
            paragraph("Registro elaborado pelo usuário. Datas e horas vêm do aparelho. Os hashes permitem conferir os arquivos originais e não atestam autoria ou data de criação.", 10f, color = ink)
            val rows = i.selected(only)
            // PdfDocument pode reter pixels até writeTo. Os originais não sofrem redução.
            val count = rows.sumOf { it.second.photos.size }.coerceAtLeast(1)
            val limit = kotlin.math.sqrt(16_000_000.0 / count).toInt().coerceIn(240, 1440)
            rows.forEach { (room, item) ->
                y += 12f
                roomFor(66f)
                val ref = room + " / " + item.name
                paragraph(ref, 14f, true, green)
                paragraph(item.condition.label + if (item.dispute) "  ·  Diverge do laudo" else "", 11f, true)
                if (item.page.isNotBlank()) paragraph("Página informada — " + item.page)
                if (item.declared.isNotBlank()) paragraph("No laudo — " + item.declared)
                if (item.note.isNotBlank()) paragraph("Observação — " + item.note)
                item.photos.forEachIndexed { index, image ->
                    val original = archive.verified(i, image)
                    val bmp = preview(original, limit)
                    try {
                        val scale = minOf(510f / bmp.width, 255f / bmp.height)
                        val w = bmp.width * scale
                        val h = bmp.height * scale
                        roomFor(h + 104f)
                        y += 6f
                        val box = RectF(40f, y, 40f + w, y + h)
                        checkNotNull(page).canvas.drawBitmap(bmp, null, box, pen)
                        y += h + 14f
                        paragraph(ref + " · Foto " + (index + 1) + " · " + displayTime(image.created), 10f, true)
                        paragraph("Original  " + image.name, 9f, color = ink)
                        paragraph("SHA-256  " + image.sha, 9f, color = ink)
                    } finally {
                        bmp.recycle()
                    }
                }
            }
            roomFor(130f)
            y += 22f
            paragraph("Assinaturas opcionais para ciência", 12f, true, green)
            y += 45f
            val canvas = checkNotNull(page).canvas
            font(10f)
            canvas.drawLine(40f, y, 279f, y, pen)
            canvas.drawLine(315f, y, 555f, y, pen)
            canvas.drawText("Inquilino e data", 40f, y + 15f, pen)
            canvas.drawText("Locador ou representante e data", 315f, y + 15f, pen)
            finish()
            val checked = CheckedSink(out)
            doc.writeTo(checked)
            checked.failure?.let { throw it }
            out.flush()
        } finally {
            finish()
            doc.close()
        }
    }
}
