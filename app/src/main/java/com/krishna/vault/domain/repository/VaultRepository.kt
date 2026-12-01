package com.krishna.vault.domain.repository

import com.krishna.vault.data.model.VaultItem
import kotlinx.coroutines.flow.Flow

/** Repository abstraction — ViewModels depend on this, never on Room directly. */
interface VaultRepository {
    fun observeAll(): Flow<List<VaultItem>>
    fun search(query: String): Flow<List<VaultItem>>
    suspend fun getById(id: Long): VaultItem?
    suspend fun save(item: VaultItem): Long
    suspend fun delete(item: VaultItem)
    suspend fun deleteAll()
    suspend fun count(): Int
}
