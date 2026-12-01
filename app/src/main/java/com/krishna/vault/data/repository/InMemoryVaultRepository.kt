package com.krishna.vault.data.repository

import com.krishna.vault.data.model.Category
import com.krishna.vault.data.model.VaultItem
import com.krishna.vault.domain.repository.VaultRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory fallback used ONLY by unit tests (see VaultRepositoryTest)
 * and as a demo-data source. The real app uses [RoomVaultRepository].
 * Demo entries are clearly fake — see [demoItems] and README.
 */
class InMemoryVaultRepository(initial: List<VaultItem> = demoItems) : VaultRepository {
    private val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1

    override fun observeAll(): Flow<List<VaultItem>> = items
    override fun search(query: String): Flow<List<VaultItem>> = items.map { list ->
        if (query.isBlank()) list else list.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.username.contains(query, ignoreCase = true) ||
                it.url.contains(query, ignoreCase = true)
        }
    }
    override suspend fun getById(id: Long): VaultItem? = items.value.firstOrNull { it.id == id }
    override suspend fun save(item: VaultItem): Long {
        val saved = if (item.id == 0L) item.copy(id = nextId++) else item
        items.value = items.value.filterNot { it.id == saved.id } + saved
        return saved.id
    }
    override suspend fun delete(item: VaultItem) {
        items.value = items.value.filterNot { it.id == item.id }
    }
    override suspend fun deleteAll() { items.value = emptyList() }
    override suspend fun count(): Int = items.value.size

    companion object {
        /** DEMO DATA ONLY — fake credentials, never real passwords. */
        val demoItems = listOf(
            VaultItem(1, "GitHub (demo)", "demo@krishna.dev", "DemoPass123!", "github.com", category = Category.LOGIN, isFavourite = true, totpSecret = "JBSWY3DPEHPK3PXP", totpIssuer = "GitHub"),
            VaultItem(2, "Gmail (demo)", "demo@krishna.dev", "weak", "mail.google.com", category = Category.LOGIN),
            VaultItem(3, "HDFC Debit Card (demo)", "Krishna Latwal", "4111 1111 1111 1111", "hdfcbank.com", category = Category.CARD),
            VaultItem(4, "Wi-Fi — Home (demo)", "HomeWiFi", "HomeWiFi-2024!", "", category = Category.SECURE_NOTE),
        )
    }
}
