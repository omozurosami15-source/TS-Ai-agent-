package com.tsagent.app

import android.content.Context
import org.json.JSONArray

/** Blueprint 2.6-2.8 small tools: citation (on the phone), fact comparison, product description, thumbnail concept (AI text), and urgent-word alerts for Telegram. */
object ResearchBizContent {
    /** A citation in a plain style: Author. Title. Site. Date. URL (accessed date). */
    fun citation(author: String, title: String, site: String, date: String, url: String, accessed: String): String {
        val parts = listOf(
            author.trim().ifBlank { "লেখক অজানা" } + ".",
            "\"" + title.trim() + "\".",
            if (site.isNotBlank()) site.trim() + "." else "",
            if (date.isNotBlank()) date.trim() + "." else "",
            "সংগ্রহ: " + accessed.trim() + "." ,
            url.trim()
        )
        return parts.filter { it.isNotBlank() }.joinToString(" ")
    }

    fun factPrompt(topic: String, a: String, b: String): String =
        "Compare these two sources about \"$topic\" in a table: claim, source A says, source B says, agree or differ. Then say which claims need checking. Source A: $a\nSource B: $b"

    fun productPrompt(product: String, features: String): String =
        "Write a clear, honest product description in the user's language: a short headline, 3 benefits, the key specs, and a call to action. Product: $product. Features: $features. Do not invent specs."

    fun thumbnailPrompt(title: String): String =
        "Give 3 thumbnail concepts for a video titled \"$title\": the main image, the text (max 4 words), the colours, and why it attracts a click. Keep it honest; no fake claims."

    // Telegram: urgent-word alerts (the owner is told; nothing is replied automatically for these)
    private const val WORDS = "tg_alert_words"
    fun alertWords(ctx: Context): List<String> = (Profiles.prefs(ctx).getString(WORDS, "জরুরি,টাকা,পেমেন্ট,urgent,payment,bkash,nagad") ?: "").split(",").map { it.trim() }.filter { it.isNotEmpty() }
    fun setAlertWords(ctx: Context, csv: String) = Profiles.prefs(ctx).edit().putString(WORDS, csv).apply()
    fun isUrgent(ctx: Context, text: String): Boolean { val t = text.lowercase(); return alertWords(ctx).any { t.contains(it.lowercase()) } }
}
