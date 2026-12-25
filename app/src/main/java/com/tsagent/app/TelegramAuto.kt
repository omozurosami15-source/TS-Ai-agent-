package com.tsagent.app

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Telegram Business automation (the bot is connected in Telegram: Settings > Business > Chatbots).
 * The bot then receives the PRIVATE messages sent to the owner's account (not group or channel messages).
 * The AI reads text or voice (voice is transcribed on the AI server) and replies in the same private chat.
 * Only private chats are answered. The token is kept encrypted on the phone.
 */
object TelegramAuto {
    private const val TOKEN = "tg_token_enc"
    private const val ON = "tg_auto_on"
    private const val OFFSET = "tg_offset"
    private const val LOG = "tg_log"

    fun token(ctx: Context): String? = try {
        val e = Profiles.prefs(ctx).getString(TOKEN, "") ?: ""
        if (e.isBlank()) null else SecretVault.decryptString(e)
    } catch (e: Exception) { null }

    fun enabled(ctx: Context): Boolean = Profiles.prefs(ctx).getBoolean(ON, false)

    fun setEnabled(ctx: Context, on: Boolean) = Profiles.prefs(ctx).edit().putBoolean(ON, on).apply()

    /** Checks the token with Telegram and saves it encrypted. Returns the bot's username, or null. */
    fun saveToken(ctx: Context, raw: String): String? {
        val t = raw.trim()
        if (!Regex("[0-9]+:[A-Za-z0-9_-]{20,}").matches(t)) return null
        val me = api(t, "getMe", JSONObject()) ?: return null
        val name = me.optJSONObject("result")?.optString("username") ?: return null
        Profiles.prefs(ctx).edit().putString(TOKEN, SecretVault.encryptString(t)).apply()
        return name
    }

    fun forget(ctx: Context) = Profiles.prefs(ctx).edit().remove(TOKEN).putBoolean(ON, false).remove(OFFSET).apply()

    private fun api(token: String, method: String, body: JSONObject, timeoutMs: Int = 15000): JSONObject? = try {
        val c = URL("https://api.telegram.org/bot$token/$method").openConnection() as HttpURLConnection
        c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = timeoutMs + 5000
        c.setRequestProperty("Content-Type", "application/json")
        c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val txt = (if (c.responseCode < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        val j = JSONObject(txt)
        if (j.optBoolean("ok")) j else null
    } catch (e: Exception) { null }

    /** One round of long polling: fetches new updates and answers the private ones. Returns how many were answered. */
    fun pollOnce(ctx: Context): Int {
        val token = token(ctx) ?: return 0
        val offset = Profiles.prefs(ctx).getLong(OFFSET, 0L)
        val req = JSONObject().put("timeout", 25).put("allowed_updates", JSONArray(listOf("message", "business_message", "business_connection")))
        if (offset > 0) req.put("offset", offset)
        val res = api(token, "getUpdates", req, 25000) ?: return 0
        val updates = res.optJSONArray("result") ?: return 0
        var answered = 0
        for (i in 0 until updates.length()) {
            val u = updates.getJSONObject(i)
            Profiles.prefs(ctx).edit().putLong(OFFSET, u.optLong("update_id") + 1).apply()
            val msg = u.optJSONObject("business_message") ?: u.optJSONObject("message") ?: continue
            if (msg.optJSONObject("chat")?.optString("type") != "private") continue
            if (msg.optJSONObject("from")?.optBoolean("is_bot") == true) continue
            val text0 = msg.optString("text")
            if (text0.isNotBlank() && ResearchBizContent.isUrgent(ctx, text0)) {
                log(ctx, msg.optJSONObject("from")?.optString("first_name").orEmpty(), text0, "⚠ জরুরি শব্দ: আপনাকে জানানো হয়েছে, স্বয়ংক্রিয় উত্তর দেওয়া হয়নি", false)
                continue
            }
            if (answer(ctx, token, msg, msg.optString("business_connection_id"))) answered++
        }
        return answered
    }

    private fun answer(ctx: Context, token: String, msg: JSONObject, connection: String): Boolean {
        val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return false
        val text = msg.optString("text").ifBlank { transcribeVoice(ctx, token, msg) ?: "" }
        if (text.isBlank()) return false
        val reply = try {
            Llm.complete(ctx,
                "You are replying for the owner in a PRIVATE chat with a person. Be polite and short, in the person's language. Never share passwords, keys, payment details or personal data. Never agree to pay or send money. If you are not sure, say the owner will reply.",
                text, 400, false)
        } catch (e: Exception) { return false }
        val body = JSONObject().put("chat_id", chatId).put("text", reply.take(4000))
        if (connection.isNotBlank()) body.put("business_connection_id", connection)
        val sent = api(token, "sendMessage", body) != null
        log(ctx, msg.optJSONObject("from")?.optString("first_name").orEmpty(), text, reply, sent)
        return sent
    }

    /** Voice message: download it from Telegram, send it to the AI server for speech to text. */
    private fun transcribeVoice(ctx: Context, token: String, msg: JSONObject): String? {
        val voice = msg.optJSONObject("voice") ?: msg.optJSONObject("audio") ?: return null
        val fileId = voice.optString("file_id").ifBlank { return null }
        val file = api(token, "getFile", JSONObject().put("file_id", fileId))?.optJSONObject("result")?.optString("file_path") ?: return null
        val bytes = try { URL("https://api.telegram.org/file/bot$token/$file").openStream().use { it.readBytes() } } catch (e: Exception) { return null }
        if (bytes.size > 20 * 1024 * 1024) return null
        val auth = try { SecretVault.decryptString(Profiles.prefs(ctx).getString("auth_token_enc", "").orEmpty()) } catch (e: Exception) { null }
        if (auth.isNullOrBlank() || Config.AI_SERVER.isBlank()) return null
        return try {
            val c = URL(Config.AI_SERVER.trimEnd('/') + "/api.php").openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 20000; c.readTimeout = 300000
            c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Authorization", "Bearer $auth")
            c.outputStream.use { it.write(JSONObject().put("action", "transcribe").put("name", "voice.ogg").put("mime", "audio/ogg")
                .put("data", Base64.encodeToString(bytes, Base64.NO_WRAP)).toString().toByteArray(Charsets.UTF_8)) }
            if (c.responseCode >= 400) null else JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optString("text").ifBlank { null }
        } catch (e: Exception) { null }
    }

    private fun log(ctx: Context, from: String, text: String, reply: String, sent: Boolean) {
        val a = try { JSONArray(Profiles.prefs(ctx).getString(LOG, "[]")) } catch (e: Exception) { JSONArray() }
        a.put(JSONObject().put("t", System.currentTimeMillis()).put("from", from).put("in", text.take(200)).put("out", reply.take(200)).put("sent", sent))
        val keep = JSONArray(); for (i in maxOf(0, a.length() - 100) until a.length()) keep.put(a.getJSONObject(i))
        Profiles.prefs(ctx).edit().putString(LOG, keep.toString()).apply()
    }

    fun logItems(ctx: Context): List<JSONObject> {
        val a = try { JSONArray(Profiles.prefs(ctx).getString(LOG, "[]")) } catch (e: Exception) { JSONArray() }
        return (a.length() - 1 downTo 0).map { a.getJSONObject(it) }
    }
}
