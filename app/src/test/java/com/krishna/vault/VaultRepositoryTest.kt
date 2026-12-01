package com.krishna.vault

import com.krishna.vault.data.model.Category
import com.krishna.vault.data.model.VaultItem
import com.krishna.vault.data.repository.InMemoryVaultRepository
import com.krishna.vault.domain.usecase.PasswordHealthUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultRepositoryTest {
    @Test fun `save and get by id round-trips`() = runTest {
        val repo = InMemoryVaultRepository(emptyList())
        val id = repo.save(VaultItem(title = "GitHub", username = "krishna", password = "S3cure!Pass"))
        assertEquals("GitHub", repo.getById(id)?.title)
    }
    @Test fun `delete removes the item`() = runTest {
        val repo = InMemoryVaultRepository(emptyList())
        val id = repo.save(VaultItem(title = "To delete", password = "x"))
        repo.delete(repo.getById(id)!!)
        assertNull(repo.getById(id))
    }
    @Test fun `search filters by title`() = runTest {
        val repo = InMemoryVaultRepository()
        val results = repo.search("github").first()
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { it.title.contains("github", ignoreCase = true) })
    }
    @Test fun `health check flags reused passwords`() {
        val items = listOf(
            VaultItem(1, "A", password = "same123!"),
            VaultItem(2, "B", password = "same123!"),
            VaultItem(3, "C", password = "Unique-Strong-Pass-99!"),
        )
        val health = PasswordHealthUseCase.check(items)
        assertEquals(com.krishna.vault.data.model.HealthStatus.REUSED, health[1])
        assertEquals(com.krishna.vault.data.model.HealthStatus.REUSED, health[2])
        assertEquals(com.krishna.vault.data.model.HealthStatus.OK, health[3])
    }
    @Test fun `health check flags weak passwords`() {
        val items = listOf(VaultItem(1, "A", password = "12345"))
        val health = PasswordHealthUseCase.check(items)
        assertEquals(com.krishna.vault.data.model.HealthStatus.WEAK, health[1])
    }
}
