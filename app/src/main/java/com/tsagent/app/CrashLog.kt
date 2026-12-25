package com.tsagent.app

import android.content.Context
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** When the app crashes, saves the error (with the screen it happened on) to Downloads/TS Agent as crash-<time>.txt, then lets Android close the app as usual. */
object CrashLog {
    fun install(ctx: Context) {
        val app = ctx.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val sw = StringWriter()
                error.printStackTrace(PrintWriter(sw))
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val text = "Time: $stamp\nThread: ${thread.name}\n\n$sw"
                FileOut.save(app, "crash-${System.currentTimeMillis() / 1000}.txt", text.toByteArray(Charsets.UTF_8))
            } catch (e: Exception) { }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Saves one error to Downloads/TS Agent without closing anything. */
    fun write(ctx: Context, error: Throwable) {
        try {
            val sw = StringWriter()
            error.printStackTrace(PrintWriter(sw))
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            FileOut.save(ctx.applicationContext, "crash-${System.currentTimeMillis() / 1000}.txt", "Time: $stamp\n\n$sw".toByteArray(Charsets.UTF_8))
        } catch (e: Exception) { }
    }
}
