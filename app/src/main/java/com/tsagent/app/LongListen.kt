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
 * Long listening: keeps listening across pauses until the owner taps again, so a long sentence (1 to 3 minutes)
 * is captured in full. Each piece of speech is added to the text as it is recognised.
 */
class LongListen(private val ctx: Context, private val onText: (String) -> Unit, private val onStop: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private var rec: SpeechRecognizer? = null
    private val text = StringBuilder()
    @Volatile var running = false
        private set

    fun start() {
        if (running) return
        running = true
        text.setLength(0)
        main.post {
            rec = SpeechRecognizer.createSpeechRecognizer(ctx)
            rec?.setRecognitionListener(listener)
            listenOnce()
        }
    }

    /** Stops listening; the text gathered so far is kept. */
    fun stop() {
        running = false
        main.post {
            try { rec?.stopListening() } catch (e: Exception) { }
            try { rec?.destroy() } catch (e: Exception) { }
            rec = null
            onStop()
        }
    }

    private fun listenOnce() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
        try { rec?.startListening(i) } catch (e: Exception) { stop() }
    }

    private fun add(piece: String) {
        val p = piece.trim()
        if (p.isEmpty()) return
        if (text.isNotEmpty()) text.append(' ')
        text.append(p)
        onText(text.toString())
    }

    private val listener = object : RecognitionListener {
        override fun onResults(results: Bundle?) {
            add(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
            if (running) main.post { listenOnce() }
        }
        override fun onPartialResults(partial: Bundle?) { }
        override fun onError(error: Int) {
            // silence or no match: keep listening while the owner has not stopped
            if (running && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) main.post { listenOnce() }
            else if (running) stop()
        }
        override fun onReadyForSpeech(params: Bundle?) { }
        override fun onBeginningOfSpeech() { }
        override fun onRmsChanged(rmsdB: Float) { }
        override fun onBufferReceived(buffer: ByteArray?) { }
        override fun onEndOfSpeech() { }
        override fun onEvent(eventType: Int, params: Bundle?) { }
    }
}
