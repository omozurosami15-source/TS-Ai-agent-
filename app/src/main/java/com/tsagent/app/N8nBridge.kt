package com.tsagent.app

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Bridge to an n8n server (self-hosted, owner's own). TS Agent sends a JSON event to an n8n Webhook URL
 * and gets the workflow's answer back. The secret is kept encrypted on the phone and sent in a header.
 * Only https addresses are used.
 */
object N8nBridge {
    private const val URL_KEY = "n8n_url"
    private const val SECRET_KEY = "n8n_secret_enc"

    fun url(ctx: Context): String = Profiles.prefs(ctx).getString(URL_KEY, "") ?: ""

    fun save(ctx: Context, url: String, secret: String) {
        val u = url.trim()
        Profiles.prefs(ctx).edit().putString(URL_KEY, u).putString(SECRET_KEY, if (secret.isBlank()) "" else SecretVault.encryptString(secret.trim())).apply()
    }

    private fun secret(ctx: Context): String = try {
        val e = Profiles.prefs(ctx).getString(SECRET_KEY, "") ?: ""
        if (e.isBlank()) "" else SecretVault.decryptString(e)
    } catch (e: Exception) { "" }

    /** Sends one event and returns the workflow's answer text, or an error message in Bangla. */
    fun trigger(ctx: Context, event: String, text: String): String {
        val u = url(ctx)
        if (!u.startsWith("https://")) return "n8n আদ্রেস https দিয়ে শুরু হতে হবে।"
        return try {
            val c = URL(u).openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = 60000
            c.setRequestProperty("Content-Type", "application/json")
            val s = secret(ctx)
            if (s.isNotBlank()) c.setRequestProperty("X-TS-Secret", s)
            val body = JSONObject().put("event", event).put("text", text.take(4000)).put("source", "ts-agent").put("version", Config.APP_VERSION_NAME)
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val resp = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code >= 400) "n8n সাড়া দিয়েছে কিন্তু ত্রুটি: $code" else resp.take(4000).ifBlank { "n8n কাজ শুরু করেছে (উত্তর খালি)।" }
        } catch (e: Exception) {
            "n8n-এ যোগ হয়নি: " + (e.message ?: "")
        }
    }
}
