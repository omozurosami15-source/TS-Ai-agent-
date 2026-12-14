package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Business data kept on this phone: products, orders with payment status, income and expenses, daily report, invoice. */
object BizStore {
    private fun p(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)
    fun list(ctx: Context, key: String): JSONArray = try { JSONArray(p(ctx).getString(key, "[]")) } catch (e: Exception) { JSONArray() }
    fun save(ctx: Context, key: String, arr: JSONArray) { p(ctx).edit().putString(key, arr.toString()).apply() }
    fun objs(ctx: Context, key: String): List<JSONObject> { val a = list(ctx, key); return (0 until a.length()).map { a.getJSONObject(it) } }
    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun dailyReport(ctx: Context, day: String = today()): String {
        val orders = objs(ctx, "biz_orders").filter { it.optString("day") == day }
        val sales = orders.sumOf { it.optDouble("total", 0.0) }
        val paid = orders.filter { it.optBoolean("paid") }.sumOf { it.optDouble("total", 0.0) }
        val ledger = objs(ctx, "biz_ledger").filter { it.optString("day") == day }
        val income = ledger.filter { it.optString("type") == "income" }.sumOf { it.optDouble("amount", 0.0) }
        val expense = ledger.filter { it.optString("type") == "expense" }.sumOf { it.optDouble("amount", 0.0) }
        return "Daily report $day\n" +
            "Orders: ${orders.size}\nSales: %.2f\nPaid from orders: %.2f\nUnpaid: %.2f\n".format(sales, paid, sales - paid) +
            "Other income: %.2f\nExpenses: %.2f\nNet cash: %.2f".format(income, expense, paid + income - expense)
    }
}

/** Business manager page: products, orders, payments, income and expenses, daily report, invoices. */
class BizManagerActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private lateinit var col: LinearLayout
    private var tab = "orders"
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        if (Lock.enabled(this) && !Lock.recentlyOpen(this)) askPin { draw() } else draw()
    }

    /** Asks for the PIN; a wrong PIN closes the page. */
    private fun askPin(onOk: () -> Unit) {
        val box = EditText(this).apply { hint = "PIN"; inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD }
        android.app.AlertDialog.Builder(this).setTitle("Enter PIN").setView(box).setCancelable(false)
            .setPositiveButton("OPEN") { _, _ ->
                if (Lock.check(this, box.text.toString())) { Lock.markOpen(this); onOk() } else { toast("Wrong PIN"); finish() }
            }
            .setNegativeButton("CLOSE") { _, _ -> finish() }.show()
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(text("BUSINESS MANAGER", 20f, green, true).apply { typeface = Typeface.MONOSPACE })
        col.addView(text("Data stays on this phone. Tap an item to mark it.", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(10)) })
        col.addView(button(if (Lock.enabled(this)) "PIN LOCK: ON (tap to turn off)" else "PIN LOCK: OFF (tap to set a PIN)", cyan) {
            if (Lock.enabled(this)) { Lock.off(this); toast("PIN lock off"); draw(); return@button }
            val box = EditText(this).apply { hint = "new PIN, 4 or more digits"; inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD }
            android.app.AlertDialog.Builder(this).setTitle("Set PIN").setView(box)
                .setPositiveButton("SAVE") { _, _ -> toast(Lock.set(this, box.text.toString().trim())); draw() }
                .setNegativeButton("CANCEL", null).show()
        })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((k, label) in listOf("orders" to "ORDERS", "products" to "PRODUCTS", "ledger" to "CASH", "report" to "REPORT", "analytics" to "ANALYTICS", "customers" to "CUSTOMERS")) {
            row.addView(text(label, 11f, if (tab == k) Color.BLACK else green, true).apply {
                gravity = Gravity.CENTER; setPadding(dp(4), dp(10), dp(4), dp(10))
                background = box(green, if (tab == k) green else Theme.PANEL)
                setOnClickListener { tab = k; draw() }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), 0, dp(2), 0) })
        }
        col.addView(row)
        when (tab) {
            "orders" -> ordersTab()
            "products" -> productsTab()
            "ledger" -> ledgerTab()
            "report" -> reportTab()
            "analytics" -> analyticsTab()
            "customers" -> customersTab()
        }
    }

    private fun ordersTab() {
        col.addView(label("NEW ORDER"))
        val cust = field("customer name", "")
        val prod = field("product name (must match PRODUCTS)", "")
        val qty = field("quantity", "1")
        col.addView(cust); col.addView(prod); col.addView(qty)
        col.addView(button("ADD ORDER", green) {
            val name = prod.text.toString().trim()
            val q = qty.text.toString().toIntOrNull() ?: 0
            val product = BizStore.objs(this, "biz_products").firstOrNull { it.optString("name").equals(name, true) }
            if (product == null || q <= 0 || cust.text.toString().isBlank()) { toast("Check the customer, product and quantity"); return@button }
            val price = product.optDouble("price", 0.0)
            val arr = BizStore.list(this, "biz_orders")
            arr.put(JSONObject().put("id", System.currentTimeMillis()).put("day", BizStore.today()).put("customer", cust.text.toString().trim())
                .put("product", product.optString("name")).put("qty", q).put("price", price).put("total", price * q).put("paid", false))
            BizStore.save(this, "biz_orders", arr); toast("Order added"); draw()
        })
        col.addView(label("ORDERS (tap to mark paid / unpaid, long-press not used)"))
        val orders = BizStore.objs(this, "biz_orders").reversed().take(30)
        if (orders.isEmpty()) col.addView(text("No orders yet.", 12f, 0xFF6F8577.toInt()))
        for (o in orders) {
            col.addView(card("${o.optString("day")}  ${o.optString("customer")}\n${o.optInt("qty")} x ${o.optString("product")} = %.2f  ${if (o.optBoolean("paid")) "PAID" else "UNPAID"}".format(o.optDouble("total"))) {
                togglePaid(o.optLong("id"))
            })
        }
        col.addView(button("INVOICE OF THE LAST ORDER (Word file)", cyan) { invoice() })
    }

    private fun togglePaid(id: Long) {
        val arr = BizStore.list(this, "biz_orders")
        for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); if (o.optLong("id") == id) o.put("paid", !o.optBoolean("paid")) }
        BizStore.save(this, "biz_orders", arr); draw()
    }

    private fun invoice() {
        val o = BizStore.objs(this, "biz_orders").lastOrNull() ?: run { toast("No order yet"); return }
        val text = "INVOICE\nDate: ${o.optString("day")}\nCustomer: ${o.optString("customer")}\n" +
            "Item: ${o.optString("product")}\nQuantity: ${o.optInt("qty")}\nUnit price: %.2f\nTotal: %.2f\nStatus: ${if (o.optBoolean("paid")) "PAID" else "UNPAID"}\n".format(o.optDouble("price"), o.optDouble("total"))
        val name = "invoice-" + (System.currentTimeMillis() / 1000) + ".docx"
        val uri = FileOut.save(this, name, DocFile.docx(text))
        toast(if (uri == null) "Could not save" else "Invoice saved: $name")
    }

    private fun productsTab() {
        col.addView(label("NEW PRODUCT"))
        val name = field("product name", ""); val price = field("price", "")
        col.addView(name); col.addView(price)
        col.addView(button("SAVE PRODUCT", green) {
            val pr = price.text.toString().toDoubleOrNull()
            if (name.text.toString().isBlank() || pr == null) { toast("Write a name and a price"); return@button }
            val arr = BizStore.list(this, "biz_products")
            arr.put(JSONObject().put("name", name.text.toString().trim()).put("price", pr))
            BizStore.save(this, "biz_products", arr); toast("Saved"); draw()
        })
        col.addView(label("PRODUCTS (tap to delete)"))
        for (pr in BizStore.objs(this, "biz_products")) {
            col.addView(card("${pr.optString("name")}  ·  %.2f".format(pr.optDouble("price"))) {
                val arr = BizStore.list(this, "biz_products"); val keep = JSONArray()
                for (i in 0 until arr.length()) if (arr.getJSONObject(i).optString("name") != pr.optString("name")) keep.put(arr.getJSONObject(i))
                BizStore.save(this, "biz_products", keep); draw()
            })
        }
    }

    private fun ledgerTab() {
        col.addView(label("INCOME OR EXPENSE"))
        val type = field("income or expense", "expense"); val amount = field("amount", ""); val note = field("note", "")
        col.addView(type); col.addView(amount); col.addView(note)
        col.addView(button("SAVE ENTRY", green) {
            val t = type.text.toString().trim().lowercase(); val a = amount.text.toString().toDoubleOrNull()
            if ((t != "income" && t != "expense") || a == null) { toast("Type income or expense, and an amount"); return@button }
            val arr = BizStore.list(this, "biz_ledger")
            arr.put(JSONObject().put("day", BizStore.today()).put("type", t).put("amount", a).put("note", note.text.toString().trim()))
            BizStore.save(this, "biz_ledger", arr); toast("Saved"); draw()
        })
        col.addView(label("TODAY"))
        for (e in BizStore.objs(this, "biz_ledger").filter { it.optString("day") == BizStore.today() }.reversed())
            col.addView(card("${e.optString("type")}  %.2f  ${e.optString("note")}".format(e.optDouble("amount"))) {})
    }

    /** Sales per product over the last 30 days, with a bar for each. */
    private fun analyticsTab() {
        val cal = java.util.Calendar.getInstance()
        val days = (0 until 30).map { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time).also { cal.add(java.util.Calendar.DAY_OF_YEAR, -1) } }.toSet()
        val orders = BizStore.objs(this, "biz_orders").filter { it.optString("day") in days }
        val byProduct = orders.groupBy { it.optString("product") }.mapValues { (_, v) -> v.sumOf { it.optDouble("total") } to v.sumOf { it.optInt("qty") } }
        col.addView(card("Last 30 days: ${orders.size} orders, total %.2f".format(orders.sumOf { it.optDouble("total") })) {})
        val max = byProduct.values.maxOfOrNull { it.first } ?: 0.0
        for ((name, v) in byProduct.entries.sortedByDescending { it.value.first }) {
            val bars = if (max <= 0) 0 else ((v.first / max) * 20).toInt().coerceAtLeast(1)
            col.addView(card("$name  ${v.second} sold  %.2f\n${"█".repeat(bars)}".format(v.first)) {})
        }
        if (byProduct.isEmpty()) col.addView(text("No sales in the last 30 days.", 12f, 0xFF6F8577.toInt()))
    }

    private fun reportTab() {
        col.addView(card(BizStore.dailyReport(this)) {})
        col.addView(button("SAVE WEEKLY SUMMARY (Word file)", cyan) {
            val cal = java.util.Calendar.getInstance()
            val week = (0 until 7).map { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time).also { cal.add(java.util.Calendar.DAY_OF_YEAR, -1) } }
            val sales = BizStore.objs(this, "biz_orders").filter { it.optString("day") in week }
            val text = "Weekly summary (last 7 days)\nOrders: ${sales.size}\nSales: %.2f\nPaid: %.2f\nUnpaid: %.2f"
                .format(sales.sumOf { it.optDouble("total") }, sales.filter { it.optBoolean("paid") }.sumOf { it.optDouble("total") }, sales.filter { !it.optBoolean("paid") }.sumOf { it.optDouble("total") })
            val uri = FileOut.save(this, "weekly-" + BizStore.today() + ".docx", DocFile.docx(text))
            toast(if (uri == null) "Could not save" else "Weekly summary saved")
        })
        col.addView(button("SAVE TODAY'S REPORT (Word file)", cyan) {
            val uri = FileOut.save(this, "report-" + BizStore.today() + ".docx", DocFile.docx(BizStore.dailyReport(this)))
            toast(if (uri == null) "Could not save" else "Report saved")
        })
    }

    private fun customersTab() {
        val list = AutoReplyService.customers(this)
        if (list.isEmpty()) col.addView(text("No customers yet. They appear when they message you through Auto Reply.", 12f, 0xFF6F8577.toInt()))
        for (c in list.take(50)) {
            val note = c.optString("note")
            col.addView(card("${c.optString("who")} · ${c.optString("app")}  ${if (c.optBoolean("interested")) "★ interested" else ""}\n${c.optInt("count")} messages · last: \"${c.optString("last_msg")}\"" + (if (note.isNotBlank()) "\nnote: $note" else "\n(tap to add a note)")) {
                val box = EditText(this).apply { setText(note); hint = "note about this customer" }
                android.app.AlertDialog.Builder(this).setTitle(c.optString("who")).setView(box)
                    .setPositiveButton("SAVE") { _, _ -> AutoReplyService.setCustomerNote(this, c.optString("who"), c.optString("app"), box.text.toString().trim()); draw() }
                    .setNegativeButton("CANCEL", null).show()
            })
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun label(s: String) = text(s, 12f, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) }
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun card(s: String, onTap: () -> Unit) = text(s, 13f, Color.WHITE).apply {
        background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
    private fun field(hint: String, value: String) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f
        setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
    }
}
