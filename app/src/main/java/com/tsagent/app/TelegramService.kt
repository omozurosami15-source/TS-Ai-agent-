package com.tsagent.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder

/** Keeps the Telegram automation listening while it is on (a foreground service with a small notice). */
class TelegramService : Service() {
    @Volatile private var running = false

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("tg_auto", "Telegram অটো রিপ্লাই", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 3, Intent(this, TelegramAutoActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = (if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "tg_auto") else Notification.Builder(this))
            .setSmallIcon(android.R.drawable.ic_dialog_email).setContentTitle("Telegram অটো রিপ্লাই চালু").setContentText("ব্যক্তিগত মেসেজের জন্য খোঁজ চলছে")
            .setContentIntent(open).setOngoing(true).build()
        startForeground(7302, n)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!TelegramAuto.enabled(this) || TelegramAuto.token(this) == null) { stopSelf(); return START_NOT_STICKY }
        if (!running) {
            running = true
            Thread {
                while (running && TelegramAuto.enabled(this)) {
                    try { TelegramAuto.pollOnce(this) } catch (e: Exception) { Thread.sleep(5000) }
                }
                running = false
            }.start()
        }
        return START_STICKY
    }

    override fun onDestroy() { running = false; super.onDestroy() }
}
