package com.tsagent.app

import android.content.Context
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Data export and deletion (blueprint 10.x). The owner can take all app data out as one ZIP,
 * or delete it. Deleting keeps the login and the settings; it removes the notes, chats, memory, tasks,
 * logs, expenses, routines and schedules, and cancels their alarms.
 */
object DataPrivacy {
    private val keys = listOf(
        "notes_v2", "memory_items", "chat_index", "chatpage_log", "task_engine", "task_list", "expenses",
        "habits", "pl_sales", "pl_costs", "biz_customers", "biz_stock", "playbook", "agent_bus", "perm_audit",
        "routines", "sched_tasks", "tg_log", "run_queue", "clip_hist", "warranty", "list_warranty", "list_subscriptions", "list_documents"
    )

    /** Every item as one ZIP in Downloads/TS Agent. Returns the file name. */
    fun exportZip(ctx: Context): String {
        val prefs = Profiles.prefs(ctx)
        val all = prefs.all.filterKeys { k -> k in keys || k.startsWith("chatlog_") }
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            for ((k, v) in all) {
                z.putNextEntry(ZipEntry("$k.json")); z.write(v.toString().toByteArray(Charsets.UTF_8)); z.closeEntry()
            }
        }
        val name = "my-data-${System.currentTimeMillis() / 1000}.zip"
        FileOut.save(ctx, name, bos.toByteArray())
        return name
    }

    /** Removes the app's personal data. Login and settings are kept. */
    fun deleteAll(ctx: Context) {
        for (s in TaskScheduler.list(ctx)) TaskScheduler.cancel(ctx, s.optString("id"))
        for (r in PhoneToolsC.listRoutines(ctx)) PhoneToolsC.removeRoutine(ctx, r.optString("id"))
        TaskQueue.list(ctx).forEach { TaskQueue.remove(ctx, it.optString("id")) }
        val prefs = Profiles.prefs(ctx)
        val ed = prefs.edit()
        for (k in prefs.all.keys) if (k in keys || k.startsWith("chatlog_")) ed.remove(k)
        ed.apply()
    }
}
