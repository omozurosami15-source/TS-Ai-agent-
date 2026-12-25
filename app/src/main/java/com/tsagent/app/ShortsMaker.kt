package com.tsagent.app

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaMuxer
import android.net.Uri
import org.json.JSONArray
import java.io.File
import java.nio.ByteBuffer

/**
 * Short clips from one of your own videos: Gemini picks the best parts (with start and end seconds),
 * and the phone cuts them out without re-encoding (fast, no quality loss). Cuts start at the nearest key frame before the start time.
 */
object ShortsMaker {
    class Segment(val start: Double, val end: Double, val title: String, val hashtags: List<String>)

    /** Asks Gemini for [count] clips of about [seconds] each, from a video up to about 18 MB. */
    fun plan(ctx: Context, video: ByteArray, mime: String, count: Int, seconds: Int, language: String): List<Segment> {
        val prompt = "From this video, choose the $count most engaging parts for short vertical videos, each about $seconds seconds long. " +
            "Return ONLY a JSON array, no markdown: [{\"start\":12.5,\"end\":40.0,\"title\":\"...\",\"hashtags\":[\"#...\"]}]. " +
            "Times are seconds from the start of the video. Each part must stay inside the video and not overlap another part. " +
            "Titles and hashtags in $language. No emojis."
        val (raw, _) = Gemini.call(ctx, "You find the best moments in videos and write short titles.",
            listOf(Gemini.inlinePart(mime, video), Gemini.textPart(prompt)), 4000, null, false)
        val a = raw.indexOf('['); val b = raw.lastIndexOf(']')
        if (a < 0 || b <= a) throw Exception("The AI did not return clip times. Try a shorter video.")
        val arr = JSONArray(raw.substring(a, b + 1))
        val out = ArrayList<Segment>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val s = o.optDouble("start", -1.0); val e = o.optDouble("end", -1.0)
            if (s < 0 || e <= s) continue
            val tags = o.optJSONArray("hashtags")?.let { t -> (0 until t.length()).map { t.getString(it).trim().let { x -> if (x.startsWith("#")) x else "#$x" } } } ?: emptyList()
            out += Segment(s, e, o.optString("title"), tags)
        }
        if (out.isEmpty()) throw Exception("No clip times came back.")
        return out
    }

    /** Copies the part of the video between start and end into an MP4 file. Returns the file. */
    fun cut(ctx: Context, src: Uri, startSec: Double, endSec: Double, out: File): File {
        val ex = MediaExtractor()
        ex.setDataSource(ctx, src, null)
        val mux = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val map = HashMap<Int, Int>()
        var videoTrack = -1
        for (i in 0 until ex.trackCount) {
            val f = ex.getTrackFormat(i)
            val mime = f.getString(android.media.MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                map[i] = mux.addTrack(f)
                if (mime.startsWith("video/") && videoTrack < 0) videoTrack = i
                ex.selectTrack(i)
            }
        }
        if (map.isEmpty()) { ex.release(); mux.release(); throw Exception("No audio or video found in this file.") }
        val startUs = (startSec * 1_000_000).toLong()
        val endUs = (endSec * 1_000_000).toLong()
        ex.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        mux.start()
        val buf = ByteBuffer.allocate(4 * 1024 * 1024)
        val info = MediaCodec.BufferInfo()
        var started = false
        var baseUs = 0L
        while (true) {
            val size = ex.readSampleData(buf, 0)
            if (size < 0) break
            val t = ex.sampleTime
            val track = ex.sampleTrackIndex
            if (t > endUs) break
            val key = (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0
            if (!started) {
                if (track == videoTrack && key && t >= 0) { started = true; baseUs = t }   // start on a key frame
                else { ex.advance(); continue }
            }
            val outTrack = map[track]
            if (outTrack != null && t >= baseUs) {
                info.offset = 0; info.size = size
                info.presentationTimeUs = t - baseUs
                info.flags = if (key) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                mux.writeSampleData(outTrack, buf, info)
            }
            ex.advance()
        }
        mux.stop(); mux.release(); ex.release()
        return out
    }
}
