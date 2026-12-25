package com.tsagent.app

import java.net.HttpURLConnection
import java.net.URL

/**
 * Source check (research): takes the links in a text, opens each one, and reports:
 * - whether it opens (status 200) and its page title
 * - the kind of site (official government or education, organisation, news, or other)
 * - a warning when the link is broken, or when it is a weak source (a short-link service, or no title).
 * It does not decide if a claim is true; it tells the owner which sources to read and check.
 */
object SourceCheck {
    data class Result(val url: String, val opens: Boolean, val title: String, val kind: String, val note: String)

    private val linkRe = Regex("https?://[^\\s)\\]>\"']+")
    private val shortLinks = listOf("bit.ly", "tinyurl", "goo.gl", "t.co", "is.gd", "ow.ly")

    fun links(text: String): List<String> = linkRe.findAll(text).map { it.value.trimEnd('.', ',', ';') }.distinct().take(8).toList()

    fun kindOf(host: String): String {
        val h = host.lowercase()
        return when {
            h.endsWith(".gov") || h.endsWith(".gov.bd") || h.endsWith(".gov.in") || h.contains(".gov.") -> "সরকারি"
            h.endsWith(".edu") || h.endsWith(".ac.uk") || h.endsWith(".edu.bd") || h.contains(".ac.") -> "শিক্ষা প্রতিষ্ঠান"
            h.endsWith(".org") -> "সংগঠন"
            listOf("who.int", "un.org", "worldbank.org", "nist.gov", "owasp.org", "developer.mozilla.org", "docs.", "wikipedia.org").any { h.contains(it) } -> "নির্ভরযোগ্য রেফারেন্স"
            else -> "সাধারণ ওয়েবসাইট"
        }
    }

    fun check(url: String): Result {
        val host = try { URL(url).host } catch (e: Exception) { "" }
        val kind = kindOf(host)
        val notes = mutableListOf<String>()
        if (shortLinks.any { host.contains(it) }) notes += "ছোট লিংক: আসল ঠিকানা যাচাই করুন"
        return try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 8000; c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", "TSAgentSourceCheck/1.0")
            val code = c.responseCode
            val body = if (code in 200..299) c.inputStream.bufferedReader().use { it.readText().take(60000) } else ""
            val title = Regex("<title[^>]*>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE).find(body)?.groupValues?.get(1)?.trim()?.take(120).orEmpty()
            if (code !in 200..299) { notes += "লিংক খোলেনি (স্ট্যাটাস $code)"; Result(url, false, "", kind, notes.joinToString("; ")) }
            else {
                if (title.isEmpty()) notes += "পেজের শিরোনাম পাওয়া যায়নি"
                Result(url, true, title, kind, notes.joinToString("; ").ifEmpty { "ঠিক আছে" })
            }
        } catch (e: Exception) {
            notes += "লিংক খোলা যায়নি"
            Result(url, false, "", kind, notes.joinToString("; "))
        }
    }

    /** A plain report for the owner: one line per source. */
    fun report(text: String): String {
        val ls = links(text)
        if (ls.isEmpty()) return "এই লেখায় কোনো সোর্স লিংক নেই।"
        return ls.joinToString("\n\n") { u ->
            val r = check(u)
            (if (r.opens) "✔ " else "✖ ") + u + "\n   ধরন: " + r.kind + (if (r.title.isNotEmpty()) "\n   শিরোনাম: " + r.title else "") + "\n   মন্তব্য: " + r.note
        } + "\n\nনোট: এটা লিংক ও ধরন দেখে। তথ্য সত্য কিনা তা নিজে পড়ে যাচাই করুন।"
    }
}
