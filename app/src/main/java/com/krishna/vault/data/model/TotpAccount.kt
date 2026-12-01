package com.krishna.vault.data.model

import com.krishna.vault.core.security.TotpAlgorithm

/**
 * A standalone authenticator account (Google Authenticator style).
 * Independent of any password entry — a user can add a 2FA account
 * without a vault item. Optionally linked to a [VaultItem] via
 * [linkedVaultItemId] when the code was added from that login.
 * The secret lives only in the SQLCipher-encrypted database.
 */
data class TotpAccount(
    val id: Long = 0,
    val issuer: String,
    val accountName: String,
    val secret: String,
    val algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
    val digits: Int = 6,
    val period: Long = 30,
    val linkedVaultItemId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
