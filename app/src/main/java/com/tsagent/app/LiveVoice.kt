package com.tsagent.app

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.DataInputStream
import java.io.OutputStream
import java.net.URLEncoder
import java.security.SecureRandom
import javax.net.ssl.SSLSocketFactory

/**
 * Natural voice conversation with Gemini Live (BidiGenerateContent over a WebSocket).
 * The microphone (16 kHz PCM) is streamed up; the model's voice (24 kHz PCM) is played as it arrives.
 * When you start talking while the model speaks, playback stops (the model is told it was interrupted).
 * Written without a WebSocket library: a small RFC 6455 client over TLS.
 */
class LiveVoice(private val ctx: Context, private val onStatus: (String) -> Unit) {
    private val host = "generativelanguage.googleapis.com"
    @Volatile private var running = false
    private var socket: javax.net.ssl.SSLSocket? = null
    private var out: OutputStream? = null
    private var recorder: AudioRecord? = null
    private var track: AudioTrack? = null

    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash-native-audio-preview-09-2025"
    }

    val isRunning: Boolean get() = running

    fun start(system: String, voice: String = "Puck") {
        if (running) return
        val key = (ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE).getString("key_gemini", "") ?: "").trim()
        if (key.isEmpty()) { onStatus("Add a Gemini key in Settings first."); return }
        val model = (ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE).getString("live_model", "") ?: "").trim().ifBlank { DEFAULT_MODEL }
        running = true
        Thread {
            try {
                connect(key)
                send(JSONObject().put("setup", JSONObject()
                    .put("model", "models/$model")
                    .put("generationConfig", JSONObject()
                        .put("responseModalities", JSONArray().put("AUDIO"))
                        .put("speechConfig", JSONObject().put("voiceConfig", JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", voice)))))
                    .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
                    .put("realtimeInputConfig", JSONObject().put("automaticActivityDetection", JSONObject()))
                ).toString())
                onStatus("Connecting...")
                readLoop()
            } catch (e: Exception) {
                onStatus("Live voice stopped: " + (e.message ?: "connection problem"))
            } finally {
                stop()
            }
        }.start()
    }

    fun stop() {
        if (!running) return
        running = false
        try { recorder?.stop() } catch (e: Exception) { }
        try { recorder?.release() } catch (e: Exception) { }
        try { track?.stop() } catch (e: Exception) { }
        try { track?.release() } catch (e: Exception) { }
        recorder = null; track = null
        try { socket?.close() } catch (e: Exception) { }
        socket = null; out = null
        onStatus("Ended.")
    }

    // ---- microphone up, voice down ----

    @SuppressLint("MissingPermission")
    private fun startMic() {
        val rate = 16000
        val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 3200) * 2)
        recorder = rec
        rec.startRecording()
        Thread {
            val buf = ByteArray(3200)                       // 100 ms of audio
            while (running) {
                val n = rec.read(buf, 0, buf.size)
                if (n > 0) {
                    val msg = JSONObject().put("realtimeInput", JSONObject().put("audio", JSONObject()
                        .put("mimeType", "audio/pcm;rate=16000")
                        .put("data", Base64.encodeToString(buf, 0, n, Base64.NO_WRAP))))
                    try { send(msg.toString()) } catch (e: Exception) { break }
                }
            }
        }.start()
    }

    private fun playAudio(pcm: ByteArray) {
        var t = track
        if (t == null) {
            val rate = 24000
            val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            t = AudioTrack.Builder()
                .setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(maxOf(min, 9600) * 2).setTransferMode(AudioTrack.MODE_STREAM).build()
            t.play()
            track = t
        }
        t.write(pcm, 0, pcm.size)
    }

    private fun stopPlayback() { try { track?.pause(); track?.flush(); track?.play() } catch (e: Exception) { } }

    // ---- receiving ----

    private fun readLoop() {
        val input = DataInputStream(socket!!.inputStream)
        var started = false
        while (running) {
            val msg = readMessage(input) ?: break
            val j = try { JSONObject(msg) } catch (e: Exception) { continue }
            if (j.has("setupComplete") && !started) {
                started = true
                startMic()
                onStatus("Listening. Talk naturally.")
            }
            val sc = j.optJSONObject("serverContent") ?: continue
            if (sc.optBoolean("interrupted")) { stopPlayback(); onStatus("Listening.") }
            val parts = sc.optJSONObject("modelTurn")?.optJSONArray("parts")
            if (parts != null) for (i in 0 until parts.length()) {
                val inline = parts.getJSONObject(i).optJSONObject("inlineData") ?: continue
                onStatus("Speaking...")
                playAudio(Base64.decode(inline.optString("data"), Base64.DEFAULT))
            }
            if (sc.optBoolean("turnComplete")) onStatus("Listening. Talk naturally.")
        }
    }

    // ---- WebSocket (RFC 6455) client over TLS ----

    private fun connect(key: String) {
        val path = "/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=" + URLEncoder.encode(key, "UTF-8")
        val s = (SSLSocketFactory.getDefault().createSocket(host, 443) as javax.net.ssl.SSLSocket)
        s.soTimeout = 0
        socket = s
        out = s.outputStream
        val nonce = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val req = "GET $path HTTP/1.1\r\nHost: $host\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n" +
            "Sec-WebSocket-Key: ${Base64.encodeToString(nonce, Base64.NO_WRAP)}\r\nSec-WebSocket-Version: 13\r\n\r\n"
        out!!.write(req.toByteArray(Charsets.US_ASCII)); out!!.flush()
        val input = DataInputStream(s.inputStream)
        val head = StringBuilder()
        while (true) {
            val b = input.read(); if (b < 0) throw Exception("connection closed during handshake")
            head.append(b.toChar())
            if (head.endsWith("\r\n\r\n")) break
            if (head.length > 8192) throw Exception("bad handshake")
        }
        if (!head.startsWith("HTTP/1.1 101")) throw Exception(head.lineSequence().firstOrNull() ?: "handshake failed")
    }

    @Synchronized
    private fun send(text: String) {
        val payload = text.toByteArray(Charsets.UTF_8)
        val o = out ?: throw Exception("not connected")
        val mask = ByteArray(4).also { SecureRandom().nextBytes(it) }
        val frame = java.io.ByteArrayOutputStream()
        frame.write(0x81)                                    // FIN + text
        val len = payload.size
        when {
            len < 126 -> frame.write(0x80 or len)
            len < 65536 -> { frame.write(0x80 or 126); frame.write(len shr 8); frame.write(len and 0xFF) }
            else -> { frame.write(0x80 or 127); for (i in 7 downTo 0) frame.write((len.toLong() shr (8 * i)).toInt() and 0xFF) }
        }
        frame.write(mask)
        for (i in payload.indices) frame.write(payload[i].toInt() xor mask[i % 4].toInt())
        o.write(frame.toByteArray()); o.flush()
    }

    /** Reads one whole message (joins fragments). Answers pings. Returns null when the server closes. */
    private fun readMessage(input: DataInputStream): String? {
        val acc = java.io.ByteArrayOutputStream()
        while (true) {
            val b0 = input.read(); if (b0 < 0) return null
            val b1 = input.read(); if (b1 < 0) return null
            val fin = (b0 and 0x80) != 0
            val opcode = b0 and 0x0F
            var len = (b1 and 0x7F).toLong()
            if (len == 126L) len = ((input.read() shl 8) or input.read()).toLong()
            else if (len == 127L) { len = 0; for (i in 0 until 8) len = (len shl 8) or input.read().toLong() }
            val masked = (b1 and 0x80) != 0
            val mask = if (masked) ByteArray(4).also { input.readFully(it) } else null
            val data = ByteArray(len.toInt()).also { input.readFully(it) }
            if (mask != null) for (i in data.indices) data[i] = (data[i].toInt() xor mask[i % 4].toInt()).toByte()
            when (opcode) {
                0x8 -> return null                           // close
                0x9 -> sendPong(data)                        // ping
                0xA -> {}                                    // pong
                else -> { acc.write(data); if (fin) return String(acc.toByteArray(), Charsets.UTF_8) }
            }
        }
    }

    private fun sendPong(data: ByteArray) {
        val o = out ?: return
        val mask = ByteArray(4).also { SecureRandom().nextBytes(it) }
        val f = java.io.ByteArrayOutputStream()
        f.write(0x8A); f.write(0x80 or data.size); f.write(mask)
        for (i in data.indices) f.write(data[i].toInt() xor mask[i % 4].toInt())
        synchronized(this) { o.write(f.toByteArray()); o.flush() }
    }
}
