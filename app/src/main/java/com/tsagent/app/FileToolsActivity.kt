package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** File tools: extract a ZIP into a new folder, and find duplicate files among the ones you pick. */
class FileToolsActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private val main = Handler(Looper.getMainLooper())
    private val pickZip = 741
    private val pickFiles = 742
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "ফাইল সরঞ্জাম", "ZIP খুলুন, অথবা একাধিক ফাইল দিয়ে একই ফাইল খুঁজুন।", { finish() }))
        col.addView(AppUi.solid(this, "Open ZIP") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip"), pickZip)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "Find duplicate files (several selected)", Theme.C) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), pickFiles)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        out = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.35f); setPadding(dp(12), dp(12), dp(12), dp(12)); background = AppUi.card(this@FileToolsActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (res != RESULT_OK || data == null) return
        when (req) {
            pickZip -> data.data?.let { uri ->
                out.text = "ZIP খোলা হচ্ছে..."
                Thread {
                    val msg = try { "খোলা হয়েছে: ${FileTools.extractZip(this, uri)} টা ফাইল, Downloads/TS Agent/extracted-... ফোল্ডারে।" } catch (e: Exception) { "হয়নি: " + (e.message ?: "") }
                    main.post { out.text = msg }
                }.start()
            }
            pickFiles -> {
                val uris = mutableListOf<Uri>()
                data.clipData?.let { for (i in 0 until it.itemCount) uris += it.getItemAt(i).uri }
                data.data?.let { uris += it }
                out.text = "ডুপ্লিকেট খোঁজা হচ্ছে..."
                Thread {
                    val groups = try { FileTools.duplicates(this, uris) } catch (e: Exception) { emptyList() }
                    val msg = if (groups.isEmpty()) "কোনো ডুপ্লিকেট পাওয়া যায়নি।"
                        else groups.withIndex().joinToString("\n\n") { (i, g) -> "দল ${i + 1} (একই ফাইল):\n" + g.joinToString("\n") { "  • $it" } }
                    main.post { out.text = msg }
                }.start()
            }
        }
    }
}
