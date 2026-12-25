package com.tsagent.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * Home-screen widget: today's message and reply counts, and three buttons (chat, auto reply, business).
 * Each button opens the matching page in the app.
 */
class QuickWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        for (id in ids) mgr.updateAppWidget(id, views(ctx))
    }

    private fun views(ctx: Context): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_quick)
        val (inc, out, _) = AutoReplyService.totals(ctx, 1)
        val open = BizStore.objs(ctx, "biz_orders").count { !it.optBoolean("paid") }
        val trialH = Entitlements.trialLeftMs(ctx) / 3600_000L
        val trial = if (Entitlements.trialActive(ctx)) "trial $trialH h left" else "trial ended"
        val showTrial = Profiles.prefs(ctx).getBoolean("widget_show_trial", true)
        rv.setTextViewText(R.id.widget_stats, "TS Agent ${Config.APP_VERSION_NAME} · $inc messages, $out replies, $open unpaid" + (if (showTrial) " · $trial" else ""))
        rv.setOnClickPendingIntent(R.id.btn_chat, pi(ctx, ChatPageActivity::class.java, 1))
        rv.setOnClickPendingIntent(R.id.btn_reply, pi(ctx, AutoReplyActivity::class.java, 2))
        rv.setOnClickPendingIntent(R.id.btn_business, pi(ctx, BizManagerActivity::class.java, 3))
        rv.setOnClickPendingIntent(R.id.widget_title, pi(ctx, MainActivity::class.java, 4))
        return rv
    }

    private fun pi(ctx: Context, cls: Class<*>, code: Int): PendingIntent =
        PendingIntent.getActivity(ctx, code, Intent(ctx, cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
