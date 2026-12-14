package com.tsagent.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import org.json.JSONArray

/** Background mode: a foreground service that stays alive, so scheduled posts, actions, the briefing and auto reply keep working with the app closed. */
object BackgroundMode {
    private fun p(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)
    fun enabled(ctx: Context) = p(ctx).getBoolean("bg_on", false)

    fun setEnabled(ctx: Context, on: Boolean) {
        p(ctx).edit().putBoolean("bg_on", on).apply()
        if (on) start(ctx) else stop(ctx)
    }

    fun start(ctx: Context) {
        try { ctx.startForegroundService(Intent(ctx, BackgroundModeService::class.java)) } catch (e: Exception) { }
    }

    fun stop(ctx: Context) {
        try { ctx.stopService(Intent(ctx, BackgroundModeService::class.java)) } catch (e: Exception) { }
    }
}

/** Keeps the app alive and checks due items every minute: scheduled channel posts, scheduled calls and emails. */
class BackgroundModeService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            Thread { Business.fireDueNow(applicationContext) }.start()
            handler.postDelayed(this, 60_000L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val ch = "ts_background"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(ch, "Background mode", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 21, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, ch)
            .setContentTitle("TS Agent background mode is on")
            .setContentText("Scheduled posts, calls, emails and auto reply keep working. Tap to open.")
            .setSmallIcon(android.android.R.drawable.ic_popup_reminders)
            .setContentIntent(open).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(31, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(31, n)
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }
}
