package com.krishna.vault.core.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.krishna.vault.core.security.SensitiveData.useCleared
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
     *
     * The [CharArray] overload is the real one — see [MasterPasswordKdf]
     * and [SensitiveData]. The caller owns [password] and must zero it
     * when done.
     */
    fun hashMasterPassword(password: CharArray, salt: ByteArray): String =
        MasterPasswordKdf.hash(password, salt)

    /** Convenience overload for callers that only have a `String`. */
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
     *
     * The [CharArray] overload is the real one; the caller owns
     * [password] and must zero it when done. The legacy branch
     * re-hashes through the same [CharArray] so no `String` copy of
     * the password is made during the upgrade either.
     */
    fun verifyMasterPassword(password: CharArray): Boolean {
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

    /** Convenience overload for callers that only have a `String`. */
    fun verifyMasterPassword(password: String): Boolean =
        password.toCharArray().useCleared { verifyMasterPassword(it) }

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
        password: CharArray,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS,
    ): String {
        val derived = deriveKey(password, salt, iterations)
        return try {
            "$FORMAT_PREFIX$iterations\$${salt.toHex()}\$${derived.toHex()}"
        } finally {
            derived.fill(0)
        }
    }

    /** Convenience overload for callers that only have a `String`. */
    fun hash(
        password: String,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS,
    ): String = password.toCharArray().useCleared { hash(it, salt, iterations) }

    /**
     * Derives raw key bytes with PBKDF2-HMAC-SHA256. Shared by [hash] /
     * [verify] and by [com.krishna.vault.core.security.TotpBackup], which
     * uses the same KDF to turn a backup passphrase into an AES-256 key —
     * one KDF implementation, one set of parameters to audit.
     *
     * The [CharArray] overload is the real one: [PBEKeySpec] takes a
     * `CharArray` and is cleared after use, so no `String` copy of the
     * password is left behind. The caller owns [password] and must zero
     * it when done (see [SensitiveData.useCleared]); the returned key
     * bytes are the caller's to zero too.
     */
    fun deriveKey(
        password: CharArray,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS,
        keyLengthBits: Int = KEY_LENGTH_BITS,
    ): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, keyLengthBits)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    /** Convenience overload for callers that only have a `String`. */
    fun deriveKey(
        password: String,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS,
        keyLengthBits: Int = KEY_LENGTH_BITS,
    ): ByteArray = password.toCharArray().useCleared {
        deriveKey(it, salt, iterations, keyLengthBits)
    }

    /** Verifies [password] against a string produced by [hash]. */
    fun verify(password: CharArray, stored: String): Boolean {
        val parts = stored.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2-sha256") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = parts[2].fromHex() ?: return false
        val expected = parts[3].fromHex() ?: return false
        val derived = deriveKey(password, salt, iterations, expected.size * 8)
        return try {
            MessageDigest.isEqual(derived, expected)
        } finally {
            // The derived key is a password-equivalent: do not leave it
            // in the heap once the comparison is done.
            derived.fill(0)
            expected.fill(0)
        }
    }

    /** Convenience overload for callers that only have a `String`. */
    fun verify(password: String, stored: String): Boolean =
        password.toCharArray().useCleared { verify(it, stored) }

    /**
     * The pre-2026-12-05 scheme: a single salted SHA-256. Kept ONLY so
     * [CryptoManager.verifyMasterPassword] can recognise and upgrade
     * existing vaults. Never use it for new hashes.
     */
    fun legacyHash(password: CharArray, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        // Encode the chars to UTF-8 manually: the ByteBuffer's backing
        // array can be longer than the encoded content, so copy out
        // exactly `remaining()` bytes — the digest input must be byte
        // -identical to the String overload's, or old vaults stop
        // verifying. Clear the buffer right after.
        val encoded = Charsets.UTF_8.newEncoder()
            .encode(java.nio.CharBuffer.wrap(password))
        val bytes = ByteArray(encoded.remaining()).also { encoded.get(it) }
        return try {
            digest.digest(bytes).toHex()
        } finally {
            bytes.fill(0)
        }
    }

    /** Convenience overload for callers that only have a `String`. */
    fun legacyHash(password: String, salt: ByteArray): String =
        password.toCharArray().useCleared { legacyHash(it, salt) }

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
