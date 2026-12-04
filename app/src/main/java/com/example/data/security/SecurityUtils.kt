package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object SecurityUtils {
    private val UPI_REGEX = Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z]{2,32}$")
    private val PHONE_REGEX = Regex("^[6-9][0-9]{9}$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val BANK_ACCOUNT_REGEX = Regex("^[0-9]{9,18}$")

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(nowMillis))
    }

    fun currentMonthKey(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Date(nowMillis))
    }

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    fun isValidPhone(phone: String): Boolean = PHONE_REGEX.matches(phone.trim())

    fun isValidUpiId(upiId: String): Boolean = UPI_REGEX.matches(upiId.trim())

    fun isValidIfsc(ifsc: String): Boolean = IFSC_REGEX.matches(ifsc.trim().uppercase(Locale.US))

    fun isValidBankAccount(accountNumber: String): Boolean = BANK_ACCOUNT_REGEX.matches(accountNumber.trim())

    fun maskAccountNumber(accountNumber: String): String {
        val clean = accountNumber.trim()
        if (clean.length <= 4) return "****"
        return "XXXX-" + clean.takeLast(4)
    }

    fun maskPhone(phone: String): String {
        val clean = phone.trim()
        if (clean.length < 4) return "****"
        return "******" + clean.takeLast(4)
    }

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashSaltedSecret(secret: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$saltHex:$secret".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var result = 0
        for (i in a.indices) {
            result = result or (a[i].code xor b[i].code)
        }
        return result == 0
    }

    fun generateOtpChallenge(): Pair<String, String> {
        val code = (100000 + SecureRandom().nextInt(900000)).toString()
        val salt = generateSaltHex()
        val hash = hashSaltedSecret(code, salt)
        return code to "$salt:$hash"
    }

    fun verifyOtpHash(enteredCode: String, storedSaltAndHash: String): Boolean {
        val parts = storedSaltAndHash.split(":")
        if (parts.size != 2) return false
        val computed = hashSaltedSecret(enteredCode.trim(), parts[0])
        return constantTimeEquals(computed, parts[1])
    }

    fun newSessionReferenceKey(prefix: String): String {
        return "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    }

    /**
     * Validates that a game session meets minimum human duration & plausible scoring
     * before issuing coins. Flags suspiciously fast or impossible claims.
     */
    fun validateGameplayTelemetry(
        durationMillis: Long,
        score: Int,
        minDurationMillis: Long = 4_000L,
        maxPointsPerSecond: Double = 6.0
    ): Pair<Boolean, String> {
        if (durationMillis < minDurationMillis) {
            return false to "Session too short (${durationMillis}ms). Play legitimately to earn rewards."
        }
        val seconds = (durationMillis / 1000.0).coerceAtLeast(1.0)
        if (score / seconds > maxPointsPerSecond) {
            return false to "Abnormal score rate detected (${score} pts in ${seconds.toInt()}s)."
        }
        return true to "Verified"
    }
}
