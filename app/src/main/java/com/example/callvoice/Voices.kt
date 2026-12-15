package com.example.callvoice

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.os.Handler
import android.os.Looper
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object Voices {
    fun prefs(c: Context): SharedPreferences =
        c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun dir(c: Context): File = File(c.filesDir, "voices").also { it.mkdirs() }

    // نأخذ آخر 9 أرقام عشان نتجاوز كود الدولة والصفر
    fun key(num: String): String = num.filter { it.isDigit() }.takeLast(9)

    fun callText(name: String) =
        if (name.isBlank()) "لديك مكالمة واردة" else "$name، لديك مكالمة واردة"

    fun smsText(name: String) =
        if (name.isBlank()) "لديك رسالة جديدة" else "$name، لديك رسالة جديدة"

    fun download(text: String, out: File): Boolean {
        val tmp = File(out.path + ".tmp")
        return try {
            val url = URL(
                "https://translate.google.com/translate_tts?ie=UTF-8&client=tw-ob&tl=ar&q=" +
                    URLEncoder.encode(text, "UTF-8")
            )
            val con = url.openConnection() as HttpURLConnection
            con.setRequestProperty("User-Agent", "Mozilla/5.0")
            con.connectTimeout = 15000
            con.readTimeout = 15000
            if (con.responseCode != 200) return false
            con.inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            if (tmp.length() > 0 && tmp.renameTo(out)) true else { tmp.delete(); false }
        } catch (e: Exception) {
            tmp.delete()
            false
        }
    }

    // times: عدد مرات التكرار، وshouldContinue: يوقف التكرار إذا رد على المكالمة أو انتهت
    fun play(c: Context, f: File, times: Int = 1, shouldContinue: () -> Boolean = { true }) {
        if (!f.exists()) return
        try {
            val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .build()
            am.requestAudioFocus(focus)

            // رفع صوت الوسائط حسب الإعداد، ثم إرجاعه بعد النطق
            val old = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val pct = prefs(c).getInt("vol", 100)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, max * pct / 100, 0)

            val mp = MediaPlayer()
            var enh: LoudnessEnhancer? = null
            val finish: () -> Unit = {
                try { enh?.release() } catch (e: Exception) {}
                mp.release()
                am.setStreamVolume(AudioManager.STREAM_MUSIC, old, 0)
                am.abandonAudioFocusRequest(focus)
            }
            mp.setAudioAttributes(attrs)
            mp.setDataSource(f.path)
            var left = times
            val handler = Handler(Looper.getMainLooper())
            mp.setOnCompletionListener {
                left--
                if (left > 0 && shouldContinue()) {
                    handler.postDelayed({
                        if (shouldContinue()) {
                            try { mp.seekTo(0); mp.start() } catch (e: Exception) { finish() }
                        } else finish()
                    }, 2000)
                } else finish()
            }
            mp.setOnErrorListener { _, _, _ -> finish(); true }
            mp.prepare()
            // تضخيم إضافي للصوت
            try {
                enh = LoudnessEnhancer(mp.audioSessionId).apply {
                    setTargetGain(1200)
                    enabled = true
                }
            } catch (e: Exception) {
            }
            mp.start()
        } catch (e: Exception) {
        }
    }
}
