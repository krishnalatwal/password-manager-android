package com.krishna.vault.core.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Encryption design (see README > Security for the full write-up):
 *
 * 1. A random 32-byte SQLCipher passphrase is generated once with
 *    [SecureRandom] and stored in EncryptedSharedPreferences, which is
 *    itself backed by the Android Keystore (AES256_GCM).
 * 2. Room opens the database through SQLCipher's [SupportOpenHelperFactory] using
 *    that passphrase, so the .db file on disk is encrypted at rest.
 * 3. The master password / PIN is NEVER stored. Only a PBKDF2-HMAC-SHA256
 *    hash (600,000 iterations, 32-byte key, per-user 16-byte salt) is
 *    kept, to verify unlock attempts. Stored as a self-describing string
 *    `pbkdf2-sha256$<iterations>$<salt-hex>$<hash-hex>` so the iteration
 *    count can be raised later without breaking existing hashes.
 *    Vaults created before 2026-12-05 stored a single salted SHA-256
 *    instead; [verifyMasterPassword] still accepts those, and on a
 *    successful unlock transparently re-hashes with PBKDF2 and replaces
 *    the stored value, so no user is locked out by the upgrade.
 *
 * No real passwords or keys are hardcoded anywhere in this project.
 */
@Singleton
class CryptoManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "vault_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    /** Returns the SQLCipher passphrase, generating + storing it on first run. */
    fun getOrCreateDatabasePassphrase(): ByteArray {
        val stored = prefs.getString(KEY_DB_PASSPHRASE, null)
        if (stored != null) return stored.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val hex = bytes.joinToString("") { "%02x".format(it) }
        prefs.edit().putString(KEY_DB_PASSPHRASE, hex).apply()
        return bytes
    }

    /**
     * Factory Room uses to open the encrypted database. sqlcipher-android
     * (net.zetetic:sqlcipher-android) replaced the deprecated
     * android-database-sqlcipher: its factory is SupportOpenHelperFactory
     * (was SupportFactory in net.sqlcipher.database), and native libs are
     * loaded with System.loadLibrary("sqlcipher") instead of
     * SQLiteDatabase.loadLibs(). The passphrase ByteArray is zeroed by the
     * factory after first use, so callers must pass a fresh copy each time
     * (getOrCreateDatabasePassphrase() returns a new array per call).
     */
    fun supportFactory(): SupportOpenHelperFactory {
        System.loadLibrary("sqlcipher")
        return SupportOpenHelperFactory(getOrCreateDatabasePassphrase())
    }

    /**
     * Hashes a master password with PBKDF2-HMAC-SHA256. The result is a
     * self-describing string, so callers store it as-is via
     * [masterPasswordHash].
     */
    fun hashMasterPassword(password: String, salt: ByteArray): String =
        MasterPasswordKdf.hash(password, salt)

    fun getOrCreateSalt(): ByteArray {
        val stored = prefs.getString(KEY_SALT, null)
        if (stored != null) return stored.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit().putString(KEY_SALT, bytes.joinToString("") { "%02x".format(it) }).apply()
        return bytes
    }

    /**
     * Verifies a master-password attempt against the stored hash.
     * Accepts the current PBKDF2 format and, for vaults created before
     * 2026-12-05, the legacy single-SHA-256 hash — a successful legacy
     * verification transparently upgrades the stored hash to PBKDF2.
     * Comparison is constant-time ([MessageDigest.isEqual]).
     */
    fun verifyMasterPassword(password: String): Boolean {
        val stored = masterPasswordHash ?: return false
        return if (stored.startsWith(MasterPasswordKdf.FORMAT_PREFIX)) {
            MasterPasswordKdf.verify(password, stored)
        } else {
            // Legacy format: a bare 64-hex-char salted SHA-256.
            val legacyOk = MessageDigest.isEqual(
                MasterPasswordKdf.legacyHash(password, getOrCreateSalt())
                    .toByteArray(Charsets.US_ASCII),
                stored.toByteArray(Charsets.US_ASCII),
            )
            if (legacyOk) {
                // Upgrade in place so the weak hash never survives a login.
                masterPasswordHash = hashMasterPassword(password, getOrCreateSalt())
            }
            legacyOk
        }
    }

    var masterPasswordHash: String?
        get() = prefs.getString(KEY_MASTER_HASH, null)
        set(value) { prefs.edit().putString(KEY_MASTER_HASH, value).apply() }

    fun isMasterPasswordSet(): Boolean = masterPasswordHash != null

    fun clearAllSecrets() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_DB_PASSPHRASE = "db_passphrase_hex"
        private const val KEY_SALT = "master_salt_hex"
        private const val KEY_MASTER_HASH = "master_hash"
    }
}

/**
 * Pure (no Android dependency) master-password key derivation, kept
 * separate from [CryptoManager] so it is unit-testable on the JVM.
 *
 * PBKDF2-HMAC-SHA256 with 600,000 iterations (OWASP Password Storage
 * Cheat Sheet, 2023) and a 256-bit derived key. 600k iterations costs
 * roughly half a second to a second on a modern phone — noticeable once
 * per unlock, negligible as a brute-force cost multiplier versus a
 * single SHA-256 (~2^19x slower for the attacker). No extra dependency:
 * PBKDF2 is in the platform JCA provider, unlike Argon2id, which would
 * need a third-party library.
 */
object MasterPasswordKdf {
    const val FORMAT_PREFIX = "pbkdf2-sha256\$"
    const val DEFAULT_ITERATIONS = 600_000
    const val KEY_LENGTH_BITS = 256

    /** Returns `pbkdf2-sha256$<iterations>$<salt-hex>$<hash-hex>`. */
    fun hash(
        password: String,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS,
    ): String {
        val derived = deriveKey(password, salt, iterations)
        return "$FORMAT_PREFIX$iterations\$${salt.toHex()}\$${derived.toHex()}"
    }

    /**
     * Derives raw key bytes with PBKDF2-HMAC-SHA256. Shared by [hash] /
     * [verify] and by [com.krishna.vault.core.security.TotpBackup], which
     * uses the same KDF to turn a backup passphrase into an AES-256 key —
     * one KDF implementation, one set of parameters to audit.
     */
    fun deriveKey(
        password: String,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS,
        keyLengthBits: Int = KEY_LENGTH_BITS,
    ): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, keyLengthBits)
        val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec).encoded
        spec.clearPassword()
        return derived
    }

    /** Verifies [password] against a string produced by [hash]. */
    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2-sha256") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = parts[2].fromHex() ?: return false
        val expected = parts[3].fromHex() ?: return false
        val derived = deriveKey(password, salt, iterations, expected.size * 8)
        return MessageDigest.isEqual(derived, expected)
    }

    /**
     * The pre-2026-12-05 scheme: a single salted SHA-256. Kept ONLY so
     * [CryptoManager.verifyMasterPassword] can recognise and upgrade
     * existing vaults. Never use it for new hashes.
     */
    fun legacyHash(password: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        return digest.digest(password.toByteArray(Charsets.UTF_8)).toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.fromHex(): ByteArray? {
        if (length % 2 != 0) return null
        return try {
            chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        } catch (_: NumberFormatException) {
            null
        }
    }
}
