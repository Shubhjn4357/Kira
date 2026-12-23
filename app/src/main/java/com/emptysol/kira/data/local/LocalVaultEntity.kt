package com.emptysol.kira.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_records")
data class LocalVaultEntity(
    @PrimaryKey val clientKey: String,
    val userId: String,
    val kind: String, // NFC, BLE, WIFI, NOTE
    val title: String,
    val subtitle: String,
    val identifier: String,
    val details: String,
    val signalDbm: Int? = null,
    val syncState: String, // SYNCED, PENDING_UPLOAD, PENDING_DELETE
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)
