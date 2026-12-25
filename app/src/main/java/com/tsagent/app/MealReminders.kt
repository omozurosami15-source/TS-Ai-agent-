package com.tsagent.app

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import java.util.Calendar

/** Meal and sleep reminders in Bangla, with a 2-second chime (not silent). They repeat every day. */
object MealReminders {
    private const val CHANNEL = "meal_reminders_v1"
    private val slots = listOf(
        Triple(8, 0, "সকাল হয়েছে। নাস্তা করার সময় হয়েছে, একটু খেয়ে নিন।"),
        Triple(13, 0, "দুপুর হয়েছে। দুপুরের খাবার খেয়েছেন তো?"),
        Triple(17, 0, "বিকেল হয়েছে। একটু বিশ্রাম নিন, চা বা পানি খান।"),
        Triple(21, 0, "রাত হয়েছে। রাতের খাবার খেয়ে ঘুমানোর প্রস্তুতি নিন।"),
        Triple(22, 30, "অনেক রাত হয়েছে। এখন ঘুমানোর সময়। শুভ রাত্রি।")
    )

    /** The times in use: the person's own choice if saved, otherwise the defaults. */
    fun timesOf(ctx: Context): List<Pair<Int, Int>> {
        val raw = Profiles.prefs(ctx).getString("meal_times", "") ?: ""
        val parts = raw.split(",").mapNotNull { it.trim().split(":").takeIf { p -> p.size == 2 }?.let { p -> p[0].toIntOrNull()?.let { h -> p[1].toIntOrNull()?.let { m -> h to m } } } }
        return if (parts.size == slots.size) parts else slots.map { it.first to it.second }
    }

    fun saveTimes(ctx: Context, times: List<Pair<Int, Int>>) {
        Profiles.prefs(ctx).edit().putString("meal_times", times.joinToString(",") { "%02d:%02d".format(it.first, it.second) }).apply()
        arm(ctx)
    }

    fun labelOf(i: Int): String = slots.getOrNull(i)?.third ?: ""

    fun arm(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val times = timesOf(ctx)
        slots.forEachIndexed { i, _ ->
            val (h, m) = times[i]
            val at = nextAt(h, m)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(ctx, i))
        }
    }

    private fun nextAt(h: Int, m: Int): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
    }.timeInMillis

    private fun pending(ctx: Context, i: Int): PendingIntent =
        PendingIntent.getBroadcast(ctx, 700 + i, Intent(ctx, MealReceiver::class.java).putExtra("slot", i),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun show(ctx: Context, slot: Int) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val sound = Uri.parse("android.resource://${ctx.packageName}/raw/chime")
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL, "খাবার ও ঘুমের মনে করিয়ে দেওয়া", NotificationManager.IMPORTANCE_DEFAULT).apply {
                setSound(sound, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                enableVibration(false)
            }
            nm.createNotificationChannel(ch)
        }
        val text = slots.getOrNull(slot)?.third ?: return
        val open = PendingIntent.getActivity(ctx, 710, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, CHANNEL) else Notification.Builder(ctx)
        b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("TS Agent").setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true)
        if (Build.VERSION.SDK_INT < 26) b.setSound(sound)
        nm.notify(720 + slot, b.build())
        Voice.speak(text)
    }
}

/** Shows a reminder and books the same time for tomorrow. */
class MealReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val slot = intent.getIntExtra("slot", -1)
        if (slot >= 0) {
            MealReminders.show(ctx, slot)
            MealReminders.arm(ctx)
        }
    }
}
