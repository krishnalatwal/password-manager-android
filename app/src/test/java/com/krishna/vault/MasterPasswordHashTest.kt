package com.krishna.vault

import com.krishna.vault.core.security.MasterPasswordKdf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the PBKDF2-HMAC-SHA256 master-password hash
 * (MasterPasswordKdf). Pure JVM — no Android framework needed, so these
 * run with `./gradlew :app:testDebugUnitTest`.
 *
 * PBKDF2 itself is the platform JCA provider, so these tests check our
 * wiring (format, salt/iteration handling, constant-time verify) rather
 * than re-proving the algorithm: hash -> verify round-trips, wrong
 * passwords fail, and malformed stored hashes fail closed.
 */
class MasterPasswordHashTest {
    private val salt = byteArrayOf(
        0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08,
        0x09, 0x0a, 0x0b, 0x0c, 0x0d, 0x0e, 0x0f, 0x10,
    )
    private val otherSalt = byteArrayOf(
        0x10, 0x0f, 0x0e, 0x0d, 0x0c, 0x0b, 0x0a, 0x09,
        0x08, 0x07, 0x06, 0x05, 0x04, 0x03, 0x02, 0x01,
    )

    @Test fun `hash uses the self-describing pbkdf2-sha256 format`() {
        val stored = MasterPasswordKdf.hash("correct horse battery staple", salt, iterations = 1_000)
        val parts = stored.split("$")
        assertEquals(4, parts.size)
        assertEquals("pbkdf2-sha256", parts[0])
        assertEquals("1000", parts[1])
        assertEquals(32, parts[2].length) // 16-byte salt as hex
        assertEquals(64, parts[3].length) // 256-bit key as hex
    }

    @Test fun `hash is deterministic for the same password and salt`() {
        val a = MasterPasswordKdf.hash("hunter2", salt, iterations = 1_000)
        val b = MasterPasswordKdf.hash("hunter2", salt, iterations = 1_000)
        assertEquals(a, b)
    }

    @Test fun `different salts and passwords give different hashes`() {
        val base = MasterPasswordKdf.hash("hunter2", salt, iterations = 1_000)
        assertNotEquals(base, MasterPasswordKdf.hash("hunter2", otherSalt, iterations = 1_000))
        assertNotEquals(base, MasterPasswordKdf.hash("hunter3", salt, iterations = 1_000))
        assertNotEquals(base, MasterPasswordKdf.hash("hunter2", salt, iterations = 2_000))
    }

    @Test fun `verify accepts the right password and rejects the wrong one`() {
        val stored = MasterPasswordKdf.hash("correct horse battery staple", salt, iterations = 1_000)
        assertTrue(MasterPasswordKdf.verify("correct horse battery staple", stored))
        assertFalse(MasterPasswordKdf.verify("correct horse battery stapel", stored))
        assertFalse(MasterPasswordKdf.verify("", stored))
        assertFalse(MasterPasswordKdf.verify("correct horse battery staple ", stored))
    }

    @Test fun `verify honours the iteration count stored in the hash`() {
        val stored = MasterPasswordKdf.hash("hunter2", salt, iterations = 5_000)
        assertTrue(MasterPasswordKdf.verify("hunter2", stored))
        assertFalse(MasterPasswordKdf.verify("hunter2", stored.replace("5000", "1000")))
    }

    @Test fun `malformed stored hashes fail closed instead of crashing`() {
        val good = MasterPasswordKdf.hash("hunter2", salt, iterations = 1_000)
        assertFalse(MasterPasswordKdf.verify("hunter2", ""))
        assertFalse(MasterPasswordKdf.verify("hunter2", "not-a-hash"))
        assertFalse(MasterPasswordKdf.verify("hunter2", good.replace("pbkdf2-sha256", "argon2id")))
        assertFalse(MasterPasswordKdf.verify("hunter2", good.replace("1000", "abc")))
        assertFalse(MasterPasswordKdf.verify("hunter2", good.dropLast(1))) // odd-length hash hex
        assertFalse(MasterPasswordKdf.verify("hunter2", good.replaceRange(20, 22, "zz"))) // bad hex
    }

    @Test fun `legacy single SHA-256 hash is distinct and does not verify as PBKDF2`() {
        val legacy = MasterPasswordKdf.legacyHash("hunter2", salt)
        assertEquals(64, legacy.length) // bare 64-hex-char hash, no format prefix
        assertFalse(MasterPasswordKdf.verify("hunter2", legacy))
        assertNotEquals(legacy, MasterPasswordKdf.hash("hunter2", salt, iterations = 1_000))
    }

    @Test fun `default 600k-iteration hash round-trips`() {
        // The real production parameters, once — ~0.5-1s on a dev machine.
        val stored = MasterPasswordKdf.hash("correct horse battery staple", salt)
        assertTrue(stored.startsWith("pbkdf2-sha256\$600000\$"))
        assertTrue(MasterPasswordKdf.verify("correct horse battery staple", stored))
        assertFalse(MasterPasswordKdf.verify("wrong password", stored))
    }
}
