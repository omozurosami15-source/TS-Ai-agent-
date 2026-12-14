package com.tsagent.app

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Builds real Word (.docx) and Excel (.xlsx) files from plain text, without any library. */
object DocFile {
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun zip(parts: List<Pair<String, String>>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            for ((name, body) in parts) {
                z.putNextEntry(ZipEntry(name)); z.write(body.toByteArray(Charsets.UTF_8)); z.closeEntry()
            }
        }
        return bos.toByteArray()
    }

    private const val RELS = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
        "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"

    /** A Word document: one paragraph per line of text. */
    fun docx(text: String): ByteArray {
        val paras = text.lines().joinToString("") { line ->
            "<w:p><w:r><w:t xml:space=\"preserve\">${esc(line)}</w:t></w:r></w:p>"
        }
        val doc = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>$paras<w:sectPr/></w:body></w:document>"
        val types = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>"
        val rels = RELS + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>"
        return zip(listOf("[Content_Types].xml" to types, "_rels/.rels" to rels, "word/document.xml" to doc))
    }

    /** A PDF with the text, Helvetica, A4, about 50 lines per page. Plain ASCII text prints well; other scripts may not show. */
    fun pdf(text: String): ByteArray {
        val lines = text.lines().flatMap { wrap(it, 95) }
        val pages = lines.chunked(50).ifEmpty { listOf(emptyList()) }
        val out = ByteArrayOutputStream()
        val offsets = ArrayList<Int>()
        fun w(s: String) = out.write(s.toByteArray(Charsets.ISO_8859_1))
        val n = pages.size
        // object numbers: 1 catalog, 2 pages, 3 font, then (page, content) pairs from 4
        w("%PDF-1.4\n")
        offsets.add(out.size()); w("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n")
        val kids = (0 until n).joinToString(" ") { "${4 + it * 2} 0 R" }
        offsets.add(out.size()); w("2 0 obj << /Type /Pages /Kids [ $kids ] /Count $n >> endobj\n")
        offsets.add(out.size()); w("3 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n")
        for ((i, pg) in pages.withIndex()) {
            val pageObj = 4 + i * 2; val contentObj = pageObj + 1
            offsets.add(out.size())
            w("$pageObj 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 3 0 R >> >> /Contents $contentObj 0 R >> endobj\n")
            val sb = StringBuilder("BT /F1 11 Tf 14 TL 50 790 Td\n")
            for (l in pg) sb.append("(").append(pdfEsc(l)).append(") Tj T*\n")
            sb.append("ET")
            val body = sb.toString().toByteArray(Charsets.ISO_8859_1)
            offsets.add(out.size())
            w("$contentObj 0 obj << /Length ${body.size} >> stream\n"); out.write(body); w("\nendstream endobj\n")
        }
        val xref = out.size()
        val total = 4 + n * 2
        w("xref\n0 $total\n0000000000 65535 f \n")
        for (o in offsets) w(String.format("%010d 00000 n \n", o))
        w("trailer << /Size $total /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        return out.toByteArray()
    }

    private fun pdfEsc(s: String) = s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
        .map { if (it.code in 32..126) it else '?' }.joinToString("")

    private fun wrap(s: String, width: Int): List<String> {
        if (s.length <= width) return listOf(s)
        val out = ArrayList<String>(); var rest = s
        while (rest.length > width) { val cut = rest.lastIndexOf(' ', width).let { if (it <= 0) width else it }; out.add(rest.substring(0, cut)); rest = rest.substring(cut).trimStart() }
        out.add(rest); return out
    }

    /**
     * An Excel sheet with a styled header (bold, coloured, bordered), bordered cells, real numbers,
     * formulas (a cell that starts with = is a formula), and column widths. Each line is a row;
     * cells are split by |, then tab, then comma. Images are not added yet.
     */
    fun xlsx(text: String): ByteArray {
        val rows = text.lines().filter { it.isNotBlank() }.map { line ->
            when {
                line.contains("|") -> line.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                line.contains("\t") -> line.split("\t").map { it.trim() }
                line.contains(",") -> line.split(",").map { it.trim() }
                else -> listOf(line.trim())
            }
        }
        val width = rows.maxOfOrNull { it.size } ?: 1
        val num = Regex("^-?[0-9]+(\\.[0-9]+)?$")
        val data = StringBuilder()
        for ((r, cells) in rows.withIndex()) {
            val header = r == 0 && rows.size > 1
            data.append("<row r=\"${r + 1}\">")
            for ((c, v) in cells.withIndex()) {
                val ref = colName(c) + (r + 1)
                val style = if (header) 1 else 2
                when {
                    v.startsWith("=") -> data.append("<c r=\"$ref\" s=\"$style\"><f>${esc(v.substring(1))}</f></c>")
                    !header && num.matches(v) -> data.append("<c r=\"$ref\" s=\"3\"><v>$v</v></c>")
                    else -> data.append("<c r=\"$ref\" s=\"$style\" t=\"inlineStr\"><is><t>${esc(v)}</t></is></c>")
                }
            }
            data.append("</row>")
        }
        val cols = (1..width).joinToString("") { "<col min=\"$it\" max=\"$it\" width=\"22\" customWidth=\"1\"/>" }
        val sheet = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><cols>$cols</cols><sheetData>$data</sheetData></worksheet>"
        val styles = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">" +
            "<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"#,##0.00\"/></numFmts>" +
            "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font></fonts>" +
            "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>" +
            "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF1F4E79\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>" +
            "<borders count=\"2\"><border><left/><right/><top/><bottom/><diagonal/></border>" +
            "<border><left style=\"thin\"><color rgb=\"FF9AA5B1\"/></left><right style=\"thin\"><color rgb=\"FF9AA5B1\"/></right>" +
            "<top style=\"thin\"><color rgb=\"FF9AA5B1\"/></top><bottom style=\"thin\"><color rgb=\"FF9AA5B1\"/></bottom><diagonal/></border></borders>" +
            "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
            "<cellXfs count=\"4\">" +
            "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
            "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\"/></xf>" +
            "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\"/>" +
            "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\"/>" +
            "</cellXfs></styleSheet>"
        val wb = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<sheets><sheet name=\"Sheet1\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>"
        val types = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
            "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
            "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/></Types>"
        val rels = RELS + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>"
        val wbRels = RELS + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
            "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>"
        return zip(listOf("[Content_Types].xml" to types, "_rels/.rels" to rels, "xl/workbook.xml" to wb,
            "xl/_rels/workbook.xml.rels" to wbRels, "xl/styles.xml" to styles, "xl/worksheets/sheet1.xml" to sheet))
    }

    private fun colName(c: Int): String {
        var n = c + 1; val sb = StringBuilder()
        while (n > 0) { val m = (n - 1) % 26; sb.insert(0, ('A' + m)); n = (n - 1) / 26 }
        return sb.toString()
    }
}
