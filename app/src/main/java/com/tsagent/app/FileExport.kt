package com.tsagent.app

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Makes a ZIP or a PDF from text (a code file or a chat answer) and saves it to Downloads/TS Agent. */
object FileExport {
    /** A ZIP with the text as one file. */
    fun zip(name: String, text: String): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            z.putNextEntry(ZipEntry(name)); z.write(text.toByteArray(Charsets.UTF_8)); z.closeEntry()
        }
        return bos.toByteArray()
    }

    /** A PDF with the text, monospaced, many lines per page, wrapped to the page width. */
    fun pdf(text: String): ByteArray {
        val doc = PdfDocument()
        val paint = Paint().apply { typeface = Typeface.MONOSPACE; textSize = 9f; color = Color.BLACK; isAntiAlias = true }
        val lineH = 12f
        val maxChars = 92
        val lines = text.lines().flatMap { l -> if (l.length <= maxChars) listOf(l) else l.chunked(maxChars) }
        val perPage = 60
        var pageNo = 0
        var i = 0
        if (lines.isEmpty()) { doc.finishPage(doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())); }
        while (i < lines.size) {
            pageNo++
            val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo).create())
            var y = 40f
            for (k in 0 until perPage) {
                if (i >= lines.size) break
                page.canvas.drawText(lines[i], 30f, y, paint)
                y += lineH; i++
            }
            doc.finishPage(page)
        }
        val out = ByteArrayOutputStream(); doc.writeTo(out); doc.close()
        return out.toByteArray()
    }

    /** Saves the bytes and returns the name used. */
    fun save(ctx: Context, baseName: String, ext: String, bytes: ByteArray): String {
        val name = baseName.substringBeforeLast('.') + "-" + (System.currentTimeMillis() / 1000) + "." + ext
        FileOut.save(ctx, name, bytes)
        return name
    }
}
