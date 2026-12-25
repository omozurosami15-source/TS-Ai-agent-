package com.tsagent.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

/**
 * Picture search for answers. The AI marks a spot with [IMG: words]; the app finds up to 3 matching pictures
 * (Pexels, with the owner's free key) and shows them under the answer, like the big chat apps do.
 */
object ImageSearch {
    private val tag = Regex("\\[IMG:\\s*([^\\]]+)\\]")

    /** Removes the tags from the text and returns the search words. */
    fun extract(text: String): Pair<String, List<String>> {
        val queries = tag.findAll(text).map { it.groupValues[1].trim() }.filter { it.isNotEmpty() }.toList()
        return tag.replace(text, "").trim() to queries
    }

    /** Up to 3 picture URLs for one search. Empty if there is no key or no result. */
    fun urls(query: String): List<String> {
        if (Config.PEXELS_KEY.isBlank()) return emptyList()
        return try {
            val c = URL("https://api.pexels.com/v1/search?per_page=3&query=" + URLEncoder.encode(query, "UTF-8")).openConnection() as java.net.HttpURLConnection
            c.setRequestProperty("Authorization", Config.PEXELS_KEY)
            c.connectTimeout = 15000; c.readTimeout = 20000
            val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val photos = j.optJSONArray("photos") ?: return emptyList()
            (0 until photos.length()).map { photos.getJSONObject(it).getJSONObject("src").getString("medium") }
        } catch (e: Exception) { emptyList() }
    }

    fun load(url: String): Bitmap? = try {
        URL(url).openStream().use { BitmapFactory.decodeStream(it) }
    } catch (e: Exception) { null }
}
