package com.krishna.vault.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import com.krishna.vault.core.security.CryptoManager

@Database(entities = [VaultItemEntity::class], version = 1, exportSchema = false)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun vaultDao(): VaultDao

    companion object {
        @Volatile private var INSTANCE: VaultDatabase? = null

        /** Opens the Room DB through SQLCipher so the file on disk is encrypted. */
        fun getInstance(context: Context, crypto: CryptoManager): VaultDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VaultDatabase::class.java, "vault.db",
                )
                    .openHelperFactory(crypto.supportFactory())
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
    }
}
