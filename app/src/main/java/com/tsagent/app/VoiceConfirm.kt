package com.tsagent.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Ask a yes or no question out loud and listen for the answer.
 * - Yes words: ধরো, ধরুন, হ্যাঁ, ঠিক আছে, yes, ok, pick up  -> onYes
 * - No words: না, বাদ, থাক, cancel, no                          -> onNo
 * - No answer within the time, or an answer we do not understand -> nothing happens (silence)
 * Works offline with the phone's own speech recognition; no API key.
 */
object VoiceConfirm {
    private val yes = listOf("ধরো", "ধরুন", "হ্যাঁ", "হা ", "ঠিক আছে", "ধরে", "yes", "ok", "okay", "pick up", "answer")
    private val no = listOf("না", "বাদ", "থাক", "cancel", "no", "reject", "decline")
    private val main = Handler(Looper.getMainLooper())

    fun decide(said: String): Boolean? {
        val t = " " + said.lowercase().trim() + " "
        if (no.any { t.contains(" $it") || t.contains("$it ") }) return false
        if (yes.any { t.contains(it) }) return true
        return null
    }

    /** Speaks [question], then listens for [timeoutMs]. Silent if nothing clear is said. */
    fun ask(ctx: Context, question: String, timeoutMs: Long = 8000L, onYes: () -> Unit, onNo: () -> Unit = {}) {
        Voice.init(ctx)
        Voice.speak(question)
        val waitBeforeListen = 1500L + question.length * 60L
        main.postDelayed({ listen(ctx, timeoutMs, onYes, onNo) }, waitBeforeListen)
    }

    private fun listen(ctx: Context, timeoutMs: Long, onYes: () -> Unit, onNo: () -> Unit) {
        val rec = SpeechRecognizer.createSpeechRecognizer(ctx)
        var done = false
        val stop = Runnable { if (!done) { done = true; rec.cancel(); rec.destroy() } }
        main.postDelayed(stop, timeoutMs)
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onResults(b: Bundle?) {
                if (done) return
                done = true; main.removeCallbacks(stop); rec.destroy()
                val said = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                when (decide(said)) { true -> onYes(); false -> onNo(); null -> Unit }
            }
            override fun onError(error: Int) { if (!done) { done = true; main.removeCallbacks(stop); rec.destroy() } }
            override fun onReadyForSpeech(p: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        rec.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD"))
    }
}
