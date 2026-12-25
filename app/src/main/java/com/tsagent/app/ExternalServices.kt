package com.tsagent.app

/** External services the app can use, and whether each one is set up. Only "set or not" is shown; no key is ever displayed. */
object ExternalServices {
    data class Service(val name: String, val purpose: String, val isSet: () -> Boolean)

    val all = listOf(
        Service("AI সার্ভার", "উত্তর, ছবি ও বিশ্লেষণ (সার্ভারে কী)") { Config.AI_SERVER.isNotBlank() },
        Service("Pexels", "উত্তরে ছবি খোঁজা") { Config.PEXELS_KEY.isNotBlank() },
        Service("ভিডিও তৈরি", "ভিডিও জেনারেটর") { Config.VIDEO_TOKEN.isNotBlank() },
        Service("ওয়েবসাইট (লগইন)", "অ্যাকাউন্ট ও ব্যাকআপ") { Config.AUTH_BASE.isNotBlank() && !Config.AUTH_BASE.contains("YOUR-DOMAIN") },
        Service("Firebase (TS Chat)", "মেসেজ") { true },
        Service("Google Drive", "ব্যাকআপ") { true }
    )
}
