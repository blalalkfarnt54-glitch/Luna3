package com.example.callvoice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object Voices {
    fun dir(c: Context): File = File(c.filesDir, "voices").also { it.mkdirs() }

    // نأخذ آخر 9 أرقام عشان نتجاوز كود الدولة والصفر
    fun key(num: String): String = num.filter { it.isDigit() }.takeLast(9)

    fun download(text: String, out: File): Boolean {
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
            con.inputStream.use { i -> out.outputStream().use { o -> i.copyTo(o) } }
            out.length() > 0
        } catch (e: Exception) {
            out.delete()
            false
        }
    }

    fun play(f: File) {
        if (!f.exists()) return
        try {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(f.path)
                setOnCompletionListener { it.release() }
                setOnErrorListener { mp, _, _ -> mp.release(); true }
                prepare()
                start()
            }
        } catch (e: Exception) {
        }
    }
}
