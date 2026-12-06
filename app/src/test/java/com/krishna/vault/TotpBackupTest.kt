package com.krishna.vault

import com.krishna.vault.core.security.MasterPasswordKdf
import com.krishna.vault.core.security.TotpAlgorithm
import com.krishna.vault.core.security.TotpBackup
import com.krishna.vault.core.security.TotpBackupException
import com.krishna.vault.data.model.TotpAccount
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the encrypted TOTP backup (TotpBackup). Pure JVM — no Android
 * framework needed, so these run with `./gradlew :app:testDebugUnitTest`.
 *
 * Most tests use 1,000 PBKDF2 iterations to stay fast; one test uses the
 * real 600,000-iteration default end to end. The crypto itself (AES-GCM,
 * PBKDF2) is the platform JCA provider — these tests check our wiring:
 * round-trip fidelity, wrong-passphrase / tamper failure, envelope
 * validation, and that invalid accounts can never be imported.
 */
class TotpBackupTest {
    private val accounts = listOf(
        TotpAccount(
            issuer = "GitHub", accountName = "krishna@example.com",
            secret = "JBSWY3DPEHPK3PXP", algorithm = TotpAlgorithm.SHA1,
            digits = 6, period = 30, createdAt = 1_700_000_000_000,
        ),
        TotpAccount(
            issuer = "Google", accountName = "krishna@gmail.com",
            secret = "JBSWY3DPEHPK3PXQ", algorithm = TotpAlgorithm.SHA256,
            digits = 8, period = 60, createdAt = 1_700_000_100_000,
        ),
    )

    @Test fun `export then import round-trips every field`() {
        val backup = TotpBackup.export(accounts, "backup-passphrase", iterations = 1_000)
        val restored = TotpBackup.import(backup, "backup-passphrase")
        assertEquals(accounts.size, restored.size)
        restored.zip(accounts).forEach { (got, want) ->
            assertEquals(want.issuer, got.issuer)
            assertEquals(want.accountName, got.accountName)
            assertEquals(want.secret, got.secret)
            assertEquals(want.algorithm, got.algorithm)
            assertEquals(want.digits, got.digits)
            assertEquals(want.period, got.period)
            assertEquals(want.createdAt, got.createdAt)
            assertEquals(0L, got.id) // fresh inserts, never the old row id
        }
    }

    @Test fun `backup file is one line and leaks no plaintext`() {
        val backup = TotpBackup.export(accounts, "backup-passphrase", iterations = 1_000)
        assertFalse(backup.contains('\n'))
        assertTrue(backup.contains("\"format\":\"vault-totp-backup\""))
        assertTrue(backup.contains("\"version\":1"))
        assertFalse(backup.contains("JBSWY3DPEHPK3PXP")) // the secret, in plain text
        assertFalse(backup.contains("krishna@example.com")) // the account name, in plain text
        assertFalse(backup.contains("GitHub")) // the issuer, in plain text
    }

    @Test fun `two exports of the same accounts differ (fresh salt and IV)`() {
        val a = TotpBackup.export(accounts, "backup-passphrase", iterations = 1_000)
        val b = TotpBackup.export(accounts, "backup-passphrase", iterations = 1_000)
        assertNotEquals(a, b)
        // …but both restore.
        assertEquals(2, TotpBackup.import(a, "backup-passphrase").size)
        assertEquals(2, TotpBackup.import(b, "backup-passphrase").size)
    }

    @Test fun `wrong passphrase fails with a clear message`() {
        val backup = TotpBackup.export(accounts, "correct-passphrase", iterations = 1_000)
        val thrown = assertThrows(TotpBackupException::class.java) {
            TotpBackup.import(backup, "wrong-passphrase")
        }
        assertTrue(thrown.message!!.contains("Wrong backup passphrase"))
    }

    @Test fun `tampered ciphertext fails instead of importing garbage`() {
        val backup = TotpBackup.export(accounts, "backup-passphrase", iterations = 1_000)
        val tampered = backup.replaceFirst(
            Regex("\"data\":\"[^\"]+\""),
            "\"data\":\"${"A".repeat(64)}\"",
        )
        assertThrows(TotpBackupException::class.java) {
            TotpBackup.import(tampered, "backup-passphrase")
        }
    }

    @Test fun `non-backup text and wrong format are rejected`() {
        listOf("", "hello", "{}", "{\"format\":\"something-else\",\"version\":1}",
            "otpauth://totp/GitHub:krishna?secret=JBSWY3DPEHPK3PXP").forEach { junk ->
            assertThrows(TotpBackupException::class.java) {
                TotpBackup.import(junk, "backup-passphrase")
            }
        }
    }

    @Test fun `unsupported version is rejected`() {
        val backup = TotpBackup.export(accounts, "backup-passphrase", iterations = 1_000)
        val future = backup.replace("\"version\":1", "\"version\":99")
        val thrown = assertThrows(TotpBackupException::class.java) {
            TotpBackup.import(future, "backup-passphrase")
        }
        assertTrue(thrown.message!!.contains("not supported"))
    }

    @Test fun `empty account list round-trips`() {
        val backup = TotpBackup.export(emptyList(), "backup-passphrase", iterations = 1_000)
        assertTrue(TotpBackup.import(backup, "backup-passphrase").isEmpty())
    }

    @Test fun `quotes backslashes newlines and unicode survive the round-trip`() {
        val tricky = listOf(
            TotpAccount(
                issuer = "Weird \"Corp\" \\ Ltd\nSecond line",
                accountName = "ünïcode ✓ user",
                secret = "JBSWY3DPEHPK3PXP",
            ),
        )
        val backup = TotpBackup.export(tricky, "backup-passphrase", iterations = 1_000)
        val restored = TotpBackup.import(backup, "backup-passphrase")
        assertEquals(tricky[0].issuer, restored[0].issuer)
        assertEquals(tricky[0].accountName, restored[0].accountName)
    }

    @Test fun `blank passphrase is refused on export and import`() {
        assertThrows(IllegalArgumentException::class.java) {
            TotpBackup.export(accounts, "", iterations = 1_000)
        }
        val backup = TotpBackup.export(accounts, "backup-passphrase", iterations = 1_000)
        assertThrows(IllegalArgumentException::class.java) {
            TotpBackup.import(backup, "")
        }
    }

    @Test fun `payload with an invalid secret is rejected, not partially imported`() {
        // Hand-build a backup whose payload has a non-Base32 secret, using
        // the same envelope format — this exercises the import-side
        // validation independently of export.
        val payload = """{"accounts":[{"issuer":"GitHub","account":"krishna","secret":"NOT!BASE32","algorithm":"SHA1","digits":6,"period":30,"createdAt":1}]}"""
        val backup = encryptPayload(payload, "backup-passphrase")
        assertThrows(TotpBackupException::class.java) {
            TotpBackup.import(backup, "backup-passphrase")
        }
    }

    @Test fun `payload missing a field is rejected`() {
        val payload = """{"accounts":[{"issuer":"GitHub","account":"krishna","algorithm":"SHA1","digits":6,"period":30}]}"""
        val backup = encryptPayload(payload, "backup-passphrase")
        assertThrows(TotpBackupException::class.java) {
            TotpBackup.import(backup, "backup-passphrase")
        }
    }

    @Test fun `default 600k-iteration export round-trips`() {
        // The real production parameters, once — ~0.5-1s on a dev machine.
        val backup = TotpBackup.export(accounts, "backup-passphrase")
        assertTrue(backup.contains("\"iterations\":600000"))
        assertEquals(2, TotpBackup.import(backup, "backup-passphrase").size)
    }

    /** Test-only envelope builder: encrypts a raw payload exactly the way [TotpBackup] does. */
    private fun encryptPayload(payload: String, passphrase: String): String {
        val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { java.security.SecureRandom().nextBytes(it) }
        val key = MasterPasswordKdf.deriveKey(passphrase, salt, 1_000)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        }
        val data = Base64.getEncoder().encodeToString(cipher.doFinal(payload.toByteArray(Charsets.UTF_8)))
        val b64 = Base64.getEncoder()
        return """{"format":"vault-totp-backup","version":1,"kdf":"pbkdf2-sha256","iterations":1000,"salt":"${b64.encodeToString(salt)}","iv":"${b64.encodeToString(iv)}","data":"$data"}"""
    }
}
