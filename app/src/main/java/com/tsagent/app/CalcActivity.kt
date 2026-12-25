package com.tsagent.app

import android.app.Activity
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Calculator: + - × ÷ %, brackets, decimals, backspace. Shows the expression and the result. */
class CalcActivity : Activity() {
    private var expr = ""
    private lateinit var shown: TextView
    private lateinit var result: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Calculator")
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(20)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "CALCULATOR", "Tap the keys. = gives the answer.", { finish() }))
        shown = TextView(this).apply { textSize = 20f; setTextColor(Theme.DIM); gravity = Gravity.END; minLines = 1; setPadding(dp(8), dp(4), dp(8), dp(4)) }
        result = TextView(this).apply { textSize = 40f; setTextColor(Theme.G); gravity = Gravity.END; setTypeface(typeface, Typeface.BOLD); minLines = 1; setPadding(dp(8), 0, dp(8), dp(14)) }
        col.addView(shown, LinearLayout.LayoutParams(-1, -2))
        col.addView(result, LinearLayout.LayoutParams(-1, -2))

        val keys = listOf(
            listOf("C", "(", ")", "⌫"),
            listOf("7", "8", "9", "÷"),
            listOf("4", "5", "6", "×"),
            listOf("1", "2", "3", "-"),
            listOf("0", ".", "%", "+")
        )
        val grid = GridLayout(this).apply { columnCount = 4 }
        for (row in keys) for (k in row) grid.addView(key(k), GridLayout.LayoutParams().apply { width = dp(84); height = dp(64); setMargins(dp(4), dp(4), dp(4), dp(4)) })
        grid.addView(key("="), GridLayout.LayoutParams().apply { width = dp(344); height = dp(64); columnSpec = GridLayout.spec(0, 4); setMargins(dp(4), dp(4), dp(4), dp(4)) })
        col.addView(grid)
    }

    private fun key(k: String): TextView {
        val isOp = k in listOf("÷", "×", "-", "+", "%", "=")
        val isTop = k in listOf("C", "⌫", "(", ")")
        if (k == "=") return AppUi.solid(this, k) { press(k) }.apply { textSize = 22f; gravity = Gravity.CENTER; setTextColor(Theme.BG) }
        return AppUi.pill(this, k, false) { press(k) }.apply {
            textSize = 20f; gravity = Gravity.CENTER
            setTextColor(if (isOp) Theme.G else if (isTop) Theme.C else Theme.TX)
            setPadding(0, 0, 0, 0)
        }
    }

    private fun press(k: String) {
        when (k) {
            "C" -> { expr = ""; result.text = "0" }
            "⌫" -> expr = expr.dropLast(1)
            "=" -> {
                try { val v = CalcEngine.eval(expr); result.text = CalcEngine.format(v); shown.text = expr; expr = CalcEngine.format(v) }
                catch (e: Exception) { result.text = "Error" }
                return
            }
            else -> expr += k
        }
        shown.text = expr
        if (k != "=" && k != "C") {
            result.text = try { CalcEngine.format(CalcEngine.eval(expr)) } catch (e: Exception) { "" }
        }
    }
}
