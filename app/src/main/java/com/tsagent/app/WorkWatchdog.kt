package com.tsagent.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Work watchdog: while any task or queued goal is unfinished, an alarm every 15 minutes checks it and restarts
 * the background service and the queue if they stopped (for example after the phone restarted).
 */
object WorkWatchdog {
    private const val EVERY = 15 * 60_000L

    fun hasUnfinishedWork(ctx: Context): Boolean =
        TaskQueue.list(ctx).isNotEmpty() || TaskScheduler.list(ctx).isNotEmpty() ||
            TaskEngine.list(ctx).any { it.optString("state") == "RUNNING" }

    fun arm(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(ctx, 9001, Intent(ctx, WatchdogReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + EVERY, EVERY, pi)
    }
}

class WatchdogReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (!WorkWatchdog.hasUnfinishedWork(ctx)) return
        KeepAliveService.start(ctx)
        TaskQueue.restore(ctx)
        TaskScheduler.restore(ctx)
    }
}
