package com.tsagent.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/** Short notifications from background work (restore, tasks). */
object Notices {
    fun show(ctx: Context, text: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("ts_notice", "TS Agent", NotificationManager.IMPORTANCE_DEFAULT))
        val n = (if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, "ts_notice") else Notification.Builder(ctx))
            .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("TS Agent").setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text)).setAutoCancel(true).build()
        nm.notify((System.currentTimeMillis() % 100000).toInt(), n)
    }
}
