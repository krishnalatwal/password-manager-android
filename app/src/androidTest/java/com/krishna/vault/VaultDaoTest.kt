package com.krishna.vault

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.krishna.vault.data.local.VaultDatabase
import com.krishna.vault.data.local.VaultItemEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test — requires an emulator or device.
 * NOTE: this builds the database WITHOUT SQLCipher (in-memory Room),
 * so it tests the DAO logic, not the encryption layer. The encryption
 * layer must be tested on a real device with the SQLCipher factory.
 */
@RunWith(AndroidJUnit4::class)
class VaultDaoTest {
    private lateinit var db: VaultDatabase

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            VaultDatabase::class.java,
        ).build()
    }
    @After fun teardown() { db.close() }

    @Test fun insertAndRead() = runTest {
        db.vaultDao().insert(VaultItemEntity(title = "GitHub", username = "krishna"))
        assertEquals(1, db.vaultDao().count())
        assertEquals("GitHub", db.vaultDao().observeAll().first().first().title)
    }
}
