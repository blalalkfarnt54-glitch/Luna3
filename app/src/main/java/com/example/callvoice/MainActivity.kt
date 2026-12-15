package com.example.callvoice

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.ContactsContract
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {

    private lateinit var status: TextView
    private val perms = arrayOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.RECEIVE_SMS
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 120, 48, 48)
        }
        val btn = Button(this).apply {
            text = "تحديث الأصوات"
            setOnClickListener { start() }
        }
        status = TextView(this).apply {
            textSize = 18f
            text = "1) اسمح بالأذونات\n2) وصّل الإنترنت واضغط الزر\n3) بعدها يشتغل بدون نت"
        }
        layout.addView(btn)
        layout.addView(status)
        setContentView(layout)
        requestPermissions(perms, 1)
    }

    private fun start() {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(perms, 1)
            return
        }
        Thread { generate() }.start()
    }

    private fun say(s: String) = runOnUiThread { status.text = s }

    private fun generate() {
        val dir = Voices.dir(this)

        // الأصوات الاحتياطية
        if (!File(dir, "generic_call.mp3").exists()) Voices.download("اتصال وارد", File(dir, "generic_call.mp3"))
        if (!File(dir, "generic_sms.mp3").exists()) Voices.download("رسالة جديدة", File(dir, "generic_sms.mp3"))

        // قراءة جهات الاتصال
        val contacts = LinkedHashMap<String, String>()
        contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ), null, null, null
        )?.use {
            while (it.moveToNext()) {
                val name = it.getString(0) ?: continue
                val key = Voices.key(it.getString(1) ?: continue)
                if (key.length >= 7) contacts[key] = name
            }
        }

        var done = 0
        var failed = 0
        for ((key, name) in contacts) {
            val call = File(dir, "call_$key.mp3")
            val sms = File(dir, "sms_$key.mp3")
            if (!call.exists() && !Voices.download("$name يتصل بك", call)) failed++
            if (!sms.exists() && !Voices.download("رسالة من $name", sms)) failed++
            done++
            say("جاري التجهيز: $done من ${contacts.size}")
        }
        say("تم ✅\nالأسماء: ${contacts.size}\nالفاشل: $failed\n(إذا في فاشل، اضغط الزر مرة ثانية)")
    }
}
