package com.tsagent.app

import android.content.Context
import android.net.Uri
import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * A video sent in the chat: what is on screen and what is said.
 * With a Gemini key, Gemini gets the whole video (it hears the sound too).
 * Without one, the sound is written down by the server's speech-to-text, and a few frames are looked at by the vision AI.
 */
object VideoChat {
    private const val SYSTEM = "You describe videos for the owner in the owner's language, clearly and briefly. Do not invent what is not shown or said."

    fun analyze(ctx: Context, uri: Uri, question: String): String {
        val q = question.ifBlank { "এই ভিডিওতে কী আছে, কে কী বলছে, এবং কী করা উচিত?" }
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
        val mime = ctx.contentResolver.getType(uri) ?: "video/mp4"
        val hasGemini = !Profiles.prefs(ctx).getString("key_gemini", "").isNullOrBlank()
        if (hasGemini) {
            val frames = if (bytes.size > 18_000_000) VideoStudio.frames(ctx, uri) else emptyList()
            return Eyes.video(ctx, bytes, mime, q, frames)
        }
        // no Gemini key: the spoken words come from the server, the pictures from the vision AI
        val speech = transcribe(ctx, bytes, mime)
        val frames = VideoStudio.frames(ctx, uri).take(4)
        val visual = if (frames.isEmpty()) "" else try {
            Llm.completeVision(ctx, SYSTEM, "এই ভিডিওর ছবিগুলো দেখে কী হচ্ছে বলুন।", frames.map { "ফ্রেম" to it }, 600)
        } catch (e: Exception) { "" }
        val said = speech ?: "(কথাগুলো লেখা যায়নি। লগইন ও সার্ভারের ভয়েস লেখার সেটিং দেখুন।)"
        return Llm.complete(ctx, SYSTEM,
            "প্রশ্ন: $q\n\nভিডিওর দৃশ্য: ${visual.ifBlank { "(ছবি বোঝা যায়নি)" }}\n\nভিডিওতে যা বলা হয়েছে: $said\n\nএই দুটো মিলিয়ে প্রশ্নের উত্তর দিন।", 1200, false)
    }

    /** Speech to text on the server (owner's login and server key). Null when it cannot be done. */
    private fun transcribe(ctx: Context, bytes: ByteArray, mime: String): String? {
        if (bytes.isEmpty() || bytes.size > 24 * 1024 * 1024) return null
        val auth = try { SecretVault.decryptString(Profiles.prefs(ctx).getString("auth_token_enc", "").orEmpty()) } catch (e: Exception) { null }
        if (auth.isNullOrBlank() || Config.AI_SERVER.isBlank()) return null
        return try {
            val c = URL(Config.AI_SERVER.trimEnd('/') + "/api.php").openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 20000; c.readTimeout = 600000
            c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Authorization", "Bearer $auth")
            c.outputStream.use { it.write(JSONObject().put("action", "transcribe").put("name", "video.mp4").put("mime", mime)
                .put("data", Base64.encodeToString(bytes, Base64.NO_WRAP)).toString().toByteArray(Charsets.UTF_8)) }
            if (c.responseCode >= 400) null else JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optString("text").ifBlank { null }
        } catch (e: Exception) { null }
    }
}
