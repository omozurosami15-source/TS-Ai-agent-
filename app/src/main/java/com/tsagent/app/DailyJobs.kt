package com.tsagent.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * Automatic daily and weekly jobs (owner choice, on this phone):
 * - daily summary notification at 9:00
 * - weekly business report saved to Downloads/TS Agent at 9:00 on Sunday
 */
object DailyJobs {
    fun armAll(ctx: Context) {
        val p = Profiles.prefs(ctx)
        if (p.getBoolean("job_daily_summary", false)) arm(ctx, "daily", 9, 0, Calendar.DAY_OF_WEEK, -1, AlarmManager.INTERVAL_DAY)
        else cancel(ctx, "daily")
        if (p.getBoolean("job_weekly_report", false)) arm(ctx, "weekly", 9, 0, Calendar.DAY_OF_WEEK, Calendar.SUNDAY, AlarmManager.INTERVAL_DAY * 7)
        else cancel(ctx, "weekly")
    }

    /** Owner command: turn the daily summary and weekly report on. */
    fun on(ctx: Context): String {
        Profiles.prefs(ctx).edit().putBoolean("job_daily_summary", true).putBoolean("job_weekly_report", true).apply()
        armAll(ctx)
        return "দৈনিক কাজ চালু হলো: সকাল ৯টায় দৈনিক সারসংক্ষেপ। সাপ্তাহিক রিপোর্ট প্রতি রবিবার সকাল ৯টায়।"
    }

    /** Owner command: turn the daily summary and weekly report off. */
    fun off(ctx: Context): String {
        Profiles.prefs(ctx).edit().putBoolean("job_daily_summary", false).putBoolean("job_weekly_report", false).apply()
        armAll(ctx)
        return "দৈনিক কাজ বন্ধ হলো।"
    }

    private fun next(hour: Int, minute: Int, weekday: Int): Long {
        val c = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        if (weekday > 0) c.set(Calendar.DAY_OF_WEEK, weekday)
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(if (weekday > 0) Calendar.DAY_OF_YEAR else Calendar.DAY_OF_YEAR, if (weekday > 0) 7 else 1)
        return c.timeInMillis
    }

    private fun pending(ctx: Context, kind: String): PendingIntent =
        PendingIntent.getBroadcast(ctx, kind.hashCode(), Intent(ctx, DailyJobReceiver::class.java).putExtra("kind", kind),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun arm(ctx: Context, kind: String, h: Int, m: Int, field: Int, weekday: Int, every: Long) {
        ctx.getSystemService(AlarmManager::class.java).setInexactRepeating(AlarmManager.RTC_WAKEUP, next(h, m, weekday), every, pending(ctx, kind))
    }

    private fun cancel(ctx: Context, kind: String) { ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx, kind)) }
}

class DailyJobReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.getStringExtra("kind")) {
            "daily" -> Notices.show(ctx, DailySummary.text(ctx))
            "weekly" -> Thread {
                try {
                    val name = "business-report-weekly-${System.currentTimeMillis() / 1000}.csv"
                    FileOut.save(ctx, name, ReportExport.csv(ReportExport.businessRows(ctx)))
                    Notices.show(ctx, "সাপ্তাহিক ব্যবসার রিপোর্ট সেভ হয়েছে: $name")
                } catch (e: Exception) { }
            }.start()
        }
    }
}
