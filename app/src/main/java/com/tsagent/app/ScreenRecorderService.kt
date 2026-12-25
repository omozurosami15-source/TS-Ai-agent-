package com.tsagent.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import java.io.File

/** Records the screen with MediaProjection (video only) into a file, then saves it to Downloads/TS Agent. */
class ScreenRecorderService : Service() {
    companion object {
        const val ACTION_START = "ts.rec.start"
        const val ACTION_STOP = "ts.rec.stop"
        const val ACTION_PAUSE = "ts.rec.pause"
        const val ACTION_RESUME = "ts.rec.resume"
        const val ACTION_OPEN = "ts.rec.open"
        const val ACTION_SHOT = "ts.rec.shot"
        const val ACTION_TOOLS = "ts.rec.tools"
        @Volatile var running = false
        @Volatile var paused = false
    }

    private var projection: MediaProjection? = null
    private var recorder: MediaRecorder? = null
    private var display: VirtualDisplay? = null
    private var file: File? = null
    private val ch = "ts_recorder"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(intent)
            ACTION_STOP -> stopAndSave()
            ACTION_PAUSE -> pauseRec()
            ACTION_RESUME -> resumeRec()
            ACTION_OPEN -> startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            ACTION_TOOLS -> startActivity(Intent(this, ToolsHubActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            ACTION_SHOT -> AgentService.instance?.takeShotToFile(this) { ok ->
                android.os.Handler(mainLooper).post { android.widget.Toast.makeText(this, if (ok) "Screenshot saved to Downloads/TS Agent" else "Screenshot needs the accessibility service on", android.widget.Toast.LENGTH_SHORT).show() }
            }
        }
        return START_NOT_STICKY
    }

    private fun action(label: String, code: Int, act: String): Notification.Action {
        val pi = PendingIntent.getService(this, code, Intent(this, ScreenRecorderService::class.java).setAction(act),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Action.Builder(null, label, pi).build()
    }

    /** The notification: Pause or Resume, Open TS Agent, and Exit (stop and save). */
    private fun foreground(text: String) {
        val mgr = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) mgr.createNotificationChannel(NotificationChannel(ch, "Screen recorder", NotificationManager.IMPORTANCE_LOW))
        val pauseAct = if (paused) action("Resume", 32, ACTION_RESUME) else action("Pause", 33, ACTION_PAUSE)
        val n = Notification.Builder(this, ch).setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("Screen recording").setContentText(text).setOngoing(true)
            .addAction(pauseAct)
            .addAction(action("Shot", 35, ACTION_SHOT))
            .addAction(action("Tools", 36, ACTION_TOOLS))
            .addAction(action("Exit", 31, ACTION_STOP)).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(41, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(41, n)
    }

    private fun refreshNotification() {
        if (running) getSystemService(NotificationManager::class.java).notify(41,
            Notification.Builder(this, ch).setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentTitle("Screen recording").setContentText(if (paused) "Paused" else "Recording the screen").setOngoing(true)
                .addAction(if (paused) action("Resume", 32, ACTION_RESUME) else action("Pause", 33, ACTION_PAUSE))
                .addAction(action("Shot", 35, ACTION_SHOT))
                .addAction(action("Tools", 36, ACTION_TOOLS))
                .addAction(action("Exit", 31, ACTION_STOP)).build())
    }

    private fun pauseRec() {
        if (!running || paused) return
        try { recorder?.pause(); paused = true; refreshNotification() } catch (e: Exception) { }
    }

    private fun resumeRec() {
        if (!running || !paused) return
        try { recorder?.resume(); paused = false; refreshNotification() } catch (e: Exception) { }
    }

    private fun start(intent: Intent) {
        if (running) return
        foreground("Recording the screen")
        val mpm = getSystemService(MediaProjectionManager::class.java)
        val code = intent.getIntExtra("code", -1)
        val data = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra("data", Intent::class.java) else @Suppress("DEPRECATION") intent.getParcelableExtra("data")
        projection = mpm.getMediaProjection(code, data ?: return stopSelf())
        val metrics = resources.displayMetrics
        val w = (metrics.widthPixels / 2) * 2
        val h = (metrics.heightPixels / 2) * 2
        val out = File(cacheDir, "screen-${System.currentTimeMillis()}.mp4")
        file = out
        val rec = MediaRecorder()
        rec.setVideoSource(MediaRecorder.VideoSource.SURFACE)
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        rec.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
        rec.setVideoSize(w, h)
        rec.setVideoFrameRate(30)
        rec.setVideoEncodingBitRate(6_000_000)
        rec.setOutputFile(out.absolutePath)
        rec.prepare()
        recorder = rec
        display = projection!!.createVirtualDisplay("ts-screen", w, h, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, rec.surface, null, null)
        rec.start()
        running = true
        paused = false
    }

    private fun stopAndSave() {
        if (!running) { stopSelf(); return }
        running = false
        paused = false
        try { recorder?.stop() } catch (e: Exception) { }
        try { recorder?.release() } catch (e: Exception) { }
        try { display?.release() } catch (e: Exception) { }
        try { projection?.stop() } catch (e: Exception) { }
        recorder = null; display = null; projection = null
        val f = file
        Thread {
            if (f != null && f.exists() && f.length() > 0) {
                FileOut.save(this, "screen-${System.currentTimeMillis() / 1000}.mp4", f.readBytes())
            }
            f?.delete()
            stopForeground(true)
            stopSelf()
        }.start()
    }

    override fun onDestroy() {
        if (running) stopAndSave()
        super.onDestroy()
    }
}
