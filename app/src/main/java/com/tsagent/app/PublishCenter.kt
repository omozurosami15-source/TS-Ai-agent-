package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Publish queue: each post has a title, description, hashtags and tags, and one package per platform
 * (YouTube, TikTok, Facebook, Instagram) with that platform's length limits. Nothing is published here:
 * a post must be approved by the owner, and publishing needs the platform connection (see connectors).
 */
object PublishCenter {
    private const val KEY = "publish_queue"
    val platforms = listOf("youtube", "tiktok", "facebook", "instagram", "telegram")

    fun all(ctx: Context): List<JSONObject> {
        val a = try { JSONArray(Profiles.prefs(ctx).getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    private fun save(ctx: Context, items: List<JSONObject>) {
        val a = JSONArray(); items.forEach { a.put(it) }
        Profiles.prefs(ctx).edit().putString(KEY, a.toString()).apply()
    }

    fun add(ctx: Context, title: String, description: String, hashtags: String): String {
        val id = "p" + System.currentTimeMillis().toString(36)
        val item = JSONObject().put("id", id).put("title", title).put("description", description)
            .put("hashtags", hashtags).put("status", "draft").put("created", System.currentTimeMillis())
        save(ctx, all(ctx) + item)
        return id
    }

    fun approve(ctx: Context, id: String) = update(ctx, id) { it.put("status", "approved").put("approved_at", System.currentTimeMillis()) }

    /** Records the result of one platform for a post. */
    fun setResult(ctx: Context, id: String, platform: String, result: String) = update(ctx, id) {
        val r = try { JSONObject(it.optString("results", "{}")) } catch (e: Exception) { JSONObject() }
        r.put(platform, result); it.put("results", r.toString())
    }

    fun remove(ctx: Context, id: String) = save(ctx, all(ctx).filter { it.optString("id") != id })

    private fun update(ctx: Context, id: String, edit: (JSONObject) -> Unit) {
        val items = all(ctx)
        items.firstOrNull { it.optString("id") == id }?.let { edit(it) }
        save(ctx, items)
    }

    /** The text for one platform, shortened to its limit and with the hashtags. */
    fun packageFor(post: JSONObject, platform: String): String {
        val tags = post.optString("hashtags").trim()
        val title = post.optString("title").trim()
        val desc = post.optString("description").trim()
        return when (platform) {
            "youtube" -> "Title: " + title.take(100) + "\n\nDescription:\n" + desc.take(4900) + "\n\n" + tags.take(400)
            "tiktok" -> (title + "\n" + desc + "\n" + tags).take(2200)
            "facebook" -> (title + "\n\n" + desc + "\n\n" + tags).take(63000)
            "instagram" -> (title + "\n\n" + desc + "\n\n" + tags).take(2200)
            "telegram" -> (title + "\n\n" + desc + "\n\n" + tags).take(4096)
            else -> (title + "\n" + desc).take(2000)
        }
    }

    /** Publishing is allowed only when the post is approved AND the platform is connected. */
    fun canPublish(post: JSONObject, platformConnected: Boolean): Boolean =
        post.optString("status") == "approved" && platformConnected
}
