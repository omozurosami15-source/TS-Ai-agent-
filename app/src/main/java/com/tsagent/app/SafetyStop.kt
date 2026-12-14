package com.tsagent.app

import android.content.Context

/** Emergency stop: halts the running agent, speech, auto reply and scheduled sends in one tap. Nothing new runs until it is resumed. */
object SafetyStop {
    private fun p(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    fun stop(ctx: Context) {
        Agent.cancelled = true
        try { Voice.stop() } catch (e: Exception) { }
        p(ctx).edit().putBoolean("estop", true).putBoolean("autoreply_on", false).putBoolean("brief_on", false).apply()
        Business.scheduleBriefing(ctx)
    }

    fun resume(ctx: Context) {
        Agent.cancelled = false
        p(ctx).edit().putBoolean("estop", false).apply()
    }

    fun active(ctx: Context) = p(ctx).getBoolean("estop", false)
}
