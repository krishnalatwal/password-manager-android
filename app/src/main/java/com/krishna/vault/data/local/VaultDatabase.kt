package com.krishna.vault.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.krishna.vault.core.security.CryptoManager

/**
 * Database v2 (was v1): adds the totp_accounts table and the optional
 * TOTP columns on vault_items, so a login can carry its own code.
 * Migration is explicit — no destructive fallback — so existing vaults
 * survive the upgrade.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE vault_items ADD COLUMN totpSecret TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE vault_items ADD COLUMN totpIssuer TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE vault_items ADD COLUMN totpAlgorithm TEXT NOT NULL DEFAULT 'SHA1'")
        db.execSQL("ALTER TABLE vault_items ADD COLUMN totpDigits INTEGER NOT NULL DEFAULT 6")
        db.execSQL("ALTER TABLE vault_items ADD COLUMN totpPeriod INTEGER NOT NULL DEFAULT 30")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS totp_accounts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "issuer TEXT NOT NULL, accountName TEXT NOT NULL, secret TEXT NOT NULL, " +
                "algorithm TEXT NOT NULL DEFAULT 'SHA1', digits INTEGER NOT NULL DEFAULT 6, " +
                "period INTEGER NOT NULL DEFAULT 30, linkedVaultItemId INTEGER, " +
                "createdAt INTEGER NOT NULL DEFAULT 0)"
        )
    }
}

@Database(entities = [VaultItemEntity::class, TotpAccountEntity::class], version = 2, exportSchema = false)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun vaultDao(): VaultDao
    abstract fun totpDao(): TotpDao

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
                    .addMigrations(MIGRATION_1_2)
                    .build().also { INSTANCE = it }
            }
    }
}
