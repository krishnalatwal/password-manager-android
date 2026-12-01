package com.krishna.vault.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.krishna.vault.data.model.Category
import com.krishna.vault.data.model.VaultItem

@Entity(tableName = "vault_items")
data class VaultItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val username: String = "",
    val password: String = "",
    val url: String = "",
    val notes: String = "",
    val category: String = Category.LOGIN.name,
    val isFavourite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun toDomain() = VaultItem(
        id, title, username, password, url, notes,
        runCatching { Category.valueOf(category) }.getOrDefault(Category.LOGIN),
        isFavourite, createdAt, updatedAt,
    )
    companion object {
        fun fromDomain(item: VaultItem) = VaultItemEntity(
            item.id, item.title, item.username, item.password, item.url,
            item.notes, item.category.name, item.isFavourite,
            item.createdAt, item.updatedAt,
        )
    }
}
