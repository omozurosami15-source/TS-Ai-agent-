package com.tsagent.app

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs

/** Read-only phone status for the agent and the admin page: battery, free storage, network, time. Nothing is changed. */
object PhoneInfo {
    fun battery(ctx: Context): Int {
        val bm = ctx.getSystemService(BatteryManager::class.java)
        return bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
    }

    fun freeStorageMb(): Long = try {
        val st = StatFs(Environment.getDataDirectory().path)
        st.availableBytes / (1024 * 1024)
    } catch (e: Exception) { -1 }

    fun isCharging(ctx: Context): Boolean {
        val i = ctx.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return false
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
    }

    fun summary(ctx: Context): String =
        "ব্যাটারি: ${battery(ctx)}%" + (if (isCharging(ctx)) " (চার্জ হচ্ছে)" else "") +
        "\nফাঁকা জায়গা: ${freeStorageMb()} MB" +
        "\nঅ্যাক্সেসিবিলিটি: " + (if (AgentService.instance != null) "চালু" else "বন্ধ")
}
