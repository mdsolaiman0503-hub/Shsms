package com.sh.smspay

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(45, 45, 45, 45)
            setBackgroundColor(Color.parseColor("#0F172A"))
        }

        val title = TextView(this).apply {
            text = "⚡ SH SMS AutoPay Gateway"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
        }

        val sub = TextView(this).apply {
            text = "🔒 Strict Mode: শুধুমাত্র অফিশিয়াল bKash ও NAGAD মেসেজ রিড হবে (কোনো ফোন নাম্বার নয়)"
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 8, 0, 28)
        }

        val lblUrl = TextView(this).apply {
            text = "Bot API Endpoint URL:"
            setTextColor(Color.WHITE)
        }

        val urlInput = EditText(this).apply {
            hint = "http://127.0.0.1:8080/api/sms-deposit"
            setText(WebhookSender.getUrl(this@MainActivity))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        val lblSec = TextView(this).apply {
            text = "SMS Secret Key:"
            setTextColor(Color.WHITE)
            setPadding(0, 16, 0, 0)
        }

        val secretInput = EditText(this).apply {
            hint = "SH_SMS_2026"
            setText(WebhookSender.getSecret(this@MainActivity))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        val logView = TextView(this).apply {
            text = WebhookSender.getLogs(this@MainActivity)
            textSize = 13f
            setTextColor(Color.parseColor("#A7F3D0"))
            setPadding(0, 28, 0, 28)
        }

        val saveBtn = Button(this).apply {
            text = "💾 সেভ ও সার্ভিস চালু করুন"
            setBackgroundColor(Color.parseColor("#10B981"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                WebhookSender.saveConfig(this@MainActivity, urlInput.text.toString(), secretInput.text.toString())
                requestNeededPermissions()
                val svc = Intent(this@MainActivity, SmsMonitorService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)
                Toast.makeText(this@MainActivity, "✅ অটো SMS সার্ভিস চালু হয়েছে!", Toast.LENGTH_SHORT).show()
                logView.text = WebhookSender.getLogs(this@MainActivity)
            }
        }

        val refreshBtn = Button(this).apply {
            text = "🔄 লগ রিফ্রেশ করুন"
            setBackgroundColor(Color.parseColor("#3B82F6"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                logView.text = WebhookSender.getLogs(this@MainActivity)
            }
        }

        root.addView(title)
        root.addView(sub)
        root.addView(lblUrl)
        root.addView(urlInput)
        root.addView(lblSec)
        root.addView(secretInput)
        root.addView(saveBtn)
        root.addView(refreshBtn)
        root.addView(logView)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }
        setContentView(scroll)
        requestNeededPermissions()
    }

    private fun requestNeededPermissions() {
        val perms = mutableListOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = perms.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 100)
        }
    }
}
