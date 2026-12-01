package com.krishna.vault.data.repository

import com.krishna.vault.data.local.VaultDao
import com.krishna.vault.data.local.VaultItemEntity
import com.krishna.vault.data.model.VaultItem
import com.krishna.vault.domain.repository.VaultRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomVaultRepository @Inject constructor(
    private val dao: VaultDao,
) : VaultRepository {
    override fun observeAll(): Flow<List<VaultItem>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }
    override fun search(query: String): Flow<List<VaultItem>> =
        dao.search(query).map { list -> list.map { it.toDomain() } }
    override suspend fun getById(id: Long): VaultItem? = dao.getById(id)?.toDomain()
    override suspend fun save(item: VaultItem): Long =
        if (item.id == 0L) dao.insert(VaultItemEntity.fromDomain(item))
        else { dao.update(VaultItemEntity.fromDomain(item)); item.id }
    override suspend fun delete(item: VaultItem) = dao.delete(VaultItemEntity.fromDomain(item))
    override suspend fun deleteAll() = dao.deleteAll()
    override suspend fun count(): Int = dao.count()
}
