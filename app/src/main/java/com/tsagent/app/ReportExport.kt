package com.tsagent.app

import android.content.Context

/** Business and research reports: a table as CSV (opens in Excel and Google Sheets), or a PDF from text. */
object ReportExport {
    /** rows[0] is the header. Values with commas or quotes are quoted. */
    fun csv(rows: List<List<String>>): ByteArray {
        val text = rows.joinToString("\n") { r -> r.joinToString(",") { v -> "\"" + v.replace("\"", "\"\"") + "\"" } }
        return ("\uFEFF" + text).toByteArray(Charsets.UTF_8)
    }

    /** The business summary from the local records: sales, costs, profit, customers and stock. */
    fun businessRows(ctx: Context): List<List<String>> {
        val p = Profiles.prefs(ctx)
        fun sum(key: String): Double = try {
            val a = org.json.JSONArray(p.getString(key, "[]")); var s = 0.0
            for (i in 0 until a.length()) s += a.getJSONObject(i).optDouble("a")
            s
        } catch (e: Exception) { 0.0 }
        fun count(key: String): Int = try { org.json.JSONArray(p.getString(key, "[]")).length() } catch (e: Exception) { 0 }
        val sales = sum("pl_sales"); val costs = sum("pl_costs")
        return listOf(
            listOf("বিষয়", "মান"),
            listOf("মোট বিক্রি (৳)", "%.0f".format(sales)),
            listOf("মোট খরচ (৳)", "%.0f".format(costs)),
            listOf("লাভ / ক্ষতি (৳)", "%.0f".format(sales - costs)),
            listOf("গ্রাহক সংখ্যা", count("biz_customers").toString()),
            listOf("পণ্যের ধরন (স্টক)", count("biz_stock").toString()),
            listOf("মোট খরচের এন্ট্রি", count("pl_costs").toString()),
            listOf("তৈরির সময়", java.text.SimpleDateFormat("d MMM yyyy, h:mm a", java.util.Locale.US).format(java.util.Date()))
        )
    }
}
