package com.tsagent.app

import android.content.Context

/** Prices in one place: ৳ (BDT, the default) or $ (USD). The dollar rate is set by the person. */
object Money {
    fun currency(ctx: Context): String = Profiles.prefs(ctx).getString("currency", "BDT") ?: "BDT"

    fun rate(ctx: Context): Double = Profiles.prefs(ctx).getString("usd_bdt", "120")?.toDoubleOrNull() ?: 120.0

    fun toggle(ctx: Context) {
        val next = if (currency(ctx) == "BDT") "USD" else "BDT"
        Profiles.prefs(ctx).edit().putString("currency", next).apply()
    }

    /** Formats a dollar amount in the chosen currency. Bangla digits for ৳. */
    fun format(ctx: Context, usd: Double): String {
        return if (currency(ctx) == "BDT") "৳" + bn(Math.round(usd * rate(ctx)).toString()) else "$" + usd.let { if (it == Math.floor(it)) it.toLong().toString() else it.toString() }
    }

    private fun bn(s: String): String {
        val map = "০১২৩৪৫৬৭৮৯"
        return s.map { c -> if (c.isDigit()) map[c - '0'] else c }.joinToString("")
    }
}
