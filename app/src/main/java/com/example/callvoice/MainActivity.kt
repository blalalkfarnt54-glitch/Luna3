package com.example.callvoice

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var nameBox: EditText
    private lateinit var namesNum: TextView
    private lateinit var failedNum: TextView
    private lateinit var recLabel: TextView
    private var recorder: MediaRecorder? = null
    private val ui = Handler(Looper.getMainLooper())

    private val perms = arrayOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.RECEIVE_SMS
    )

    private val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
    private val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun c(h: String) = Color.parseColor(h)

    private fun bg(fill: String, radius: Int, stroke: String? = null) = GradientDrawable().apply {
        setColor(c(fill))
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), c(stroke))
    }

    private fun tv(t: String, size: Float, color: String = "#FFFFFF", bold: Boolean = false) =
        TextView(this).apply {
            text = t
            textSize = size
            setTextColor(c(color))
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = bg("#B3141A45", 22, "#5B4BD6")
        setPadding(dp(18), dp(16), dp(18), dp(16))
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14) }
    }

    private fun mainButton(t: String, onClick: () -> Unit) = TextView(this).apply {
        text = t
        textSize = 19f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(c("#6D28D9"), c("#8B5CF6"))
        ).apply { cornerRadius = dp(28).toFloat() }
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(MATCH, dp(58)).apply { topMargin = dp(18) }
    }

    private fun softButton(t: String, onClick: () -> Unit) = TextView(this).apply {
        text = t
        textSize = 18f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        background = bg("#B3141A45", 28, "#4B4AA0")
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(MATCH, dp(54)).apply { topMargin = dp(14) }
    }

    private fun tile(icon: String, label: String, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        background = bg("#B3141A45", 20, "#3B3A8A")
        setPadding(dp(4), dp(16), dp(4), dp(16))
        addView(tv(icon, 26f).apply { gravity = Gravity.CENTER })
        addView(tv(label, 12f, "#E2E8F0").apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, 0)
        })
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f).apply {
            marginStart = dp(4)
            marginEnd = dp(4)
        }
    }

    private fun statCol(num: TextView, label: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        addView(num.apply { gravity = Gravity.CENTER })
        addView(tv(label, 13f, "#CBD5E1").apply { gravity = Gravity.CENTER })
        layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = c("#070B24")
        window.navigationBarColor = c("#0B0720")
        val p = Voices.prefs(this)

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(40), dp(18), dp(28))
        }

        // الرأس
        col.addView(TextView(this).apply {
            text = "🎯"
            textSize = 40f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(c("#337C3AED"))
                setStroke(dp(2), c("#7C3AED"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(96), dp(96)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
        })
        col.addView(tv("مساعد القيادة 🚗", 32f, bold = true).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(16) }
        })
        col.addView(tv("ينطق اسم المتصل أو المرسل بصوت عالي وأنت تسوق، بدون إنترنت", 15f, "#94A3B8").apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) }
        })

        // بطاقة الاسم
        val nameCard = card()
        nameCard.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(tv("👤", 22f))
            addView(tv("  ماذا تحب أن أناديك؟", 18f, bold = true))
        })
        nameBox = EditText(this).apply {
            hint = "مثال: أبو أحمد"
            setText(p.getString("name", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(c("#64748B"))
            textSize = 20f
            inputType = InputType.TYPE_CLASS_TEXT
            isSingleLine = true
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = bg("#66000000", 18, "#5B4BD6")
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12) }
        }
        nameCard.addView(nameBox)
        col.addView(nameCard)

        // بطاقة الصوت
        val volCard = card()
        volCard.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(tv("قوة الصوت", 17f, bold = true))
            addView(SeekBar(this@MainActivity).apply {
                max = 100
                progress = p.getInt("vol", 100)
                progressTintList = ColorStateList.valueOf(c("#8B5CF6"))
                thumbTintList = ColorStateList.valueOf(c("#A78BFA"))
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, v: Int, fromUser: Boolean) {
                        if (fromUser) p.edit().putInt("vol", v).apply()
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
                layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f).apply {
                    marginStart = dp(12)
                    marginEnd = dp(12)
                }
            })
            addView(tv("🔊", 22f))
        })
        col.addView(volCard)

        col.addView(mainButton("💾  حفظ وتحديث الأصوات") { save() })
        col.addView(softButton("▶  تجربة الصوت") { testVoice() })

        status = tv("اكتب اسمك، وصّل الإنترنت، واضغط حفظ. بعدها يشتغل بدون نت.", 14f, "#A5B4FC").apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14) }
        }
        col.addView(status)

        // الأزرار الأربعة
        val recTile = tile("🎙️", "تسجيل صوتك") { toggleRecord() }
        recLabel = recTile.getChildAt(1) as TextView
        col.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(recTile)
            addView(tile("📁", "استيراد من ملف") { pickFile() })
            addView(tile("🗑️", "مسح الكل") { confirmClear() })
            addView(tile("⬇️", "تحميل صوت جديد") { regenerate() })
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(16) }
        })

        // الإحصائيات
        namesNum = tv("0", 26f, bold = true)
        failedNum = tv("0", 26f, bold = true)
        val statsCard = card()
        statsCard.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                addView(tv("🏆", 26f).apply { gravity = Gravity.CENTER })
                addView(tv("الإحصائيات", 14f, "#E2E8F0", true).apply { gravity = Gravity.CENTER })
                layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
            })
            addView(statCol(namesNum, "الأسماء"))
            addView(statCol(failedNum, "الفاشل"))
        })
        col.addView(statsCard)

        // نصيحة
        val tip = card()
        tip.addView(tv("💡  ركّز على الطريق.. ونحن نخبرك بمن يتصل", 16f, "#E2E8F0").apply {
            gravity = Gravity.CENTER
        })
        col.addView(tip)

        setContentView(ScrollView(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(c("#070B24"), c("#1B1050"), c("#0B0720"))
            )
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            addView(col)
        })

        requestPermissions(perms, 1)
    }

    override fun onResume() {
        super.onResume()
        refreshStats()
    }

    private fun refreshStats() {
        val n = Voices.dir(this).listFiles()?.count { it.name.startsWith("call_") } ?: 0
        namesNum.text = n.toString()
        failedNum.text = Voices.prefs(this).getInt("failed", 0).toString()
    }

    private fun say(s: String) = runOnUiThread { status.text = s }

    private fun save() {
        Voices.prefs(this).edit()
            .putString("name", nameBox.text.toString().trim())
            .apply()
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(perms, 1)
        }
        Thread { generate() }.start()
    }

    private fun testVoice() {
        val d = Voices.dir(this)
        val custom = File(d, "custom_call.m4a")
        Voices.play(this, if (custom.exists()) custom else File(d, "generic_call.mp3"))
    }

    // تسجيل صوتك: يُستخدم للأرقام غير المسجلة
    private fun toggleRecord() {
        if (recorder != null) {
            stopRecord()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2)
            say("اسمح بإذن المايك ثم اضغط «تسجيل صوتك» مرة ثانية")
            return
        }
        try {
            val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(File(Voices.dir(this), "custom_call.m4a").path)
            r.prepare()
            r.start()
            recorder = r
            recLabel.text = "⏹ إيقاف"
            say("🔴 جاري التسجيل... قل مثلاً: لديك مكالمة واردة")
            ui.postDelayed({ if (recorder != null) stopRecord() }, 8000)
        } catch (e: Exception) {
            recorder = null
            say("تعذر التسجيل ❌")
        }
    }

    private fun stopRecord() {
        val f = File(Voices.dir(this), "custom_call.m4a")
        try {
            recorder?.stop()
            say("تم حفظ تسجيلك ✅ وبيُستخدم للأرقام غير المسجلة")
        } catch (e: Exception) {
            f.delete()
            say("التسجيل قصير جداً، جرب مرة ثانية")
        }
        recorder?.release()
        recorder = null
        recLabel.text = "تسجيل صوتك"
    }

    private fun pickFile() {
        val i = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "audio/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(i, 3)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 3 && resultCode == RESULT_OK) {
            val u = data?.data ?: return
            try {
                contentResolver.openInputStream(u)?.use { i ->
                    File(Voices.dir(this), "custom_call.m4a").outputStream().use { o -> i.copyTo(o) }
                }
                say("تم استيراد الملف ✅ وبيُستخدم للأرقام غير المسجلة")
            } catch (e: Exception) {
                say("تعذر استيراد الملف ❌")
            }
        }
    }

    private fun confirmClear() {
        AlertDialog.Builder(this)
            .setTitle("مسح كل الأصوات؟")
            .setMessage("بتحتاج إنترنت لتوليدها من جديد.")
            .setPositiveButton("مسح") { _, _ ->
                Voices.dir(this).listFiles()?.forEach { it.delete() }
                Voices.prefs(this).edit().putInt("failed", 0).apply()
                refreshStats()
                say("تم مسح الأصوات")
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    // إعادة توليد كل الأصوات من جديد (ما عدا تسجيلك)
    private fun regenerate() {
        Voices.dir(this).listFiles()
            ?.filter { !it.name.startsWith("custom_") }
            ?.forEach { it.delete() }
        save()
    }

    private fun generate() {
        val dir = Voices.dir(this)
        val name = Voices.prefs(this).getString("name", "") ?: ""

        say("جاري تجهيز الأصوات...")
        val ok1 = Voices.download(Voices.callText(name), File(dir, "generic_call.mp3"))
        val ok2 = Voices.download(Voices.smsText(name), File(dir, "generic_sms.mp3"))
        if (!ok1 && !ok2) {
            say("تعذر التحميل ❌\nتأكد من الإنترنت وجرب مرة ثانية")
            return
        }

        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            say("تم حفظ الاسم ✅\nلكن اسمح بإذن جهات الاتصال ثم اضغط الزر مرة ثانية")
            return
        }

        val contacts = LinkedHashMap<String, String>()
        contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ), null, null, null
        )?.use {
            while (it.moveToNext()) {
                val n = it.getString(0) ?: continue
                val key = Voices.key(it.getString(1) ?: continue)
                if (key.length >= 7) contacts[key] = n
            }
        }

        var done = 0
        var failed = 0
        for ((key, n) in contacts) {
            val call = File(dir, "call_$key.mp3")
            val sms = File(dir, "sms_$key.mp3")
            if (!call.exists() && !Voices.download("$n يتصل بك", call)) failed++
            if (!sms.exists() && !Voices.download("رسالة من $n", sms)) failed++
            done++
            say("جاري التجهيز: $done من ${contacts.size}")
        }
        Voices.prefs(this).edit().putInt("failed", failed).apply()
        runOnUiThread { refreshStats() }
        say("تم ✅ جاهز يشتغل بدون إنترنت")
    }
}
