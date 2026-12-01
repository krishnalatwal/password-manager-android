package com.krishna.vault.data.repository

import com.krishna.vault.data.local.TotpAccountEntity
import com.krishna.vault.data.local.TotpDao
import com.krishna.vault.data.model.TotpAccount
import com.krishna.vault.domain.repository.TotpRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomTotpRepository @Inject constructor(
    private val dao: TotpDao,
) : TotpRepository {
    override fun observeAll(): Flow<List<TotpAccount>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }
    override suspend fun getById(id: Long): TotpAccount? = dao.getById(id)?.toDomain()
    override suspend fun save(account: TotpAccount): Long =
        if (account.id == 0L) dao.insert(TotpAccountEntity.fromDomain(account))
        else { dao.update(TotpAccountEntity.fromDomain(account)); account.id }
    override suspend fun delete(account: TotpAccount) = dao.delete(TotpAccountEntity.fromDomain(account))
    override suspend fun deleteAll() = dao.deleteAll()
}
