package com.emptysol.kira.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalVaultDao {
    @Query("SELECT * FROM vault_records WHERE userId = :userId AND syncState != 'PENDING_DELETE' ORDER BY updatedAtEpochMs DESC")
    fun observeVisible(userId: String): Flow<List<LocalVaultEntity>>

    @Query("SELECT * FROM vault_records WHERE userId = :userId AND syncState != 'SYNCED'")
    suspend fun getPendingSync(userId: String): List<LocalVaultEntity>

    @Query("SELECT COUNT(*) FROM vault_records WHERE userId = :userId AND syncState != 'SYNCED'")
    fun observePendingCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LocalVaultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<LocalVaultEntity>)

    @Query("SELECT * FROM vault_records WHERE clientKey = :clientKey LIMIT 1")
    suspend fun getByKey(clientKey: String): LocalVaultEntity?

    @Query("UPDATE vault_records SET syncState = :state WHERE clientKey = :clientKey")
    suspend fun updateSyncState(clientKey: String, state: String)

    @Query("DELETE FROM vault_records WHERE clientKey = :clientKey")
    suspend fun hardDelete(clientKey: String)
}
