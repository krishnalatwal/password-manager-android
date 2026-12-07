package com.krishna.vault.core.security

import com.krishna.vault.core.security.SensitiveData.useCleared
import com.krishna.vault.data.model.TotpAccount
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Thrown when a backup cannot be created or restored; [message] is safe to show to the user. */
class TotpBackupException(message: String) : Exception(message)

/**
 * Encrypted backup / restore for authenticator (TOTP) accounts.
 *
 * Why this exists: TOTP secrets are the one thing in Vault that cannot be
 * recovered from anywhere else — lose the phone and every 2FA account is
 * gone, with no "forgot password" path. Until now Vault had no export at
 * all. This adds one, and it is encrypted by design: the file contains
 * nothing usable without the backup passphrase.
 *
 * Format (a single line of JSON, so it survives copy/paste and plain-text
 * storage):
 * ```
 * {"format":"vault-totp-backup","version":1,"kdf":"pbkdf2-sha256",
 *  "iterations":600000,"salt":"<base64>","iv":"<base64>","data":"<base64>"}
 * ```
 * `data` is the AES-256-GCM ciphertext of a JSON payload
 * `{"accounts":[{issuer, account, secret, algorithm, digits, period,
 * createdAt}, ...]}`. The key is PBKDF2-HMAC-SHA256 (600,000 iterations,
 * the same parameters as the master-password hash — see
 * [MasterPasswordKdf]) over the backup passphrase and a fresh random
 * 16-byte salt; the IV is a fresh random 12 bytes per export. GCM's
 * authentication tag means a wrong passphrase and a tampered file fail
 * the same way, and both are reported as such instead of importing
 * garbage.
 *
 * The backup passphrase is deliberately NOT the master password: it is
 * chosen at export time, typed again at import, and never stored — so
 * the file stays safe even if the vault itself is later compromised,
 * and a backup made on one phone restores on another without the vault.
 * Lose the passphrase and the backup is unrecoverable, by design.
 *
 * Pure Kotlin/JVM (no Android APIs, no new dependency): JSON is a
 * hand-rolled writer plus a minimal recursive-descent parser for this
 * fixed schema — the project has no JSON library, and adding one for a
 * single file would be heavier than the ~100 lines this needs. Fully
 * unit-tested in TotpBackupTest.
 */
object TotpBackup {
    const val FORMAT = "vault-totp-backup"
    const val VERSION = 1
    const val DEFAULT_ITERATIONS = 600_000

    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val CIPHER = "AES/GCM/NoPadding"

    private val base64 = Base64.getEncoder()
    private val base64Decoder = Base64.getDecoder()

    /** Serialises [accounts] to one encrypted backup line. Never returns an empty string. */
    fun export(
        accounts: List<TotpAccount>,
        passphrase: CharArray,
        iterations: Int = DEFAULT_ITERATIONS,
    ): String {
        require(passphrase.isNotEmpty()) { "Backup passphrase must not be empty" }
        require(iterations > 0) { "PBKDF2 iterations must be positive" }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        val key = MasterPasswordKdf.deriveKey(passphrase, salt, iterations)
        val plaintext = buildPayload(accounts).toByteArray(Charsets.UTF_8)
        val ciphertext = try {
            Cipher.getInstance(CIPHER).apply {
                init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            }.doFinal(plaintext)
        } finally {
            // The derived key and the plaintext payload (every TOTP
            // secret in clear) are zeroed the moment they are used.
            key.fill(0)
            plaintext.fill(0)
        }
        // Base64 output never needs JSON escaping, so plain string building is safe here.
        return """{"format":"$FORMAT","version":$VERSION,"kdf":"pbkdf2-sha256","iterations":$iterations,"salt":"${base64.encodeToString(salt)}","iv":"${base64.encodeToString(iv)}","data":"${base64.encodeToString(ciphertext)}"}"""
    }

    /** Convenience overload for callers that only have a `String`. */
    fun export(
        accounts: List<TotpAccount>,
        passphrase: String,
        iterations: Int = DEFAULT_ITERATIONS,
    ): String = passphrase.toCharArray().useCleared { export(accounts, it, iterations) }

    /**
     * Restores accounts from a line produced by [export]. The returned
     * accounts have `id = 0` (fresh inserts) and their original
     * `createdAt`. Throws [TotpBackupException] — never a raw crypto or
     * parse exception — for: not a Vault backup, unsupported version,
     * wrong passphrase / tampered file, malformed JSON, or an account
     * whose secret is not valid Base32 / whose digits or period are out
     * of range.
     */
    fun import(backupText: String, passphrase: CharArray): List<TotpAccount> {
        require(passphrase.isNotEmpty()) { "Backup passphrase must not be empty" }
        val envelope = runCatching { MiniJson.parse(backupText.trim()) as? MiniJson.Obj }
            .getOrNull() ?: throw TotpBackupException("This is not a Vault authenticator backup file.")
        val format = (envelope["format"] as? MiniJson.Str)?.value
        if (format != FORMAT) throw TotpBackupException("This is not a Vault authenticator backup file.")
        val version = (envelope["version"] as? MiniJson.Num)?.asLong()
        if (version != VERSION.toLong()) throw TotpBackupException(
            "Backup version $version is not supported (this app reads version $VERSION).")
        if ((envelope["kdf"] as? MiniJson.Str)?.value != "pbkdf2-sha256") {
            throw TotpBackupException("Unknown key-derivation function in backup file.")
        }
        val iterations = (envelope["iterations"] as? MiniJson.Num)?.asLong()
            ?.takeIf { it in 1..10_000_000 }
            ?: throw TotpBackupException("Backup file has an invalid iteration count.")
        val salt = decodeField(envelope, "salt")
        val iv = decodeField(envelope, "iv")
        val ciphertext = decodeField(envelope, "data")
        val key = MasterPasswordKdf.deriveKey(passphrase, salt, iterations.toInt())
        val plaintext = try {
            Cipher.getInstance(CIPHER).apply {
                init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            }.doFinal(ciphertext)
        } catch (_: AEADBadTagException) {
            throw TotpBackupException("Wrong backup passphrase, or the backup file was changed.")
        } catch (_: Exception) {
            throw TotpBackupException("Backup file is damaged and cannot be read.")
        } finally {
            key.fill(0)
        }
        // Zero the decrypted payload (every TOTP secret in clear) once
        // it has been parsed.
        return try {
            parsePayload(String(plaintext, Charsets.UTF_8))
        } finally {
            plaintext.fill(0)
        }
    }

    /** Convenience overload for callers that only have a `String`. */
    fun import(backupText: String, passphrase: String): List<TotpAccount> =
        passphrase.toCharArray().useCleared { import(backupText, it) }

    private fun decodeField(envelope: MiniJson.Obj, name: String): ByteArray {
        val raw = (envelope[name] as? MiniJson.Str)?.value
            ?: throw TotpBackupException("Backup file is missing its '$name' field.")
        return runCatching { base64Decoder.decode(raw) }
            .getOrNull() ?: throw TotpBackupException("Backup file has an unreadable '$name' field.")
    }

    /** `{"accounts":[{issuer, account, secret, algorithm, digits, period, createdAt}]}` */
    private fun buildPayload(accounts: List<TotpAccount>): String = buildString {
        append("{\"accounts\":[")
        accounts.forEachIndexed { index, a ->
            if (index > 0) append(",")
            append("{\"issuer\":${a.issuer.jsonString()},")
            append("\"account\":${a.accountName.jsonString()},")
            append("\"secret\":${a.secret.jsonString()},")
            append("\"algorithm\":${a.algorithm.name.jsonString()},")
            append("\"digits\":${a.digits},")
            append("\"period\":${a.period},")
            append("\"createdAt\":${a.createdAt}}")
        }
        append("]}")
    }

    private fun parsePayload(json: String): List<TotpAccount> {
        val root = runCatching { MiniJson.parse(json) as? MiniJson.Obj }
            .getOrNull() ?: throw TotpBackupException("Backup contents are damaged and cannot be read.")
        val entries = (root["accounts"] as? MiniJson.Arr)?.items
            ?: throw TotpBackupException("Backup contents are damaged and cannot be read.")
        return entries.mapIndexed { index, entry -> parseAccount(entry, index) }
    }

    private fun parseAccount(entry: MiniJson.Value, index: Int): TotpAccount {
        val obj = entry as? MiniJson.Obj
            ?: throw TotpBackupException("Backup entry ${index + 1} is not an authenticator account.")
        fun str(name: String): String = (obj[name] as? MiniJson.Str)?.value
            ?: throw TotpBackupException("Backup entry ${index + 1} is missing '$name'.")
        val issuer = str("issuer")
        val account = str("account")
        val secret = str("secret")
        val algorithm = runCatching { TotpAlgorithm.valueOf(str("algorithm")) }
            .getOrNull() ?: throw TotpBackupException(
                "Backup entry ${index + 1} ('$issuer') has an unknown algorithm.")
        val digits = (obj["digits"] as? MiniJson.Num)?.asLong()?.toInt()
            ?.takeIf { it in 6..8 }
            ?: throw TotpBackupException("Backup entry ${index + 1} ('$issuer') has invalid digits.")
        val period = (obj["period"] as? MiniJson.Num)?.asLong()?.takeIf { it > 0 }
            ?: throw TotpBackupException("Backup entry ${index + 1} ('$issuer') has an invalid period.")
        val createdAt = (obj["createdAt"] as? MiniJson.Num)?.asLong() ?: System.currentTimeMillis()
        // The secret must actually decode — a backup that restores accounts
        // which then fail to generate codes is worse than no backup.
        runCatching { Base32.decode(secret) }.onFailure {
            throw TotpBackupException("Backup entry ${index + 1} ('$issuer') has an invalid secret.")
        }
        return TotpAccount(
            issuer = issuer, accountName = account, secret = secret,
            algorithm = algorithm, digits = digits, period = period, createdAt = createdAt,
        )
    }

    private fun String.jsonString(): String = buildString {
        append('"')
        for (c in this@jsonString) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
            }
        }
        append('"')
    }
}

/**
 * Minimal JSON parser for the fixed backup schema — objects, arrays,
 * strings (with escapes), numbers, booleans and null. Throws
 * [IllegalArgumentException] on malformed input; callers translate that
 * into [TotpBackupException].
 */
internal object MiniJson {
    sealed interface Value
    data class Obj(val map: Map<String, Value>) : Value {
        operator fun get(key: String): Value? = map[key]
    }
    data class Arr(val items: List<Value>) : Value
    data class Str(val value: String) : Value
    data class Num(val raw: String) : Value {
        fun asLong(): Long? = raw.toLongOrNull() ?: raw.toDoubleOrNull()?.toLong()
    }
    data class Bool(val value: Boolean) : Value
    data object Null : Value

    fun parse(text: String): Value {
        val parser = Parser(text)
        val value = parser.parseValue()
        parser.expectEnd()
        return value
    }

    private class Parser(private val text: String) {
        private var pos = 0

        fun expectEnd() {
            skipWs()
            if (pos != text.length) error("Unexpected trailing characters at $pos")
        }

        fun parseValue(): Value {
            skipWs()
            if (pos >= text.length) error("Unexpected end of input")
            return when (val c = text[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> Str(parseString())
                't' -> { expect("true"); Bool(true) }
                'f' -> { expect("false"); Bool(false) }
                'n' -> { expect("null"); Null }
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected character '$c' at $pos")
            }
        }

        private fun parseObject(): Obj {
            pos++ // '{'
            val map = LinkedHashMap<String, Value>()
            skipWs()
            if (peek() == '}') { pos++; return Obj(map) }
            while (true) {
                skipWs()
                if (peek() != '"') error("Expected string key at $pos")
                val key = parseString()
                skipWs()
                if (peek() != ':') error("Expected ':' at $pos")
                pos++
                map[key] = parseValue()
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> { pos++; return Obj(map) }
                    else -> error("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): Arr {
            pos++ // '['
            val items = mutableListOf<Value>()
            skipWs()
            if (peek() == ']') { pos++; return Arr(items) }
            while (true) {
                items += parseValue()
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> { pos++; return Arr(items) }
                    else -> error("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            // Caller has checked text[pos] == '"'.
            pos++
            val out = StringBuilder()
            while (pos < text.length) {
                val c = text[pos++]
                when (c) {
                    '"' -> return out.toString()
                    '\\' -> {
                        if (pos >= text.length) error("Unterminated escape")
                        when (val e = text[pos++]) {
                            '"' -> out.append('"')
                            '\\' -> out.append('\\')
                            '/' -> out.append('/')
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                if (pos + 4 > text.length) error("Bad unicode escape")
                                val hex = text.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16) ?: error("Bad unicode escape '\\u$hex'")
                                out.append(code.toChar())
                                pos += 4
                            }
                            else -> error("Bad escape '\\$e'")
                        }
                    }
                    else -> out.append(c)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Num {
            val start = pos
            if (peek() == '-') pos++
            while (pos < text.length && (text[pos].isDigit() || text[pos] in ".eE+-")) pos++
            if (pos == start) error("Expected number at $pos")
            return Num(text.substring(start, pos))
        }

        private fun expect(literal: String) {
            if (!text.startsWith(literal, pos)) error("Expected '$literal' at $pos")
            pos += literal.length
        }

        private fun peek(): Char = if (pos < text.length) text[pos] else '\u0000'

        private fun skipWs() {
            while (pos < text.length && text[pos] in " \t\n\r") pos++
        }
    }
}
