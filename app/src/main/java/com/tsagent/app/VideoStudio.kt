package com.tsagent.app

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/** Gallery videos (newest first), frame sampling for analysis, and the caption writer (Gemini). */
object VideoStudio {
    class Clip(val uri: Uri, val name: String, val seconds: Long, val added: Long)

    /** Videos from the gallery, newest first. Needs the video permission (READ_MEDIA_VIDEO). */
    fun clips(ctx: Context, limit: Int = 30): List<Clip> {
        val out = ArrayList<Clip>()
        val proj = arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.DURATION, MediaStore.Video.Media.DATE_ADDED)
        ctx.contentResolver.query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, proj, null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC")?.use { c ->
            while (c.moveToNext() && out.size < limit) {
                val id = c.getLong(0)
                out += Clip(android.content.ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id), c.getString(1) ?: "video", c.getLong(2) / 1000, c.getLong(3))
            }
        }
        return out
    }

    /** Up to four still frames spread across the video, as JPEG bytes. */
    fun frames(ctx: Context, uri: Uri): List<ByteArray> {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(ctx, uri)
            val dur = (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) * 1000
            val points = listOf(0.1, 0.35, 0.6, 0.85).map { (dur * it).toLong() }
            points.mapNotNull { t ->
                r.getFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { bmp ->
                    val small = if (maxOf(bmp.width, bmp.height) > 640) {
                        val f = 640f / maxOf(bmp.width, bmp.height)
                        Bitmap.createScaledBitmap(bmp, (bmp.width * f).toInt(), (bmp.height * f).toInt(), true)
                    } else bmp
                    ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray()
                }
            }
        } finally { try { r.release() } catch (e: Exception) { } }
    }

    class Caption(val title: String, val description: String, val hashtags: List<String>, val kind: String)

    /** Looks at the frames and writes a title, a description, the kind of video, and hashtags. */
    fun writeCaption(ctx: Context, clipName: String, seconds: Long, frames: List<ByteArray>, platform: String, language: String): Caption {
        val parts = ArrayList<JSONObject>()
        for (f in frames) parts += Gemini.inlinePart("image/jpeg", f)
        val prompt = "These are frames from one short video (file name: $clipName, length about $seconds seconds). " +
            "Analyse what kind of video it is (for example a tutorial, comedy, product, vlog, dance, news, travel). " +
            "Write for $platform. Language: $language. " +
            "Return ONLY a JSON object: {\"kind\":\"...\",\"title\":\"...\",\"description\":\"...\",\"hashtags\":[\"#...\"]}. " +
            "The title is catchy and under 90 characters. The description is 2 to 4 short paragraphs that describe what the viewer sees, with a call to action. " +
            "Give 8 to 15 relevant hashtags, no spaces inside a hashtag. No emojis."
        parts += Gemini.textPart(prompt)
        val (raw, _) = Gemini.call(ctx, "You write professional video titles, descriptions and hashtags.", parts, 1500, null, false)
        val a = raw.indexOf('{'); val b = raw.lastIndexOf('}')
        if (a < 0 || b <= a) throw Exception("The AI did not return the caption format. Try again.")
        val j = JSONObject(raw.substring(a, b + 1))
        val tags = j.optJSONArray("hashtags")?.let { arr -> (0 until arr.length()).map { arr.getString(it).trim().let { t -> if (t.startsWith("#")) t else "#$t" } } } ?: emptyList()
        return Caption(j.optString("title"), j.optString("description"), tags, j.optString("kind"))
    }
}
