package com.tsagent.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** After the phone restarts, sets the morning briefing and the scheduled posts again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != "android.intent.action.LOCKED_BOOT_COMPLETED") return
        Business.scheduleBriefing(ctx)
        if (BackgroundMode.enabled(ctx)) BackgroundMode.start(ctx)
        Business.rescheduleAll(ctx)
        val arr = Business.scheduledActions(ctx)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (!o.optBoolean("done")) (ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager)
                .setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, o.optLong("at"),
                    android.app.PendingIntent.getBroadcast(ctx, 12000 + i, android.content.Intent(ctx, BusinessReceiver::class.java).putExtra("kind", "action").putExtra("index", i),
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE))
        }
    }
}
