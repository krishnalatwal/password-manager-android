package com.krishna.vault.data.model

// iOS Passwords-style categories. PASSKEY is a category label for now
// (passkey storage itself is a later step); CODES lists items that have
// a TOTP secret attached — see the Authenticator tab.
enum class Category { LOGIN, PASSKEY, CARD, SECURE_NOTE }

enum class HealthStatus { OK, WEAK, REUSED, OLD }

/**
 * Domain model — the UI and ViewModels only ever see this type,
 * never the Room entity directly.
 * `totpSecret` is optional: when set, this login also shows a live
 * verification code on its detail screen and in the Authenticator tab.
 * The secret is stored only in the SQLCipher-encrypted database.
 */
data class VaultItem(
    val id: Long = 0,
    val title: String,
    val username: String = "",
    val password: String = "",
    val url: String = "",
    val notes: String = "",
    val category: Category = Category.LOGIN,
    val isFavourite: Boolean = false,
    val totpSecret: String = "",
    val totpIssuer: String = "",
    val totpAlgorithm: String = "SHA1",
    val totpDigits: Int = 6,
    val totpPeriod: Long = 30,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val hasTotp: Boolean get() = totpSecret.isNotBlank()
}
