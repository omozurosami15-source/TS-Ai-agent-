package com.tsagent.app

/**
 * Mini App Store: the built-in mini apps of TS Agent. Each one can be turned on or off by the owner.
 * Third-party plugins are not loaded here (they would run code from outside, which needs a review first).
 */
object MiniAppStore {
    data class Mini(val id: String, val title: String, val what: String, val page: Class<*>)

    val all: List<Mini> = listOf(
        Mini("notes", "Notes", "দ্রুত নোট লেখা ও খোঁজা", NotesActivity::class.java),
        Mini("calc", "Calculator", "সহজ ক্যালকুলেটর", CalcActivity::class.java),
        Mini("converter", "Converter", "দৈর্ঘ্য, ওজন, তাপমাত্রা, মুদ্রা বদলানো", ConverterActivity::class.java),
        Mini("qr", "QR & Barcode", "QR তৈরি ও স্ক্যান", CodesActivity::class.java),
        Mini("clipboard", "Clipboard", "কপি করা লেখার ইতিহাস", ClipboardActivity::class.java),
        Mini("files", "Files", "ফোনের ফাইল দেখা", FilesActivity::class.java),
        Mini("tasks", "Task List", "কাজের তালিকা ও টিক", TaskListActivity::class.java),
        Mini("encode", "Encode & Decode", "Base64, URL, HTML বদলানো", EncodeActivity::class.java),
        Mini("thumbnail", "Thumbnail Studio", "ইউটিউব থাম্বনেল বানানো", ThumbnailActivity::class.java),
        Mini("markdown", "Markdown Editor", "মার্কডাউন লেখা ও প্রিভিউ", MarkdownActivity::class.java),
        Mini("warranty", "Warranty Tracker", "পণ্যের ওয়ারেন্টির তারিখ মনে করানো", WarrantyActivity::class.java),
        Mini("customers", "Customer Manager", "গ্রাহকের তালিকা (অফলাইন)", CustomerActivity::class.java),
        Mini("stock", "Stock Manager", "পণ্যের স্টক (অফলাইন)", StockActivity::class.java),
        Mini("profitloss", "Profit & Loss", "বিক্রি, খরচ ও লাভ-ক্ষতি (অফলাইন)", ProfitLossActivity::class.java),
        Mini("subscriptions", "Subscription Manager", "সাবস্ক্রিপশনের হিসাব রাখা", SubscriptionActivity::class.java),
        Mini("documents", "Document Organizer", "গুরুত্বপূর্ণ ডকুমেন্ট সাজানো", DocumentsActivity::class.java),
        Mini("devtools", "Developer Tools", "JSON ঠিক করা, Hash, Regex (অফলাইন)", DevToolsActivity::class.java),
        Mini("expense", "Expense Tracker", "আয়-ব্যয়ের হিসাব ও মোট", ExpenseActivity::class.java),
        Mini("password", "Password Strength", "পাসওয়ার্ড কতটা শক্ত দেখা", PasswordCheckActivity::class.java),
        Mini("habit", "Habit Tracker", "প্রতিদিনের অভ্যাস ও ধারা", HabitActivity::class.java),
        Mini("invoice", "Invoice", "ইনভয়েস বানিয়ে শেয়ার", InvoiceActivity::class.java),
        Mini("pdf", "PDF Tools", "ছবি থেকে PDF, PDF-এর প্রথম পাতা", PdfToolsActivity::class.java),
        Mini("storage", "Storage Analyzer", "কোথায় কত জায়গা যাচ্ছে (শুধু দেখে)", StorageAnalyzerActivity::class.java),
        Mini("apitester", "API Tester", "API-তে অনুরোধ পাঠিয়ে উত্তর দেখা (বিনামূল্যে)", ApiTesterActivity::class.java),
        Mini("speech", "Speech to Text", "কথা থেকে লেখা (বিনামূল্যে, ফোনের স্বীকৃতি)", SpeechToTextActivity::class.java),
        Mini("bgremove", "Background Remover", "ছবির পেছন সরানো (ফোনে, মানুষের ছবি)", BackgroundRemoverActivity::class.java),
        Mini("scanner", "Document Scanner", "ক্যামেরায় পাতা তুলে PDF বানানো", DocumentScannerActivity::class.java),
        Mini("docai", "AI Document Analyzer", "PDF-এর পাতা AI-কে দেখিয়ে প্রশ্নোত্তর", DocumentAnalyzerActivity::class.java),
        Mini("social", "Social & YouTube", "ক্যাপশন, হ্যাশট্যাগ, YouTube শিরোনাম ও বিবরণ", SocialToolsActivity::class.java)
    )

    private const val KEY = "mini_apps_off"

    /** Tools that need the internet or a paid service. Offline Tools Mode turns these off. */
    val onlineOnly = setOf("apitester", "docai", "social")

    fun offlineMode(ctx: android.content.Context): Boolean = Profiles.prefs(ctx).getBoolean("offline_mode", false)

    fun setOfflineMode(ctx: android.content.Context, on: Boolean) = Profiles.prefs(ctx).edit().putBoolean("offline_mode", on).apply()

    /** On when the tool works without the internet, and Offline Tools Mode is not hiding it. */
    fun usable(ctx: android.content.Context, id: String): Boolean = isOn(ctx, id) && !(offlineMode(ctx) && id in onlineOnly)

    fun offSet(ctx: android.content.Context): MutableSet<String> =
        Profiles.prefs(ctx).getStringSet(KEY, emptySet())?.toMutableSet() ?: mutableSetOf()

    fun isOn(ctx: android.content.Context, id: String): Boolean = id !in offSet(ctx)

    fun setOn(ctx: android.content.Context, id: String, on: Boolean) {
        val s = offSet(ctx)
        if (on) s.remove(id) else s.add(id)
        Profiles.prefs(ctx).edit().putStringSet(KEY, s).apply()
    }
}
