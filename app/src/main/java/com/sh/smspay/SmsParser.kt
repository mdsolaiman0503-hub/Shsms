package com.sh.smspay

import java.util.Locale
import java.util.regex.Pattern

data class ParsedSms(
    val method: String,
    val trxId: String,
    val amount: Double
)

object SmsParser {
    // শুধুমাত্র অফিশিয়াল "bKash" অথবা "NAGAD" সেন্ডার আইডি অনুমোদিত
    // 017, 016, 015, 014, 013, 018, 019, +880 বা যেকোনো ডিজিট থাকলে সরাসরি ব্লক
    private fun getVerifiedBrand(sender: String): String? {
        val s = sender.trim().lowercase(Locale.ROOT)
        if (s.isEmpty()) return null
        if (s.any { it.isDigit() }) return null
        return when (s) {
            "bkash" -> "bKash"
            "nagad" -> "Nagad"
            else -> null
        }
    }

    fun parse(sender: String, body: String): ParsedSms? {
        val brand = getVerifiedBrand(sender) ?: return null
        val bLow = body.trim().lowercase(Locale.ROOT)

        // টাকা পাঠানো, ক্যাশ-আউট বা পেমেন্ট করার মেসেজ বাদ দেওয়া
        val outgoing = listOf(
            "you have sent",
            "cash out",
            "cash-out",
            "payment of tk",
            "send money to",
            "paid tk",
            "purchase"
        )
        if (outgoing.any { bLow.contains(it) }) return null

        // ১. শুধুমাত্র bKash থেকে আসা টাকা রিসিভ মেসেজ
        if (brand == "bKash") {
            if (bLow.contains("received tk") || bLow.contains("cash in tk")) {
                val amtM = Pattern.compile(
                    "(?:received|cash in)\\s+tk\\s+([0-9,]+(?:\\.[0-9]+)?)",
                    Pattern.CASE_INSENSITIVE
                ).matcher(body)
                val trxM = Pattern.compile(
                    "trxid\\s+([A-Z0-9]{8,14})",
                    Pattern.CASE_INSENSITIVE
                ).matcher(body)
                if (amtM.find() && trxM.find()) {
                    val amt = amtM.group(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                    val trx = trxM.group(1)?.uppercase(Locale.ROOT) ?: ""
                    if (amt > 0 && trx.isNotEmpty()) return ParsedSms("bKash", trx, amt)
                }
            }
        }

        // ২. শুধুমাত্র NAGAD থেকে আসা টাকা রিসিভ মেসেজ
        if (brand == "Nagad") {
            if (bLow.contains("money received") || bLow.contains("cash-in received") || bLow.contains("cash in received")) {
                val amtM = Pattern.compile(
                    "amount:\\s*tk\\s*([0-9,]+(?:\\.[0-9]+)?)",
                    Pattern.CASE_INSENSITIVE
                ).matcher(body)
                val trxM = Pattern.compile(
                    "txnid:\\s*([A-Z0-9]{6,16})",
                    Pattern.CASE_INSENSITIVE
                ).matcher(body)
                if (amtM.find() && trxM.find()) {
                    val amt = amtM.group(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                    val trx = trxM.group(1)?.uppercase(Locale.ROOT) ?: ""
                    if (amt > 0 && trx.isNotEmpty()) return ParsedSms("Nagad", trx, amt)
                }
            }
        }

        return null
    }
}
