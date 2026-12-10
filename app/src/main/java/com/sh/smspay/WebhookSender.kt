package com.sh.smspay

import android.content.Context
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WebhookSender {
    private const val PREF_NAME = "sh_sms_pay_prefs"

    fun getUrl(ctx: Context): String =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString("webhook_url", "http://127.0.0.1:8080/api/sms-deposit") ?: ""

    fun getSecret(ctx: Context): String =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString("secret_key", "SH_SMS_2026") ?: ""

    fun saveConfig(ctx: Context, url: String, secret: String) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("webhook_url", url.trim())
            .putString("secret_key", secret.trim())
            .apply()
    }

    fun isSynced(ctx: Context, trxId: String): Boolean {
        val set = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getStringSet("synced_trx", emptySet()) ?: emptySet()
        return set.contains(trxId)
    }

    private fun markSynced(ctx: Context, trxId: String) {
        val prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val set = (prefs.getStringSet("synced_trx", emptySet()) ?: emptySet()).toMutableSet()
        set.add(trxId)
        if (set.size > 300) set.remove(set.first())
        prefs.edit().putStringSet("synced_trx", set).apply()
    }

    fun appendLog(ctx: Context, msg: String) {
        val prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val time = SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(Date())
        val prev = prefs.getString("logs", "") ?: ""
        val updated = "[$time] $msg\n$prev".take(3500)
        prefs.edit().putString("logs", updated).apply()
    }

    fun getLogs(ctx: Context): String =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString("logs", "এখনো কোনো bKash/Nagad পেমেন্ট সিঙ্ক হয়নি।") ?: ""

    fun processAndSend(ctx: Context, sender: String, body: String) {
        val parsed = SmsParser.parse(sender, body) ?: return
        if (isSynced(ctx, parsed.trxId)) return

        Thread {
            try {
                val targetUrl = getUrl(ctx)
                val secret = getSecret(ctx)
                val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10000
                    readTimeout = 10000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                val json = JSONObject().apply {
                    put("secret", secret)
                    put("sender", sender)
                    put("method", parsed.method)
                    put("trx_id", parsed.trxId)
                    put("amount", parsed.amount)
                    put("message", body)
                }
                OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(json.toString()) }
                val code = conn.responseCode
                if (code in 200..299) {
                    markSynced(ctx, parsed.trxId)
                    appendLog(ctx, "✅ ${parsed.method} | ${parsed.amount} BDT | ${parsed.trxId}")
                } else {
                    appendLog(ctx, "❌ HTTP $code (${parsed.trxId})")
                }
                conn.disconnect()
            } catch (e: Exception) {
                appendLog(ctx, "⚠️ Error: ${e.message}")
            }
        }.start()
    }
}
