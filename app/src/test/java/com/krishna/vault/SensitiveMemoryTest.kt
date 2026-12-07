package com.krishna.vault

import com.krishna.vault.core.security.MasterPasswordKdf
import com.krishna.vault.core.security.SensitiveData.clear
import com.krishna.vault.core.security.SensitiveData.useCleared
import com.krishna.vault.core.security.TotpAlgorithm
import com.krishna.vault.core.security.TotpBackup
import com.krishna.vault.core.security.TotpBackupException
import com.krishna.vault.data.model.TotpAccount
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the in-memory secret handling (SensitiveData, the
 * CharArray overloads of MasterPasswordKdf / TotpBackup). Pure JVM —
 * no Android framework needed, so these run with
 * `./gradlew :app:testDebugUnitTest`.
 *
 * What these tests prove: the CharArray paths produce byte-identical
 * results to the String paths (so old vaults still unlock and old
 * backups still import), and the arrays are actually zeroed after
 * use. What they cannot prove: that no other copy of a secret lingers
 * elsewhere in the heap — that is a code-review claim, documented in
 * `core/security/SensitiveData.kt`, not a test assertion.
 */
class SensitiveMemoryTest {
    private val salt = byteArrayOf(
        0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08,
        0x09, 0x0a, 0x0b, 0x0c, 0x0d, 0x0e, 0x0f, 0x10,
    )

    @Test fun `useCleared zeroes the array after the block runs`() {
        val chars = "hunter2".toCharArray()
        val result = chars.useCleared { it.concatToString() }
        assertEquals("hunter2", result)
        assertArrayEquals(CharArray(chars.size) { '\u0000' }, chars)
    }

    @Test fun `useCleared zeroes the array even when the block throws`() {
        val chars = "hunter2".toCharArray()
        assertThrows(IllegalStateException::class.java) {
            chars.useCleared { throw IllegalStateException("boom") }
        }
        assertArrayEquals(CharArray(chars.size) { '\u0000' }, chars)
    }

    @Test fun `clear overwrites CharArray and ByteArray contents`() {
        val chars = "secret".toCharArray().also { it.clear() }
        assertArrayEquals(CharArray(6) { '\u0000' }, chars)
        val bytes = byteArrayOf(1, 2, 3).also { it.clear() }
        assertArrayEquals(byteArrayOf(0, 0, 0), bytes)
    }

    @Test fun `CharArray hash matches the String hash for the same input`() {
        val fromChars = "hunter2".toCharArray()
            .useCleared { MasterPasswordKdf.hash(it, salt, iterations = 1_000) }
        val fromString = MasterPasswordKdf.hash("hunter2", salt, iterations = 1_000)
        assertEquals(fromString, fromChars)
    }

    @Test fun `CharArray verify accepts the right password and rejects the wrong one`() {
        val stored = MasterPasswordKdf.hash("correct horse battery staple", salt, iterations = 1_000)
        assertTrue(MasterPasswordKdf.verify("correct horse battery staple".toCharArray(), stored))
        assertFalse(MasterPasswordKdf.verify("correct horse battery stapel".toCharArray(), stored))
        assertFalse(MasterPasswordKdf.verify(CharArray(0), stored))
    }

    @Test fun `CharArray legacy hash is byte-identical to the String legacy hash`() {
        // This is the property the pre-2026-12-05 vault upgrade depends
        // on: a legacy vault must verify through the CharArray path
        // exactly as it did through the String path.
        val fromChars = "hunter2".toCharArray()
            .useCleared { MasterPasswordKdf.legacyHash(it, salt) }
        assertEquals(MasterPasswordKdf.legacyHash("hunter2", salt), fromChars)
        // ... including non-ASCII passwords, where a wrong UTF-8
        // encoding would silently change the hash.
        val unicodeChars = "pässwörd🔑".toCharArray()
            .useCleared { MasterPasswordKdf.legacyHash(it, salt) }
        assertEquals(MasterPasswordKdf.legacyHash("pässwörd🔑", salt), unicodeChars)
    }

    @Test fun `CharArray deriveKey matches the String deriveKey`() {
        val fromChars = "hunter2".toCharArray()
            .useCleared { MasterPasswordKdf.deriveKey(it, salt, 1_000) }
        val fromString = MasterPasswordKdf.deriveKey("hunter2", salt, 1_000)
        assertArrayEquals(fromString, fromChars)
    }

    @Test fun `CharArray backup export imports through the String path and back`() {
        val accounts = listOf(
            TotpAccount(
                issuer = "GitHub", accountName = "krishna@example.com",
                secret = "JBSWY3DPEHPK3PXP", algorithm = TotpAlgorithm.SHA1,
                digits = 6, period = 30, createdAt = 1_700_000_000_000,
            ),
        )
        // Export with CharArray, import with String.
        val backup = "backup-passphrase".toCharArray().useCleared {
            TotpBackup.export(accounts, it, iterations = 1_000)
        }
        val restored = TotpBackup.import(backup, "backup-passphrase")
        assertEquals(1, restored.size)
        assertEquals("JBSWY3DPEHPK3PXP", restored[0].secret)

        // Export with String, import with CharArray.
        val backup2 = TotpBackup.export(accounts, "backup-passphrase", iterations = 1_000)
        val restored2 = "backup-passphrase".toCharArray().useCleared {
            TotpBackup.import(backup2, it)
        }
        assertEquals(1, restored2.size)
        assertEquals("GitHub", restored2[0].issuer)
    }

    @Test fun `CharArray backup import rejects the wrong passphrase`() {
        val accounts = listOf(
            TotpAccount(
                issuer = "GitHub", accountName = "krishna@example.com",
                secret = "JBSWY3DPEHPK3PXP", algorithm = TotpAlgorithm.SHA1,
                digits = 6, period = 30, createdAt = 1_700_000_000_000,
            ),
        )
        val backup = TotpBackup.export(accounts, "backup-passphrase", iterations = 1_000)
        assertThrows(TotpBackupException::class.java) {
            "wrong-passphrase".toCharArray().useCleared { TotpBackup.import(backup, it) }
        }
    }
}
