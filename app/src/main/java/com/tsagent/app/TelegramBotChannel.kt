package com.tsagent.app

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Posts to the owner's Telegram channel through the bot API (the owner's bot must be an admin of the channel).
 * Separate from TelegramChannel, which drives the Telegram app. Each post is approved by the owner in the publish center first.
 */
object TelegramBotChannel {
    private const val CHANNEL = "tg_channel_id"

    fun channel(ctx: Context): String = Profiles.prefs(ctx).getString(CHANNEL, "") ?: ""

    fun saveChannel(ctx: Context, id: String) = Profiles.prefs(ctx).edit().putString(CHANNEL, id.trim()).apply()

    /** Sends the text to the channel. Returns null on success, or the reason it failed. */
    fun send(ctx: Context, text: String): String? {
        val token = TelegramAuto.token(ctx) ?: return "টেলিগ্রাম বট টোকেন সেট নেই (Telegram অটো রিপ্লাই পাতায় সেভ করুন)।"
        val chat = channel(ctx)
        if (chat.isBlank()) return "চ্যানেলের আইডি বা @username সেট নেই।"
        return try {
            val c = URL("https://api.telegram.org/bot$token/sendMessage").openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = 20000
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(JSONObject().put("chat_id", chat).put("text", text.take(4096)).toString().toByteArray(Charsets.UTF_8)) }
            val body = (if (c.responseCode < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val ok = try { JSONObject(body).optBoolean("ok") } catch (e: Exception) { false }
            if (ok) null else "টেলিগ্রাম সাড়া দিয়েছে কিন্তু পোস্ট হয়নি (বট কি চ্যানেলের অ্যাডমিন?)।"
        } catch (e: Exception) { "টেলিগ্রামে যোগ হয়নি: " + (e.message ?: "") }
    }
}
