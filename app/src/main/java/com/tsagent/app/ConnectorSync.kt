package com.tsagent.app

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Talks to the website's connector endpoints. Tokens stay on the server; the app only gets the status and the sign-in address. */
object ConnectorSync {
    data class Status(val enabled: Boolean, val connected: Boolean)

    private fun token(ctx: Context): String? = try {
        SecretVault.decryptString(Profiles.prefs(ctx).getString("auth_token_enc", "").orEmpty())
    } catch (e: Exception) { null }

    private fun call(ctx: Context, path: String, body: JSONObject?): JSONObject? {
        val t = token(ctx) ?: return null
        return try {
            val c = URL(Config.AUTH_BASE.trimEnd('/') + "/" + path).openConnection() as HttpURLConnection
            c.connectTimeout = 15000; c.readTimeout = 20000
            c.setRequestProperty("Authorization", "Bearer $t")
            if (body != null) {
                c.requestMethod = "POST"; c.doOutput = true; c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = c.responseCode
            val txt = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code >= 400) null else JSONObject(txt.ifBlank { "{}" })
        } catch (e: Exception) { null }
    }

    /** Status of every OAuth connector, keyed by id (gdocs, slack, notion, canva). Empty when offline or not logged in. */
    fun statuses(ctx: Context): Map<String, Status> {
        val arr = call(ctx, "connectors.php", null)?.optJSONArray("connectors")
        // website down: the last status seen on this phone is used
        if (arr == null) return ServerHealth.loadList(ctx, "connectors").associate { line ->
            val p = line.split(":")
            p[0] to Status(p.getOrNull(1) == "1", p.getOrNull(2) == "1")
        }
        val out = HashMap<String, Status>()
        val keep = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out[o.optString("id")] = Status(o.optBoolean("enabled"), o.optBoolean("connected"))
            keep.add(o.optString("id") + ":" + (if (o.optBoolean("enabled")) "1" else "0") + ":" + (if (o.optBoolean("connected")) "1" else "0"))
        }
        ServerHealth.saveList(ctx, "connectors", keep)
        return out
    }

    /** The sign-in address for one connector, or an error message. */
    fun startUrl(ctx: Context, provider: String): Pair<String?, String?> {
        val r = call(ctx, "connector_start.php", JSONObject().put("provider", provider))
            ?: return null to "সাইন-ইন শুরু করা যায়নি। লগইন ও ইন্টারনেট দেখুন।"
        return r.optString("url").ifBlank { null } to null
    }

    fun disconnect(ctx: Context, provider: String): Boolean = call(ctx, "connectors.php", JSONObject().put("provider", provider)) != null
}
