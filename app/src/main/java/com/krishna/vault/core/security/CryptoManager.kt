package com.krishna.vault.core.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.security.SecureRandom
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
 * 3. The master password / PIN is NEVER stored. Only a salted SHA-256
 *    hash (via [hashMasterPassword]) is kept, to verify unlock attempts.
 *    In a production app use Argon2 / PBKDF2 with many iterations instead
 *    of a single SHA-256 — this starter keeps the dependency set small
 *    and documents the upgrade path in the README.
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

    fun hashMasterPassword(password: String, salt: ByteArray): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        return digest.digest(password.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun getOrCreateSalt(): ByteArray {
        val stored = prefs.getString(KEY_SALT, null)
        if (stored != null) return stored.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit().putString(KEY_SALT, bytes.joinToString("") { "%02x".format(it) }).apply()
        return bytes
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
