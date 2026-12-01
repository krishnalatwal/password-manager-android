package com.krishna.vault.data.repository

import com.krishna.vault.core.security.TotpAlgorithm
import com.krishna.vault.data.model.TotpAccount
import com.krishna.vault.domain.repository.TotpRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory fallback used ONLY by unit tests and as a demo-data source. */
class InMemoryTotpRepository(initial: List<TotpAccount> = demoAccounts) : TotpRepository {
    private val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1

    override fun observeAll(): Flow<List<TotpAccount>> = items
    override suspend fun getById(id: Long): TotpAccount? = items.value.firstOrNull { it.id == id }
    override suspend fun save(account: TotpAccount): Long {
        val saved = if (account.id == 0L) account.copy(id = nextId++) else account
        items.value = items.value.filterNot { it.id == saved.id } + saved
        return saved.id
    }
    override suspend fun delete(account: TotpAccount) {
        items.value = items.value.filterNot { it.id == account.id }
    }
    override suspend fun deleteAll() { items.value = emptyList() }

    companion object {
        /**
         * DEMO DATA ONLY. The secret "JBSWY3DPEHPK3PXP" is the public
         * demo secret ("Hello!") used in TOTP documentation — not a real
         * account. Codes generated from it are real TOTP codes for that
         * demo secret, which is exactly what makes it useful for testing.
         */
        val demoAccounts = listOf(
            TotpAccount(1, "GitHub", "demo@krishna.dev", "JBSWY3DPEHPK3PXP",
                TotpAlgorithm.SHA1, 6, 30),
            TotpAccount(2, "Google", "demo@krishna.dev", "JBSWY3DPEHPK3PXP",
                TotpAlgorithm.SHA1, 6, 30),
        )
    }
}
