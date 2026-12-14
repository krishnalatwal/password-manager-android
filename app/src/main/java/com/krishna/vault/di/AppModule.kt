package com.krishna.vault.di

import android.content.Context
import com.krishna.vault.core.security.CryptoManager
import com.krishna.vault.data.local.TotpDao
import com.krishna.vault.data.local.VaultDao
import com.krishna.vault.data.local.VaultDatabase
import com.krishna.vault.data.repository.InMemoryTotpRepository
import com.krishna.vault.data.repository.InMemoryVaultRepository
import com.krishna.vault.data.repository.RoomTotpRepository
import com.krishna.vault.data.repository.RoomVaultRepository
import com.krishna.vault.data.settings.SettingsStore
import com.krishna.vault.domain.repository.TotpRepository
import com.krishna.vault.domain.repository.VaultRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt was chosen over manual DI because the graph is small but
 * real (CryptoManager -> DB -> DAO -> Repository -> ViewModels) and
 * Hilt removes the boilerplate factory code. If Hilt feels heavy,
 * the same graph can be built by hand in VaultApplication — the
 * Repository interface is the seam, so nothing else changes.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun provideCryptoManager(@ApplicationContext context: Context) = CryptoManager(context)

    @Provides @Singleton
    fun provideSettingsStore(@ApplicationContext context: Context) = SettingsStore(context)

    @Provides @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        crypto: CryptoManager,
    ): VaultDatabase = VaultDatabase.getInstance(context, crypto)

    @Provides @Singleton
    fun provideDao(db: VaultDatabase): VaultDao = db.vaultDao()

    @Provides @Singleton
    fun provideRepository(dao: VaultDao): VaultRepository = RoomVaultRepository(dao)

    @Provides @Singleton
    fun provideTotpDao(db: VaultDatabase): TotpDao = db.totpDao()

    @Provides @Singleton
    fun provideTotpRepository(dao: TotpDao): TotpRepository = RoomTotpRepository(dao)

    /** Test / demo helper — not used by the app graph. */
    @Provides @Singleton
    fun provideDemoTotpRepository(): InMemoryTotpRepository = InMemoryTotpRepository()

    /** Test / demo helper — not used by the app graph. */
    @Provides @Singleton
    fun provideDemoRepository(): InMemoryVaultRepository = InMemoryVaultRepository()
}
