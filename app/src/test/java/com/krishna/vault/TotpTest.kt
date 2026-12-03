package com.krishna.vault

import com.krishna.vault.core.security.Base32
import com.krishna.vault.core.security.OtpAuthParser
import com.krishna.vault.core.security.Totp
import com.krishna.vault.core.security.TotpAlgorithm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TOTP tests using the RFC 6238 test vectors (Appendix B).
 * These are known-good values — if any of these fail, the TOTP
 * implementation is wrong and codes will not match Google/GitHub.
 * Times are seconds since epoch; the test passes them as millis.
 */
class TotpTest {
    // RFC 6238 secrets, as Base32 (the ASCII secrets encoded).
    private val sha1Secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ" // "12345678901234567890"
    private val sha256Secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQGEZA" // "12345678901234567890123456789012"
    private val sha512Secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQGEZDGNA=" // 64-char secret "1234567890123456789012345678901234567890123456789012345678901234" — the old value decoded to only 62 bytes (missing the final "34")

    @Test fun `RFC6238 SHA1 vectors, 8 digits`() {
        val cases = mapOf(
            59L to "94287082", 1_111_111_109L to "07081804",
            1_111_111_111L to "14050471", 1_234_567_890L to "89005924",
            2_000_000_000L to "69279037", 20_000_000_000L to "65353130",
        )
        for ((t, expected) in cases) {
            assertEquals("t=$t", expected,
                Totp.generate(sha1Secret, t * 1000, TotpAlgorithm.SHA1, 8, 30))
        }
    }

    @Test fun `RFC6238 SHA256 vectors, 8 digits`() {
        val cases = mapOf(
            59L to "46119246", 1_111_111_109L to "68084774",
            1_111_111_111L to "67062674", 1_234_567_890L to "91819424",
            2_000_000_000L to "90698825",
        )
        for ((t, expected) in cases) {
            assertEquals("t=$t", expected,
                Totp.generate(sha256Secret, t * 1000, TotpAlgorithm.SHA256, 8, 30))
        }
    }

    @Test fun `RFC6238 SHA512 vectors, 8 digits`() {
        val cases = mapOf(
            59L to "90693936", 1_111_111_109L to "25091201",
            1_111_111_111L to "99943326", 1_234_567_890L to "93441116",
            2_000_000_000L to "38618901",
        )
        for ((t, expected) in cases) {
            assertEquals("t=$t", expected,
                Totp.generate(sha512Secret, t * 1000, TotpAlgorithm.SHA512, 8, 30))
        }
    }

    @Test fun `default 6-digit code is the last 6 digits of the 8-digit code`() {
        // At t=59, SHA1 8-digit code is 94287082, so the 6-digit code is 287082.
        assertEquals("287082", Totp.generate(sha1Secret, 59_000, TotpAlgorithm.SHA1, 6, 30))
    }

    @Test fun `codes change when the 30s window rolls over`() {
        val a = Totp.generate(sha1Secret, 59_000)
        val b = Totp.generate(sha1Secret, 60_000)
        // 59s is in window 1, 60s is in window 2 — codes must differ.
        assertTrue(a != b)
        assertEquals(29, Totp.secondsRemaining(31_000, 30))
        assertEquals(30, Totp.secondsRemaining(30_000, 30))
    }

    @Test fun `format groups a 6-digit code as 123 456`() {
        assertEquals("287 082", Totp.format("287082"))
        assertEquals("12345678", Totp.format("12345678"))
    }

    @Test fun `Base32 decodes the standard demo secret`() {
        val decoded = Base32.decode("JBSWY3DPEHPK3PXP")
        // "JBSWY3DPEHPK3PXP" is 16 Base32 chars = 10 bytes: "Hello!" followed
        // by 0xDE 0xAD 0xBE 0xEF — so the whole byte array is NOT the string
        // "Hello!" (the old assertion failed). Check the prefix instead.
        assertEquals(10, decoded.size)
        assertEquals("Hello!", String(decoded.copyOfRange(0, 6), Charsets.UTF_8))
    }

    @Test fun `otpauth URI parses issuer, account, algorithm, digits and period`() {
        val parsed = OtpAuthParser.parse(
            "otpauth://totp/GitHub:krishna@example.com?secret=JBSWY3DPEHPK3PXP&issuer=GitHub&algorithm=SHA1&digits=6&period=30"
        )!!
        assertEquals("GitHub", parsed.issuer)
        assertEquals("krishna@example.com", parsed.account)
        assertEquals("JBSWY3DPEHPK3PXP", parsed.secret)
        assertEquals(TotpAlgorithm.SHA1, parsed.algorithm)
        assertEquals(6, parsed.digits)
        assertEquals(30, parsed.period)
    }

    @Test fun `otpauth URI without issuer falls back to the label`() {
        val parsed = OtpAuthParser.parse(
            "otpauth://totp/Example:alice@example.com?secret=JBSWY3DPEHPK3PXP"
        )!!
        assertEquals("Example", parsed.issuer)
        assertEquals("alice@example.com", parsed.account)
    }

    @Test fun `non-otpauth URIs and missing secrets are rejected`() {
        assertNull(OtpAuthParser.parse("https://example.com"))
        assertNull(OtpAuthParser.parse("otpauth://totp/GitHub:alice?issuer=GitHub"))
        assertNull(OtpAuthParser.parse(""))
    }
}
