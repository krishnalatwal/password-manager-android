package com.krishna.vault.core.security

/**
 * Helpers for handling secrets in memory.
 *
 * Why this file exists: a Kotlin/Java `String` is immutable — once a
 * password has been copied into one, there is no way to erase it; it
 * sits in the heap until the garbage collector gets around to it, and
 * may survive in a heap dump even longer. A `CharArray` can be
 * overwritten in place, so every secret the app creates a working
 * copy of (master password at unlock, backup passphrase at
 * export/import, derived keys, backup plaintext buffers) goes through
 * a `CharArray`/`ByteArray` that is zeroed as soon as it is used.
 *
 * Honest scope: this does NOT cover everything. Compose text fields
 * hold their content as `String` by design, and Room stores credential
 * passwords as `String`, so a stored credential's password still lives
 * in memory as a `String` while the vault is unlocked — converting
 * that whole path is a bigger refactor (custom text field state +
 * `CharArray` columns). What this file + its callers do cover is every
 * *extra* copy the app itself creates beyond the UI field: the KDF
 * working copy, the derived key bytes, and the backup plaintext
 * buffers are all zeroed immediately after use.
 */
object SensitiveData {
    /**
     * Runs [block] with this array, then overwrites every element with
     * `'\u0000'` — including when [block] throws — so the secret does
     * not linger in the heap after use.
     */
    inline fun <T> CharArray.useCleared(block: (CharArray) -> T): T {
        try {
            return block(this)
        } finally {
            clear()
        }
    }

    /** Overwrites every element with `'\u0000'`. */
    fun CharArray.clear() {
        fill('\u0000')
    }

    /** Overwrites every byte with `0`. */
    fun ByteArray.clear() {
        fill(0)
    }
}
