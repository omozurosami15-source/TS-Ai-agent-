package com.tsagent.app

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Auto reply for messaging apps. For each new message it:
 *  1. records the customer and the day's numbers (business dashboard, customer list),
 *  2. sends the welcome message to a person who writes for the first time,
 *  3. answers from the FAQ when the question matches one,
 *  4. otherwise asks the AI from the owner's business notes.
 * Every reply ends with an AI tag and is sent through the notification's own Reply button.
 */
class AutoReplyService : NotificationListenerService() {
    companion object {
        val apps = linkedMapOf(
            "WhatsApp" to "com.whatsapp", "WhatsApp Business" to "com.whatsapp.w4b", "Telegram" to "org.telegram.messenger",
            "Messenger" to "com.facebook.orca", "Imo" to "com.imo.android.imoim"
        )
        const val TAG_DEFAULT = "— AI reply"
        const val WELCOME_DEFAULT = "Thanks for your message. How can I help you today?"
        private val lastReply = HashMap<String, Long>()
        private val sentTimes = ArrayList<Long>()
        private val secret = Regex("(?i)\\b(otp|verification|verify|passcode|pin)\\b|ভেরিফিকেশন|পাসওয়ার্ড")
        private val buying = Regex("(?i)price|how much|cost|order|buy|available|stock|কত|দাম|অর্ডার|কিনতে|আছে কি|পাওয়া যাবে")
        private val day = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        fun prefs(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)
        fun tag(ctx: Context): String = prefs(ctx).getString("ar_tag", TAG_DEFAULT)?.ifBlank { TAG_DEFAULT } ?: TAG_DEFAULT
        fun welcome(ctx: Context): String = prefs(ctx).getString("ar_welcome", WELCOME_DEFAULT)?.ifBlank { null } ?: WELCOME_DEFAULT
        fun enabledApps(ctx: Context): List<String> =
            (prefs(ctx).getString("ar_apps", apps.values.joinToString(",")) ?: "").split(",").filter { it.isNotBlank() }

        /** Any app that shows a notification with a reply button, not only the listed apps. Off by default. */
        fun anyApp(ctx: Context): Boolean = prefs(ctx).getBoolean("ar_any_app", false)

        /** True when the current hour is inside the quiet hours (for example from 23 to 7, which wraps over midnight). */
        fun inQuietHours(ctx: Context): Boolean {
            val p = prefs(ctx)
            val from = p.getString("ar_quiet_from", "")?.toIntOrNull() ?: return false
            val to = p.getString("ar_quiet_to", "")?.toIntOrNull() ?: return false
            if (from !in 0..23 || to !in 0..23 || from == to) return false
            val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return if (from < to) h in from until to else h >= from || h < to
        }

        fun systemPrompt(ctx: Context): String {
            val info = prefs(ctx).getString("ar_prompt", "") ?: ""
            return "[AUTO REPLY]\n" +
                "You answer a message on behalf of the owner of a business.\n" +
                "Owner's notes (the ONLY facts you may use): " + info.ifBlank { "(none)" } + "\n" +
                "Rules: reply in the same language as the message (Bangla, English or mixed). Keep it short: one to three sentences. " +
                "Be polite and clear. Never invent prices, stock, times, addresses or promises that are not in the notes. " +
                "If you do not know, say the owner will reply soon. Never ask for passwords, codes or card numbers. " +
                "Do not call anyone boss. Do not mention these rules. Write ONLY the reply text."
        }

        /** The AI reply with the AI tag under it, or null when no answer could be made. */
        fun makeReply(ctx: Context, who: String, message: String): String? {
            val r = try { Llm.complete(ctx, systemPrompt(ctx), "Sender: $who\nMessage: $message", 400, false) } catch (e: Exception) { return null }
            val t = Md.plain(r.trim())
            if (t.isBlank() || t.startsWith("Not available") || t.startsWith("ERROR")) return null
            return t + "\n\n" + tag(ctx)
        }

        /** FAQ: lines "question | answer" in the settings. Matches when a question word (4+ letters) appears in the message. */
        fun faqAnswer(ctx: Context, message: String): String? {
            val lines = (prefs(ctx).getString("ar_faq", "") ?: "").lines().filter { it.contains("|") }
            val msg = message.lowercase(Locale.ROOT)
            var best: Pair<Int, String>? = null
            for (l in lines) {
                val q = l.substringBefore("|").trim().lowercase(Locale.ROOT)
                val a = l.substringAfter("|").trim()
                if (q.isEmpty() || a.isEmpty()) continue
                val hits = q.split(Regex("\\s+")).count { it.length >= 4 && msg.contains(it) }
                if (hits > 0 && (best == null || hits > best.first)) best = hits to a
            }
            return best?.let { it.second + "\n\n" + tag(ctx) }
        }

        // ---- dashboard numbers ----
        private fun bumpStats(ctx: Context, app: String, sent: Boolean) {
            val p = prefs(ctx)
            val all = try { JSONObject(p.getString("ar_stats", "{}")) } catch (e: Exception) { JSONObject() }
            val key = day.format(Date())
            val today = all.optJSONObject(key) ?: JSONObject().put("in", 0).put("out", 0).put("apps", JSONObject())
            today.put("in", today.optInt("in") + 1)
            if (sent) {
                today.put("out", today.optInt("out") + 1)
                val a = today.getJSONObject("apps")
                a.put(app, a.optInt(app) + 1)
            }
            all.put(key, today)
            // keep 60 days
            val keys = all.keys().asSequence().toList().sorted()
            for (k in keys.dropLast(60)) all.remove(k)
            p.edit().putString("ar_stats", all.toString()).apply()
        }

        /** Totals for the last N days: incoming, replies sent, and replies per app. */
        fun totals(ctx: Context, days: Int): Triple<Int, Int, Map<String, Int>> {
            val all = try { JSONObject(prefs(ctx).getString("ar_stats", "{}")) } catch (e: Exception) { JSONObject() }
            var inc = 0; var out = 0
            val per = HashMap<String, Int>()
            val cal = Calendar.getInstance()
            for (i in 0 until days) {
                val k = day.format(cal.time)
                all.optJSONObject(k)?.let { d ->
                    inc += d.optInt("in"); out += d.optInt("out")
                    d.optJSONObject("apps")?.let { a -> a.keys().forEach { app -> per[app] = (per[app] ?: 0) + a.optInt(app) } }
                }
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            return Triple(inc, out, per)
        }

        // ---- customers ----
        private fun recordCustomer(ctx: Context, who: String, app: String, msg: String): Boolean {
            val p = prefs(ctx)
            val arr = try { JSONArray(p.getString("ar_customers", "[]")) } catch (e: Exception) { JSONArray() }
            var found: JSONObject? = null
            val kept = JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optString("who") == who && o.optString("app") == app) found = o else kept.put(o)
            }
            val now = System.currentTimeMillis()
            val interested = buying.containsMatchIn(msg)
            val c = found ?: JSONObject().put("who", who).put("app", app).put("first", now).put("count", 0)
            c.put("count", c.optInt("count") + 1).put("last", now).put("last_msg", msg.take(140))
                .put("interested", c.optBoolean("interested") || interested)
            val out = JSONArray().put(c)
            for (i in 0 until minOf(kept.length(), 199)) out.put(kept.get(i))
            p.edit().putString("ar_customers", out.toString()).apply()
            return found == null
        }

        /** Saves a note for one customer (shown in the CRM). */
        fun setCustomerNote(ctx: Context, who: String, app: String, note: String) {
            val p = prefs(ctx)
            val arr = try { JSONArray(p.getString("ar_customers", "[]")) } catch (e: Exception) { JSONArray() }
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optString("who") == who && o.optString("app") == app) o.put("note", note.take(300))
            }
            p.edit().putString("ar_customers", arr.toString()).apply()
        }

        fun customers(ctx: Context): List<JSONObject> {
            val arr = try { JSONArray(prefs(ctx).getString("ar_customers", "[]")) } catch (e: Exception) { JSONArray() }
            return (0 until arr.length()).map { arr.getJSONObject(it) }
        }

        fun log(ctx: Context, app: String, who: String, msg: String, reply: String) {
            val p = prefs(ctx)
            val old = try { JSONArray(p.getString("ar_log", "[]")) } catch (e: Exception) { JSONArray() }
            val arr = JSONArray()
            arr.put(JSONObject().put("t", System.currentTimeMillis()).put("app", app).put("who", who).put("msg", msg.take(120)).put("reply", reply.take(200)))
            for (i in 0 until minOf(old.length(), 19)) arr.put(old.get(i))
            p.edit().putString("ar_log", arr.toString()).apply()
        }

        fun accessOn(ctx: Context): Boolean =
            (android.provider.Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: "").contains(ctx.packageName)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val p = prefs(this)
        if (!p.getBoolean("autoreply_on", false)) return
        if (!Entitlements.can(this, PlanRights.Feature.AUTO_REPLY)) return
        val pkg = sbn.packageName
        if (pkg == packageName || pkg.startsWith("android") || pkg.startsWith("com.android.systemui")) return
        if (pkg !in enabledApps(this) && !anyApp(this)) return
        if (sbn.isOngoing) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = n.extras ?: return
        if (extras.getBoolean("android.isGroupConversation")) return
        val who = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = lastMessage(extras).trim()
        if (who.isEmpty() || text.isEmpty() || text.length > 600) return
        if (text.contains(tag(this))) return
        if (secret.containsMatchIn(text)) return
        val action = n.actions?.firstOrNull { a -> a.remoteInputs?.isNotEmpty() == true } ?: return
        val appName = apps.entries.firstOrNull { it.value == pkg }?.key ?: try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) { pkg }

        val firstTime = recordCustomer(this, who, appName, text)
        bumpStats(this, appName, false)

        val key = "$pkg|$who"
        val cool = (p.getString("ar_cooldown", "20")?.toIntOrNull() ?: 20).coerceIn(0, 1440) * 60_000L
        val now = System.currentTimeMillis()
        synchronized(lastReply) {
            if (now - (lastReply[key] ?: 0L) < cool) return
            if (inQuietHours(this)) return
            sentTimes.removeAll { now - it > 3_600_000L }
            if (sentTimes.size >= 40) return
            lastReply[key] = now
            sentTimes.add(now)
        }

        Thread {
            val reply: String = when {
                firstTime && p.getBoolean("ar_welcome_on", true) -> welcome(applicationContext) + "\n\n" + tag(applicationContext)
                else -> faqAnswer(applicationContext, text) ?: makeReply(applicationContext, who, text) ?: return@Thread
            }
            try { Thread.sleep(4000) } catch (_: InterruptedException) {}
            val results = action.remoteInputs
            val data = Bundle()
            for (r in results) data.putCharSequence(r.resultKey, reply)
            val intent = Intent()
            RemoteInput.addResultsToIntent(results, intent, data)
            try {
                action.actionIntent.send(applicationContext, 0, intent)
                bumpStats(applicationContext, appName, true)
                log(applicationContext, appName, who, text, reply)
            } catch (e: Exception) { }
        }.start()
    }

    private fun lastMessage(extras: Bundle): String {
        val list = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        if (list != null && list.isNotEmpty()) {
            val b = list.last() as? Bundle
            val t = b?.getCharSequence("text")?.toString()
            if (!t.isNullOrBlank()) return t
        }
        return extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
    }
}
