package com.tsagent.app

import android.app.Application
import android.os.Handler
import android.os.Looper

/**
 * App start: records every crash so it can be read later, and keeps the app open when a single screen fails,
 * instead of closing the whole app and switching the accessibility service off.
 */
class TsAgentApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { ProblemLog.add(this, "crash in " + t.name, (e.message ?: e.javaClass.simpleName)) } catch (x: Throwable) {}
            try { CrashLog.write(this, e) } catch (x: Throwable) {}
            if (t != Looper.getMainLooper().thread) previous?.uncaughtException(t, e)
        }
        try { TaskScheduler.restore(this) } catch (e: Throwable) { }
        try { TaskQueue.restore(this) } catch (e: Throwable) { }
        try { WorkWatchdog.arm(this) } catch (e: Throwable) { }
        try { DailyJobs.armAll(this) } catch (e: Throwable) { }
        try { MemoryTools.expire(this) } catch (e: Throwable) { }
        try { PhoneToolsC.armAll(this) } catch (e: Throwable) { }
        try { Config.authBaseOverride = Profiles.prefs(this).getString("server_auth_base", "") ?: ""; Config.aiServerOverride = Profiles.prefs(this).getString("server_ai", "") ?: "" } catch (e: Throwable) { }
        try { if (TelegramAuto.enabled(this)) startForegroundService(android.content.Intent(this, TelegramService::class.java)) } catch (e: Throwable) { }
        // A failing screen should not close the app: keep the main loop running after an error on it.
        Handler(Looper.getMainLooper()).post {
            while (true) {
                try { Looper.loop(); break }
                catch (e: Throwable) {
                    try { ProblemLog.add(this, "screen error", (e.message ?: e.javaClass.simpleName)) } catch (x: Throwable) {}
                    try { CrashLog.write(this, e) } catch (x: Throwable) {}
                }
            }
        }
    }
}
