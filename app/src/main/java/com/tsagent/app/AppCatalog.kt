package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * The owner's apps (29 projects), grouped by category. Logos are in assets/apps.
 * A web app opens inside TS Agent once its web address is set (the owner sets it). Native Android apps need an APK.
 * AI agent apps run on the main AI settings of this app.
 */
object AppCatalog {
    /** Price of every app in the catalog, in taka. */
    const val PRICE = 500

    val categories = listOf(
        "ai_agents" to "AI Agents",
        "earn_business" to "Earn & Business",
        "video_media" to "Video & Media",
        "web_design" to "Web & Design",
        "tools" to "Tools"
    )

    fun all(ctx: Context): List<JSONObject> {
        val text = ctx.assets.open("apps/catalog.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        return (0 until arr.length()).map { arr.getJSONObject(it) }
    }

    /** The web address set by the owner for an app, or empty. */
    fun webUrl(ctx: Context, id: String): String = Profiles.prefs(ctx).getString("app_url_$id", "") ?: ""

    fun setWebUrl(ctx: Context, id: String, url: String) = Profiles.prefs(ctx).edit().putString("app_url_$id", url.trim()).apply()

    fun logoPath(o: JSONObject): String? = if (o.optBoolean("logo")) "apps/${o.optString("id")}.png" else null
}
