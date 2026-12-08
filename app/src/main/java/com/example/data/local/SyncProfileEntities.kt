package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object SyncRecordStatus {
    const val LOCAL_ONLY = "LOCAL_ONLY"
    const val PENDING_SYNC = "PENDING_SYNC"
    const val PENDING_DELETE = "PENDING_DELETE"
    const val FAILED = "FAILED"
    const val SYNCED = "SYNCED"
    const val CONFLICT = "CONFLICT"
}

object SyncEntityType {
    const val TRANSACTION = "TRANSACTION"
    const val BUDGET = "BUDGET"
    const val DEBT = "DEBT"
    const val DEBT_PAYMENT = "DEBT_PAYMENT"
    const val GOAL = "GOAL"
    const val GOAL_CONTRIBUTION = "GOAL_CONTRIBUTION"
    const val SHOPPING_ITEM = "SHOPPING_ITEM"
}

/**
 * Tracks offline-vs-cloud ownership and sync status per record without altering legacy v2/v3 tables.
 * Existing rows without a sync_metadata entry are safely treated as LOCAL_ONLY ("local").
 */
@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val entityKey: String,
    val entityType: String,
    val entityId: String,
    val ownerProfileId: String,
    val syncStatus: String,
    val updatedAtMillis: Long,
    val lastSyncedAtMillis: Long? = null
) {
    companion object {
        fun key(entityType: String, entityId: String): String = "$entityType:$entityId"
    }
}

/**
 * Stores non-sensitive display & preference profile metadata locally per profile ("local" or UID).
 * Passwords, password hashes, and auth credentials are NEVER stored here.
 */
@Entity(tableName = "local_account_profile")
data class LocalAccountProfileEntity(
    @PrimaryKey val profileId: String,
    val displayName: String,
    val username: String? = null,
    val photoUri: String? = null,
    val currencyCode: String = "IDR",
    val notificationsEnabled: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
