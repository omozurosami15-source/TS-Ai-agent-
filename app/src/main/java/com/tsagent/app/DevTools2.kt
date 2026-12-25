package com.tsagent.app

import java.io.StringReader
import java.io.StringWriter
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.xml.sax.InputSource

/** Blueprint 2.5 developer tools that run on the phone: XML format, Markdown to HTML, SQL format, CSS gradient, minify. */
object DevTools2 {
    fun formatXml(text: String): String {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(InputSource(StringReader(text.trim())))
        val t = TransformerFactory.newInstance().newTransformer()
        t.setOutputProperty(OutputKeys.INDENT, "yes")
        t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2")
        val w = StringWriter()
        t.transform(DOMSource(doc), StreamResult(w))
        return w.toString()
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    /** Headings, bold, italic, inline code, links, and simple lists and paragraphs. */
    fun markdownToHtml(md: String): String {
        val out = StringBuilder()
        var inList = false
        for (raw in md.lines()) {
            val line = esc(raw.trimEnd())
            val item = Regex("^\\s*[-*] (.*)$").find(line)
            if (item != null) {
                if (!inList) { out.append("<ul>\n"); inList = true }
                out.append("<li>").append(inline(item.groupValues[1])).append("</li>\n")
                continue
            }
            if (inList) { out.append("</ul>\n"); inList = false }
            val h = Regex("^(#{1,6}) (.*)$").find(line)
            when {
                h != null -> out.append("<h${h.groupValues[1].length}>").append(inline(h.groupValues[2])).append("</h${h.groupValues[1].length}>\n")
                line.isBlank() -> {}
                else -> out.append("<p>").append(inline(line)).append("</p>\n")
            }
        }
        if (inList) out.append("</ul>\n")
        return out.toString()
    }

    private fun inline(s: String): String = s
        .replace(Regex("`([^`]+)`"), "<code>$1</code>")
        .replace(Regex("\\*\\*([^*]+)\\*\\*"), "<strong>$1</strong>")
        .replace(Regex("\\*([^*]+)\\*"), "<em>$1</em>")
        .replace(Regex("\\[([^\\]]+)\\]\\(([^)\\s]+)\\)")) { "<a href=\"" + it.groupValues[2] + "\">" + it.groupValues[1] + "</a>" }

    /** Puts the main SQL words in capitals and starts each main clause on a new line. */
    fun formatSql(sql: String): String {
        var s = sql.trim().replace(Regex("\\s+"), " ")
        for (k in listOf("select", "from", "where", "group by", "order by", "having", "limit", "join", "left join", "right join", "inner join", "union", "values", "set")) {
            s = s.replace(Regex("(?i)\\b" + k.replace(" ", "\\s+") + "\\b"), "\n" + k.uppercase())
        }
        s = s.replace(Regex("(?i)\\b(and|or)\\b"), "\n    $1").replace(Regex("(?i)\\bon\\b"), "ON")
        return s.trim().lines().joinToString("\n") { it.trim() }.replace(Regex("\\n(?=[A-Z])"), "\n")
    }

    fun cssGradient(c1: String, c2: String, direction: String): String =
        "background: linear-gradient($direction, $c1, $c2);"

    /** Removes comments and extra spaces from CSS (safe). For JS only the simple comment removal is applied; check the result. */
    fun minify(code: String, css: Boolean): String {
        var s = code.replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
        if (!css) s = s.replace(Regex("(?m)^\\s*//.*$"), "")
        return s.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(if (css) "" else "\n")
            .let { if (css) it.replace(Regex("\\s*([{};:,>])\\s*"), "$1") else it }
    }
}
