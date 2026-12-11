package com.sh.smspay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class SmsMonitorService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val pollTask = object : Runnable {
        override fun run() {
            scanRecentInbox()
            handler.postDelayed(this, 15000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        startInForeground()
        handler.post(pollTask)
    }

    private fun startInForeground() {
        val channelId = "sh_sms_pay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, "SH SMS AutoPay", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
        val notif: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("SH SMS AutoPay Active")
            .setContentText("শুধুমাত্র bKash ও NAGAD পেমেন্ট মেসেজ মনিটর হচ্ছে")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(101, notif)
    }

    fun scanRecentInbox() {
        try {
            val tenMinsAgo = System.currentTimeMillis() - 600_000L
            val cursor = contentResolver.query(
                Uri.parse("content://sms/inbox"),
                arrayOf("address", "body", "date"),
                "date > ?",
                arrayOf(tenMinsAgo.toString()),
                "date DESC"
            )
            cursor?.use {
                while (it.moveToNext()) {
                    val addr = it.getString(0) ?: ""
                    val body = it.getString(1) ?: ""
                    WebhookSender.processAndSend(applicationContext, addr, body)
                }
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(pollTask)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
