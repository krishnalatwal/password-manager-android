package com.krishna.vault.domain.repository

import com.krishna.vault.data.model.TotpAccount
import kotlinx.coroutines.flow.Flow

interface TotpRepository {
    fun observeAll(): Flow<List<TotpAccount>>
    suspend fun getById(id: Long): TotpAccount?
    suspend fun save(account: TotpAccount): Long
    suspend fun delete(account: TotpAccount)
    suspend fun deleteAll()
}
