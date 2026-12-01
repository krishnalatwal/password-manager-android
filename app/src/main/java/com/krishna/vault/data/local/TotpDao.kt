package com.krishna.vault.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TotpDao {
    @Query("SELECT * FROM totp_accounts ORDER BY issuer ASC, accountName ASC")
    fun observeAll(): Flow<List<TotpAccountEntity>>

    @Query("SELECT * FROM totp_accounts WHERE id = :id")
    suspend fun getById(id: Long): TotpAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TotpAccountEntity): Long

    @Update
    suspend fun update(item: TotpAccountEntity)

    @Delete
    suspend fun delete(item: TotpAccountEntity)

    @Query("DELETE FROM totp_accounts")
    suspend fun deleteAll()
}
