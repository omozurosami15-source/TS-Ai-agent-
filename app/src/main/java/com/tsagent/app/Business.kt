package com.tsagent.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** Morning briefing (a daily summary notification) and scheduled Telegram channel posts. */
object Business {
    private const val CH = "ts_business"
    private const val BRIEF_ID = 7001
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CH, "TS Agent", NotificationManager.IMPORTANCE_DEFAULT))
        }
    }

    private fun pending(ctx: Context, kind: String, index: Int): PendingIntent =
        PendingIntent.getBroadcast(ctx, if (kind == "briefing") BRIEF_ID else 9000 + index,
            Intent(ctx, BusinessReceiver::class.java).putExtra("kind", kind).putExtra("index", index),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun at(hour: Int, minute: Int, dayOffset: Int): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, hour); c.set(Calendar.MINUTE, minute); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        c.add(Calendar.DAY_OF_YEAR, dayOffset)
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    /** Sets the briefing for the next time at the chosen hour (or cancels it when the hour is empty). */
    fun scheduleBriefing(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val h = prefs(ctx).getString("brief_hour", "")?.toIntOrNull()
        if (h == null || h !in 0..23 || !prefs(ctx).getBoolean("brief_on", false)) { am.cancel(pending(ctx, "briefing", 0)); return }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at(h, 0, 0), pending(ctx, "briefing", 0))
    }

    /** Today's open tasks (lines of TODAY.TASKS without a tick), replies so far, and customers who asked about price. */
    fun briefingText(ctx: Context): String {
        val tasks = (prefs(ctx).getString("tasks", "") ?: "").lines().map { it.trim() }.filter { it.isNotEmpty() }
        val open = tasks.filter { !it.startsWith("✓") }
        val (inc, out, _) = AutoReplyService.totals(ctx, 1)
        val interested = AutoReplyService.customers(ctx).count { it.optBoolean("interested") }
        val sb = StringBuilder("Good morning boss. ")
        sb.append(if (open.isEmpty()) "No open tasks today. " else "Open tasks: ${open.size}. " + open.take(3).joinToString("; ") + ". ")
        sb.append("Yesterday and today so far: $inc messages, $out auto replies. ")
        if (interested > 0) sb.append("$interested customers asked about price or order. ")
        val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR, -7)
        val cutoff = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
        val overdue = BizStore.objs(ctx, "biz_orders").count { !it.optBoolean("paid") && it.optString("day") <= cutoff }
        if (overdue > 0) sb.append("$overdue unpaid orders are over 7 days old. ")
        val followUp = AutoReplyService.customers(ctx).count { it.optBoolean("interested") && System.currentTimeMillis() - it.optLong("last") > 3 * 86_400_000L }
        if (followUp > 0) sb.append("$followUp interested customers have not been contacted for 3 days.")
        return sb.toString().trim()
    }

    fun showBriefing(ctx: Context) {
        ensureChannel(ctx)
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val b = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(ctx, CH) else android.app.Notification.Builder(ctx)
        val n = b.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("TS Agent morning briefing").setStyle(android.app.Notification.BigTextStyle().bigText(briefingText(ctx)))
            .setContentText(briefingText(ctx)).setAutoCancel(true).build()
        nm.notify(BRIEF_ID, n)
    }

    // ---- scheduled Telegram channel posts ----
    fun posts(ctx: Context): JSONArray = try { JSONArray(prefs(ctx).getString("sched_posts", "[]")) } catch (e: Exception) { JSONArray() }

    fun addPost(ctx: Context, atMillis: Long, text: String) {
        val arr = posts(ctx)
        arr.put(JSONObject().put("at", atMillis).put("text", text).put("done", false))
        prefs(ctx).edit().putString("sched_posts", arr.toString()).apply()
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending(ctx, "post", arr.length() - 1))
    }

    fun rescheduleAll(ctx: Context) {
        val arr = posts(ctx)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (!o.optBoolean("done")) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, o.optLong("at"), pending(ctx, "post", i))
        }
    }

    // ---- scheduled email and call: a notification at the time; tapping it opens the draft or dialer. Nothing is sent by itself. ----
    fun scheduledActions(ctx: Context): JSONArray = try { JSONArray(prefs(ctx).getString("sched_actions", "[]")) } catch (e: Exception) { JSONArray() }

    fun addAction(ctx: Context, atMillis: Long, kind: String, to: String, subject: String, body: String) {
        val arr = scheduledActions(ctx)
        arr.put(JSONObject().put("at", atMillis).put("kind", kind).put("to", to).put("subject", subject).put("body", body).put("done", false))
        prefs(ctx).edit().putString("sched_actions", arr.toString()).apply()
        val idx = arr.length() - 1
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, actionPending(ctx, idx))
    }

    private fun actionPending(ctx: Context, index: Int): PendingIntent =
        PendingIntent.getBroadcast(ctx, 12000 + index, Intent(ctx, BusinessReceiver::class.java).putExtra("kind", "action").putExtra("index", index),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun fireAction(ctx: Context, index: Int) {
        val arr = scheduledActions(ctx)
        if (index !in 0 until arr.length()) return
        val o = arr.getJSONObject(index)
        if (o.optBoolean("done")) return
        val isCall = o.optString("kind") == "call"
        val intent = if (isCall) Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + o.optString("to")))
            else Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:" + o.optString("to")))
                .putExtra(Intent.EXTRA_SUBJECT, o.optString("subject")).putExtra(Intent.EXTRA_TEXT, o.optString("body"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val open = PendingIntent.getActivity(ctx, 13000 + index, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        ensureChannel(ctx)
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val title = if (isCall) "Call ${o.optString("to")}" else "Email to ${o.optString("to")}"
        val b = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(ctx, CH) else android.app.Notification.Builder(ctx)
        val n = b.setSmallIcon(android.R.drawable.ic_dialog_email).setContentTitle(title)
            .setContentText("Tap to open. Nothing is sent until you press send or call.")
            .setContentIntent(open).setAutoCancel(true).build()
        nm.notify(14000 + index, n)
        o.put("done", true)
        prefs(ctx).edit().putString("sched_actions", arr.toString()).apply()
    }

    /** Fires every scheduled post and call/email that is due and not sent yet. Called every minute in background mode. */
    fun fireDueNow(ctx: Context) {
        val now = System.currentTimeMillis()
        val posts = posts(ctx)
        for (i in 0 until posts.length()) {
            val o = posts.getJSONObject(i)
            if (!o.optBoolean("done") && o.optLong("at") <= now) firePost(ctx, i)
        }
        val acts = scheduledActions(ctx)
        for (i in 0 until acts.length()) {
            val o = acts.getJSONObject(i)
            if (!o.optBoolean("done") && o.optLong("at") <= now) fireAction(ctx, i)
        }
    }

    fun firePost(ctx: Context, index: Int) {
        val arr = posts(ctx)
        if (index !in 0 until arr.length()) return
        val o = arr.getJSONObject(index)
        if (o.optBoolean("done")) return
        val res = try { TelegramChannel.post(ctx, o.optString("text")) } catch (e: Exception) { "error: " + (e.message ?: "") }
        o.put("done", true).put("result", res.take(120))
        prefs(ctx).edit().putString("sched_posts", arr.toString()).apply()
    }
}

/** Receives the alarms: the briefing, and each scheduled post. */
class BusinessReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.getStringExtra("kind")) {
            "briefing" -> { Business.showBriefing(ctx); Business.scheduleBriefing(ctx) }
            "post" -> Thread { Business.firePost(ctx, intent.getIntExtra("index", -1)) }.start()
            "action" -> Business.fireAction(ctx, intent.getIntExtra("index", -1))
        }
    }
}
