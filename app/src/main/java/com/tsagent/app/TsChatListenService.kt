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
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference

/**
 * Listens for new TS Chat messages to your number while the app is in the background (a foreground service with a
 * small notice, as Android requires). Shows a notification for each new message and adds it to the inbox.
 * Android may stop background work on some phones; the notice tells the user it is running.
 */
class TsChatListenService : Service() {
    private var ref: DatabaseReference? = null
    private var listener: ChildEventListener? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel("tschat_listen", "TS Chat", NotificationManager.IMPORTANCE_LOW))
            nm.createNotificationChannel(NotificationChannel("tschat_msgs", "TS Chat মেসেজ", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val open = PendingIntent.getActivity(this, 1, Intent(this, TsChatActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = (if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "tschat_listen") else Notification.Builder(this))
            .setSmallIcon(android.R.drawable.ic_dialog_email).setContentTitle("TS Chat").setContentText("নতুন মেসেজের জন্য খোঁজ চলছে")
            .setContentIntent(open).setOngoing(true).build()
        startForeground(7301, n)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val phone = Profiles.prefs(this).getString("tschat_phone", "") ?: ""
        if (phone.isBlank()) { stopSelf(); return START_NOT_STICKY }
        if (listener == null) attach(phone)
        return START_STICKY
    }

    private fun attach(phone: String) {
        val db = FirebaseHub.db(this)
        val r = db.getReference("msgs/$phone")
        val seenKey = "tschat_last_seen"
        val started = System.currentTimeMillis()
        val l = object : ChildEventListener {
            override fun onChildAdded(s: DataSnapshot, prev: String?) {
                val t = s.child("t").getValue(Long::class.java) ?: 0L
                val from = s.child("from").getValue(String::class.java) ?: ""
                val text = s.child("text").getValue(String::class.java) ?: ""
                // only messages that arrive after this service started (older ones are already in the app)
                if (t < started - 2000L || from == phone || text.isBlank()) return
                TsChatStore.addInbox(this@TsChatListenService, from, text)
                notify(from, text)
            }
            override fun onChildChanged(s: DataSnapshot, prev: String?) {}
            override fun onChildRemoved(s: DataSnapshot) {}
            override fun onChildMoved(s: DataSnapshot, prev: String?) {}
            override fun onCancelled(e: DatabaseError) { stopSelf() }
        }
        ref = r; listener = l
        r.limitToLast(20).addChildEventListener(l)
    }

    private fun notify(from: String, text: String) {
        val nm = getSystemService(NotificationManager::class.java)
        val open = PendingIntent.getActivity(this, 2, Intent(this, TsChatActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = (if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "tschat_msgs") else Notification.Builder(this))
            .setSmallIcon(android.R.drawable.ic_dialog_email).setContentTitle(from).setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true).build()
        nm.notify((System.currentTimeMillis() % 100000).toInt(), n)
    }

    override fun onDestroy() {
        listener?.let { ref?.removeEventListener(it) }
        super.onDestroy()
    }
}
