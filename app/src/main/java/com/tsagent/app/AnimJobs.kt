package com.tsagent.app

import android.app.AlarmManager
import android.app.Notification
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

/** Animations booked for a day, for example "১৬ ডিসেম্বর সকালে একটা অ্যানিমেশন বানিয়ে রাখো". Made at 09:00 that day. */
object AnimJobs {
    private const val CHANNEL = "anim_jobs_v1"
    private val months = listOf("জানুয়ারি" to 1, "ফেব্রুয়ারি" to 2, "মার্চ" to 3, "এপ্রিল" to 4, "মে" to 5, "জুন" to 6,
        "জুলাই" to 7, "আগস্ট" to 8, "সেপ্টেম্বর" to 9, "অক্টোবর" to 10, "নভেম্বর" to 11, "ডিসেম্বর" to 12,
        "january" to 1, "february" to 2, "march" to 3, "april" to 4, "may" to 5, "june" to 6, "july" to 7, "august" to 8,
        "september" to 9, "october" to 10, "november" to 11, "december" to 12)

    /** Finds "১৬ ডিসেম্বর" or "16 december" in a message and returns that day at 09:00, or null. */
    fun dayFrom(q: String): Long? {
        val bn = "০১২৩৪৫৬৭৮৯"
        val text = q.lowercase().map { c -> val i = bn.indexOf(c); if (i >= 0) ('0' + i) else c }.joinToString("")
        for ((name, month) in months) {
            val m = Regex("(\\d{1,2})\\s*" + name + "|" + name + "\\s*(\\d{1,2})").find(text) ?: continue
            val day = (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull() ?: continue
            if (day !in 1..31) continue
            val now = Calendar.getInstance()
            val cal = Calendar.getInstance().apply { set(now.get(Calendar.YEAR), month - 1, day, 9, 0, 0); set(Calendar.MILLISECOND, 0) }
            if (cal.timeInMillis < System.currentTimeMillis()) cal.add(Calendar.YEAR, 1)
            return cal.timeInMillis
        }
        return null
    }

    fun book(ctx: Context, prompt: String, at: Long) {
        val list = load(ctx)
        val id = System.currentTimeMillis().toInt() and 0x7fffffff
        list.put(JSONObject().put("id", id).put("at", at).put("prompt", prompt))
        Profiles.prefs(ctx).edit().putString("anim_jobs", list.toString()).apply()
        arm(ctx, id, at, prompt)
    }

    private fun load(ctx: Context): JSONArray = try { JSONArray(Profiles.prefs(ctx).getString("anim_jobs", "[]")) } catch (e: Exception) { JSONArray() }

    private fun arm(ctx: Context, id: Int, at: Long, prompt: String) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(ctx, id, Intent(ctx, AnimJobReceiver::class.java).putExtra("prompt", prompt).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    /** Makes the booked animation, saves it, and tells the user with a notification that opens it. */
    fun run(ctx: Context, prompt: String, id: Int) {
        val name = "animation-${System.currentTimeMillis() / 1000}.html"
        val msg = try {
            val html = Animate3D.makeBlocking(ctx, prompt)
            Animate3D.saveLast(ctx, html, name)
            "আপনার অ্যানিমেশন তৈরি হয়েছে। খুলতে ট্যাপ করুন।"
        } catch (e: Exception) { "অ্যানিমেশন বানানো যায়নি। আবার চেষ্টা করুন।" }
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CHANNEL, "অ্যানিমেশন", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(ctx, 900 + id % 50, Intent(ctx, Animate3DViewActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, CHANNEL) else Notification.Builder(ctx)
        b.setSmallIcon(android.R.drawable.ic_menu_gallery).setContentTitle("TS Agent").setContentText(msg)
            .setContentIntent(open).setAutoCancel(true)
        nm.notify(950 + id % 50, b.build())
        Voice.speak(msg)
    }
}

class AnimJobReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val prompt = intent.getStringExtra("prompt") ?: return
        val id = intent.getIntExtra("id", 0)
        Thread { AnimJobs.run(ctx, prompt, id) }.start()
    }
}
