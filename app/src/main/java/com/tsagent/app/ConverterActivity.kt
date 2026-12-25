package com.tsagent.app

import android.graphics.drawable.GradientDrawable

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Converter: length, weight, temperature, and currency with a rate you type in (no internet needed). */
class ConverterActivity : Activity() {
    private class Conv(val name: String, val toBase: (Double) -> Double, val fromBase: (Double) -> Double)
    private val groups: Map<String, List<Conv>> = mapOf(
        "LENGTH" to listOf(
            Conv("metre", { it }, { it }), Conv("centimetre", { it / 100 }, { it * 100 }),
            Conv("kilometre", { it * 1000 }, { it / 1000 }), Conv("foot", { it * 0.3048 }, { it / 0.3048 }),
            Conv("inch", { it * 0.0254 }, { it / 0.0254 }), Conv("mile", { it * 1609.344 }, { it / 1609.344 })
        ),
        "WEIGHT" to listOf(
            Conv("kilogram", { it }, { it }), Conv("gram", { it / 1000 }, { it * 1000 }),
            Conv("pound", { it * 0.45359237 }, { it / 0.45359237 }), Conv("ounce", { it * 0.028349523 }, { it / 0.028349523 })
        ),
        "TEMPERATURE" to listOf(
            Conv("celsius", { it }, { it }), Conv("fahrenheit", { (it - 32) * 5 / 9 }, { it * 9 / 5 + 32 }),
            Conv("kelvin", { it - 273.15 }, { it + 273.15 })
        )
    )
    private var group = "LENGTH"
    private lateinit var from: EditText
    private lateinit var to: EditText
    private lateinit var col: LinearLayout
    private var fromIdx = 0
    private var toIdx = 1
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun prefs(): android.content.SharedPreferences = Profiles.prefs(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Converter")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        build()
    }

    private fun build() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "CONVERTER", "Type a number in one box. The other box updates.", { finish() }))
        val cats = listOf("LENGTH", "WEIGHT", "TEMPERATURE", "CURRENCY")
        col.addView(TextView(this).apply {
            text = "${group.lowercase().replaceFirstChar { it.uppercase() }} Converter  \u25BE"
            textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, Typeface.BOLD); setPadding(dp(14), dp(12), dp(14), dp(12))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
            setOnClickListener { group = cats[(cats.indexOf(group) + 1) % cats.size]; fromIdx = 0; toIdx = 1; build() }
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        if (group == "CURRENCY") { currency(); return }
        val units = groups[group]!!
        if (fromIdx >= units.size) fromIdx = 0
        if (toIdx >= units.size) toIdx = (fromIdx + 1) % units.size
        col.addView(label("FROM"))
        col.addView(chooser(units, fromIdx) { fromIdx = it; build() })
        from = box("0")
        col.addView(from)
        col.addView(label("TO"))
        col.addView(chooser(units, toIdx) { toIdx = it; build() })
        to = box("")
        col.addView(to)
        from.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                val v = from.text.toString().toDoubleOrNull()
                to.setText(if (v == null) "" else fmt(units[toIdx].fromBase(units[fromIdx].toBase(v))))
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        val v0 = from.text.toString().toDoubleOrNull() ?: 0.0
        to.setText(fmt(units[toIdx].fromBase(units[fromIdx].toBase(v0))))
    }

    private fun currency() {
        val rate = prefs().getString("fx_rate", "") ?: ""
        col.addView(label("RATE: how many local-currency units for 1 US dollar"))
        val r = box(rate.ifBlank { "120" }); r.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        col.addView(r)
        col.addView(TextView(this).apply { text = "Type today's rate. The app does not fetch rates, so update it yourself."; textSize = 11f; setTextColor(Theme.DIM); setPadding(0, dp(4), 0, dp(10)) })
        col.addView(label("USD"))
        val usd = box("1"); col.addView(usd)
        col.addView(label("LOCAL"))
        val local = box(""); col.addView(local)
        fun recalc(fromUsd: Boolean) {
            val rv = r.text.toString().toDoubleOrNull() ?: return
            prefs().edit().putString("fx_rate", r.text.toString()).apply()
            if (fromUsd) local.setText(fmt((usd.text.toString().toDoubleOrNull() ?: 0.0) * rv))
            else usd.setText(fmt((local.text.toString().toDoubleOrNull() ?: 0.0) / rv))
        }
        usd.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { recalc(true) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        local.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { recalc(false) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        recalc(true)
    }

    private fun chooser(units: List<Conv>, selected: Int, onPick: (Int) -> Unit): LinearLayout {
        // the sheet's unit dropdown: "Meter (m) ▾"; tap to go to the next unit
        val cur = units.getOrNull(selected)?.name ?: ""
        val dd = TextView(this).apply {
            text = "${cur.replaceFirstChar { it.uppercase() }}  \u25BE"; textSize = 15f; setTextColor(Theme.TX)
            setTypeface(typeface, Typeface.BOLD); setPadding(dp(14), dp(12), dp(14), dp(12))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
            setOnClickListener { onPick((selected + 1) % units.size) }
        }
        return LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(dd) }
    }

    private fun box(v: String) = EditText(this).apply {
        setText(v); setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 22f; setPadding(dp(14), dp(10), dp(14), dp(10))
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
        background = AppUi.card(this@ConverterActivity, radius = 16)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
    }

    private fun label(s: String) = TextView(this).apply { text = s; textSize = 12f; setTextColor(Theme.C); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(12), 0, dp(6)) }
    private fun fmt(v: Double): String = if (v.isNaN() || v.isInfinite()) "" else (Math.round(v * 1e8) / 1e8).toString().removeSuffix(".0")
}
