package com.example.callvoice

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.ContactsContract
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var nameBox: EditText
    private val perms = arrayOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.RECEIVE_SMS
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(t: String) = TextView(this).apply {
        text = t
        textSize = 16f
        setTextColor(Color.parseColor("#CBD5E1"))
        setPadding(0, dp(24), 0, dp(8))
    }

    private fun button(t: String, color: String, onClick: () -> Unit) = Button(this).apply {
        text = t
        textSize = 17f
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply {
            setColor(Color.parseColor(color))
            cornerRadius = dp(16).toFloat()
        }
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(56)
        ).apply { topMargin = dp(14) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0F172A")
        val p = Voices.prefs(this)

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(48), dp(24), dp(32))
        }

        col.addView(TextView(this).apply {
            text = "🚗 مساعد القيادة"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        col.addView(TextView(this).apply {
            text = "ينطق اسم المتصل أو المرسل بصوت عالي وأنت تسوق، بدون إنترنت"
            textSize = 15f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, dp(8), 0, 0)
        })

        col.addView(label("بماذا تحب أن أناديك؟"))
        nameBox = EditText(this).apply {
            hint = "مثال: أبو أحمد"
            setText(p.getString("name", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 18f
            inputType = InputType.TYPE_CLASS_TEXT
            isSingleLine = true
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E293B"))
                cornerRadius = dp(14).toFloat()
            }
        }
        col.addView(nameBox)

        col.addView(label("قوة الصوت"))
        col.addView(SeekBar(this).apply {
            max = 100
            progress = p.getInt("vol", 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, v: Int, fromUser: Boolean) {
                    if (fromUser) p.edit().putInt("vol", v).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        col.addView(button("حفظ وتحديث الأصوات", "#16A34A") { save() })
        col.addView(button("🔊 تجربة الصوت", "#334155") {
            Voices.play(this, File(Voices.dir(this), "generic_call.mp3"))
        })

        status = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.parseColor("#E2E8F0"))
            setPadding(0, dp(24), 0, 0)
            text = "اكتب اسمك، وصّل الإنترنت، واضغط حفظ. بعدها يشتغل بدون نت."
        }
        col.addView(status)

        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0F172A"))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            addView(col)
        })

        requestPermissions(perms, 1)
    }

    private fun save() {
        Voices.prefs(this).edit()
            .putString("name", nameBox.text.toString().trim())
            .apply()
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(perms, 1)
        }
        Thread { generate() }.start()
    }

    private fun say(s: String) = runOnUiThread { status.text = s }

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
        say("تم ✅\nالأسماء: ${contacts.size}\nالفاشل: $failed\n(إذا في فاشل، اضغط الزر مرة ثانية)")
    }
}
