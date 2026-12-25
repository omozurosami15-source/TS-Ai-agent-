package com.tsagent.app

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Speaks in Bangla, offline, with Android's own text-to-speech. Falls back to English if Bangla is not installed. */
object Voice {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null

    fun init(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val t = tts ?: return@TextToSpeech
                val bn = t.setLanguage(Locale("bn", "BD"))
                if (bn == TextToSpeech.LANG_MISSING_DATA || bn == TextToSpeech.LANG_NOT_SUPPORTED) t.setLanguage(Locale("bn"))
                t.setSpeechRate(0.95f)
                ready = true
                pending?.let { speak(it) }; pending = null
            }
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        val t = tts
        if (!ready || t == null) { pending = text; return }
        t.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), "ts-" + System.nanoTime())
    }

    fun stop() { tts?.stop() }
}
