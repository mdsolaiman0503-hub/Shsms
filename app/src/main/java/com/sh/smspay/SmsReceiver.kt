package com.sh.smspay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
            val grouped = mutableMapOf<String, StringBuilder>()
            for (sms in messages) {
                val addr = sms.originatingAddress ?: ""
                grouped.getOrPut(addr) { StringBuilder() }.append(sms.messageBody ?: "")
            }
            for ((sender, bodyBuilder) in grouped) {
                WebhookSender.processAndSend(context.applicationContext, sender, bodyBuilder.toString())
            }
        }
    }
}
