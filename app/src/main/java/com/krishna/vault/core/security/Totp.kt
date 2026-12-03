package com.krishna.vault.core.security

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

enum class TotpAlgorithm(val hmacName: String) { SHA1("HmacSHA1"), SHA256("HmacSHA256"), SHA512("HmacSHA512") }

/**
 * RFC 6238 TOTP (time-based one-time passwords), plus Base32 decoding
 * and otpauth:// URI parsing. Pure Kotlin — no Android APIs — so it is
 * fully unit-testable (see TotpTest, which uses the RFC 6238 vectors).
 *
 * Secrets are stored only inside the SQLCipher-encrypted Room database
 * (see data/local). They are never logged and never leave the device.
 */
object Base32 {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    fun decode(input: String): ByteArray {
        val clean = input.trim().replace("=", "").replace(" ", "").uppercase()
        require(clean.isNotEmpty()) { "Empty Base32 secret" }
        require(clean.all { it in ALPHABET }) { "Invalid Base32 character in secret" }
        val out = mutableListOf<Byte>()
        var buffer = 0; var bitsLeft = 0
        for (c in clean) {
            buffer = (buffer shl 5) or ALPHABET.indexOf(c)
            bitsLeft += 5
            if (bitsLeft >= 8) { out += (buffer shr (bitsLeft - 8)).toByte(); bitsLeft -= 8 }
        }
        return out.toByteArray()
    }
}

object Totp {
    /** Generate the code for [timeMillis] (defaults to now). */
    fun generate(
        secretBase32: String,
        timeMillis: Long = System.currentTimeMillis(),
        algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
        digits: Int = 6,
        periodSeconds: Long = 30,
    ): String {
        require(digits in 6..8) { "TOTP digits must be 6 or 8" }
        require(periodSeconds > 0) { "TOTP period must be positive" }
        val key = Base32.decode(secretBase32)
        val counter = (timeMillis / 1000) / periodSeconds
        val data = ByteArray(8)
        for (i in 7 downTo 0) { data[i] = (counter shr ((7 - i) * 8)).toByte() }
        val mac = Mac.getInstance(algorithm.hmacName)
        mac.init(SecretKeySpec(key, algorithm.hmacName))
        val hash = mac.doFinal(data)
        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val otp = binary % 10.0.pow(digits).toInt()
        return otp.toString().padStart(digits, '0')
    }

    /** Seconds left in the current period — drives the countdown UI. */
    fun secondsRemaining(timeMillis: Long = System.currentTimeMillis(), periodSeconds: Long = 30): Long {
        val elapsed = (timeMillis / 1000) % periodSeconds
        return periodSeconds - elapsed
    }

    /** Display a 6-digit code as "123 456" (Google Authenticator style). */
    fun format(code: String): String =
        if (code.length == 6) "${code.substring(0, 3)} ${code.substring(3)}" else code
}

data class OtpAuth(
    val issuer: String,
    val account: String,
    val secret: String,
    val algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
    val digits: Int = 6,
    val period: Long = 30,
)

/** Parse `otpauth://totp/Issuer:account?secret=...&issuer=...&algorithm=...&digits=...&period=...` */
object OtpAuthParser {
    fun parse(uri: String): OtpAuth? {
        val trimmed = uri.trim()
        if (!trimmed.startsWith("otpauth://totp/", ignoreCase = true)) return null
        val rest = trimmed.removePrefix("otpauth://totp/").let {
            // removePrefix is case-sensitive; handle the common lowercase form above.
            if (trimmed.startsWith("otpauth://totp/")) trimmed.substring("otpauth://totp/".length) else it
        }
        val (label, query) = rest.split("?", limit = 2).let { it[0] to it.getOrNull(1).orEmpty() }
        val params = query.split("&").mapNotNull {
            val kv = it.split("=", limit = 2)
            if (kv.size == 2) java.net.URLDecoder.decode(kv[0], "UTF-8") to
                java.net.URLDecoder.decode(kv[1], "UTF-8") else null
        }.toMap()
        val secret = params["secret"]?.takeIf { it.isNotBlank() } ?: return null
        val decodedLabel = java.net.URLDecoder.decode(label, "UTF-8")
        val (labelIssuer, labelAccount) = if (":" in decodedLabel) {
            decodedLabel.substringBefore(":") to decodedLabel.substringAfter(":")
        } else "" to decodedLabel
        val issuer = params["issuer"] ?: labelIssuer
        val algorithm = when (params["algorithm"]?.uppercase()) {
            "SHA256" -> TotpAlgorithm.SHA256
            "SHA512" -> TotpAlgorithm.SHA512
            else -> TotpAlgorithm.SHA1
        }
        val digits = params["digits"]?.toIntOrNull()?.takeIf { it in 6..8 } ?: 6
        val period = params["period"]?.toLongOrNull()?.takeIf { it > 0 } ?: 30
        return OtpAuth(issuer = issuer, account = labelAccount, secret = secret,
            algorithm = algorithm, digits = digits, period = period)
    }
}
