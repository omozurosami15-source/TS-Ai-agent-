package com.tsagent.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager

/** Device calendar: read the next 7 days, or open the calendar app with a new event filled in. Reading needs permission. */
object CalendarTools {
    fun hasPermission(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Events from now to 7 days later: "time  title". */
    fun nextWeek(ctx: Context): List<String> {
        if (!hasPermission(ctx)) return emptyList()
        val now = System.currentTimeMillis(); val end = now + 7L * 86_400_000L
        val fmt = java.text.SimpleDateFormat("d MMM, h:mm a", java.util.Locale.US)
        val out = mutableListOf<String>()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().appendPath(now.toString()).appendPath(end.toString()).build()
        ctx.contentResolver.query(uri, arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.TITLE), null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { c ->
            while (c.moveToNext() && out.size < 30) out += fmt.format(java.util.Date(c.getLong(0))) + "  " + (c.getString(1) ?: "(শিরোনাম নেই)")
        }
        return out
    }

    /** Opens the calendar app with a new event (the owner saves it there). */
    fun newEventIntent(title: String, startMs: Long, endMs: Long): Intent =
        Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
}
