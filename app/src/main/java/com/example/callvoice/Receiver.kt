package com.example.callvoice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.TelephonyManager
import java.io.File

class Receiver : BroadcastReceiver() {

    override fun onReceive(c: Context, i: Intent) {
        when (i.action) {
            TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                if (i.getStringExtra(TelephonyManager.EXTRA_STATE) != TelephonyManager.EXTRA_STATE_RINGING) {
                    ringing = false
                    return
                }
                ringing = true
                val n = i.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: return
                val now = System.currentTimeMillis()
                if (n == last && now - lastTime < 8000) return
                last = n
                lastTime = now
                announce(c, "call", n)
            }
            Telephony.Sms.Intents.SMS_RECEIVED_ACTION -> {
                val n = Telephony.Sms.Intents.getMessagesFromIntent(i)
                    .firstOrNull()?.originatingAddress ?: return
                announce(c, "sms", n)
            }
        }
    }

    private fun announce(c: Context, type: String, number: String) {
        val d = Voices.dir(c)
        val f = File(d, "${type}_${Voices.key(number)}.mp3")
        val custom = File(d, "custom_call.m4a")
        val file = when {
            f.exists() -> f
            type == "call" && custom.exists() -> custom
            else -> File(d, "generic_$type.mp3")
        }
        if (type == "call") Voices.play(c, file, 3) { ringing } else Voices.play(c, file)
    }

    companion object {
        var last = ""
        var lastTime = 0L
        @Volatile var ringing = false
    }
}
