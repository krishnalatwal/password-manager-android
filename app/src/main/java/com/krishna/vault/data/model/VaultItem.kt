package com.krishna.vault.data.model

enum class Category { LOGIN, CARD, SECURE_NOTE }

enum class HealthStatus { OK, WEAK, REUSED, OLD }

/**
 * Domain model — the UI and ViewModels only ever see this type,
 * never the Room entity directly (see data/local/VaultItemEntity.kt).
 * `password` is held in memory only while the vault is unlocked.
 * In a production app, consider holding it in a CharArray and
 * zeroing it after use; String is used here for Compose simplicity.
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
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
