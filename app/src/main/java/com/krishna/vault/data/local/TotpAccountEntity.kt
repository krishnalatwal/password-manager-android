package com.krishna.vault.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.krishna.vault.core.security.TotpAlgorithm
import com.krishna.vault.data.model.TotpAccount

@Entity(tableName = "totp_accounts")
data class TotpAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val issuer: String,
    val accountName: String,
    val secret: String,
    val algorithm: String = TotpAlgorithm.SHA1.name,
    val digits: Int = 6,
    val period: Long = 30,
    val linkedVaultItemId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toDomain() = TotpAccount(
        id, issuer, accountName, secret,
        runCatching { TotpAlgorithm.valueOf(algorithm) }.getOrDefault(TotpAlgorithm.SHA1),
        digits, period, linkedVaultItemId, createdAt,
    )
    companion object {
        fun fromDomain(a: TotpAccount) = TotpAccountEntity(
            a.id, a.issuer, a.accountName, a.secret, a.algorithm.name,
            a.digits, a.period, a.linkedVaultItemId, a.createdAt,
        )
    }
}
