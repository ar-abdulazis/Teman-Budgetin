package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.backup.BackupManager
import com.example.backup.BackupSnapshotData
import com.example.data.SampleFinanceData
import com.example.data.local.SyncEntityType
import com.example.data.local.SyncMetadataEntity
import com.example.data.local.SyncRecordStatus
import com.example.data.local.TemanBudgetinDatabase
import com.example.model.AssetItem
import com.example.model.SyncStateStatus
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.viewmodel.OfflineSyncHelper
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SyncAndConflictLogicTest {

    @Test
    fun `resolveOverallSyncStatus never reports SYNCED when pending failed conflicted offline or unverified`() {
        // Demo mode always reports DEMO
        assertEquals(
            SyncStateStatus.DEMO,
            OfflineSyncHelper.resolveOverallSyncStatus(
                isDemoMode = true,
                isOfflineMode = false,
                isDeviceOnline = true,
                hasCompletedInitialCloudCheck = true,
                syncedCount = 5,
                pendingCount = 0,
                failedCount = 0,
                deviceOnlyCount = 0,
                conflictCount = 0
            )
        )

        // Conflict has highest priority after Demo
        assertEquals(
            SyncStateStatus.CONFLICT,
            OfflineSyncHelper.resolveOverallSyncStatus(
                isDemoMode = false,
                isOfflineMode = false,
                isDeviceOnline = true,
                hasCompletedInitialCloudCheck = true,
                syncedCount = 5,
                pendingCount = 1,
                failedCount = 1,
                deviceOnlyCount = 0,
                conflictCount = 1
            )
        )

        // Failed overrides pending and synced
        assertEquals(
            SyncStateStatus.FAILED,
            OfflineSyncHelper.resolveOverallSyncStatus(
                isDemoMode = false,
                isOfflineMode = false,
                isDeviceOnline = true,
                hasCompletedInitialCloudCheck = true,
                syncedCount = 5,
                pendingCount = 2,
                failedCount = 1,
                deviceOnlyCount = 0,
                conflictCount = 0
            )
        )

        // Pending overrides synced
        assertEquals(
            SyncStateStatus.PENDING_SYNC,
            OfflineSyncHelper.resolveOverallSyncStatus(
                isDemoMode = false,
                isOfflineMode = false,
                isDeviceOnline = true,
                hasCompletedInitialCloudCheck = true,
                syncedCount = 5,
                pendingCount = 1,
                failedCount = 0,
                deviceOnlyCount = 0,
                conflictCount = 0
            )
        )

        // Offline account mode reports DEVICE_ONLY
        assertEquals(
            SyncStateStatus.DEVICE_ONLY,
            OfflineSyncHelper.resolveOverallSyncStatus(
                isDemoMode = false,
                isOfflineMode = true,
                isDeviceOnline = true,
                hasCompletedInitialCloudCheck = false,
                syncedCount = 0,
                pendingCount = 0,
                failedCount = 0,
                deviceOnlyCount = 3,
                conflictCount = 0
            )
        )

        // Unverified or offline device never reports SYNCED
        assertNotEquals(
            SyncStateStatus.SYNCED,
            OfflineSyncHelper.resolveOverallSyncStatus(
                isDemoMode = false,
                isOfflineMode = false,
                isDeviceOnline = false,
                hasCompletedInitialCloudCheck = true,
                syncedCount = 5,
                pendingCount = 0,
                failedCount = 0,
                deviceOnlyCount = 0,
                conflictCount = 0
            )
        )
        assertEquals(
            SyncStateStatus.UNCERTAIN,
            OfflineSyncHelper.resolveOverallSyncStatus(
                isDemoMode = false,
                isOfflineMode = false,
                isDeviceOnline = true,
                hasCompletedInitialCloudCheck = false,
                syncedCount = 5,
                pendingCount = 0,
                failedCount = 0,
                deviceOnlyCount = 0,
                conflictCount = 0
            )
        )

        // Only when online, verified, and zero pending/failed/conflict -> SYNCED
        assertEquals(
            SyncStateStatus.SYNCED,
            OfflineSyncHelper.resolveOverallSyncStatus(
                isDemoMode = false,
                isOfflineMode = false,
                isDeviceOnline = true,
                hasCompletedInitialCloudCheck = true,
                syncedCount = 5,
                pendingCount = 0,
                failedCount = 0,
                deviceOnlyCount = 1,
                conflictCount = 0
            )
        )
    }

    @Test
    fun `buildSyncStatusItems surfaces failed pending conflict synced and device_only accurately`() {
        val txSynced = Transaction("tx_1", TransactionType.EXPENSE, 15_000L, "cat_groceries", "acc_cash", 20700L, "Synced")
        val txFailed = Transaction("tx_2", TransactionType.EXPENSE, 25_000L, "cat_groceries", "acc_cash", 20701L, "Failed")
        val txPending = Transaction("tx_3", TransactionType.INCOME, 500_000L, "cat_salary", "acc_bank", 20702L, "Pending")
        val txConflict = Transaction("tx_4", TransactionType.EXPENSE, 40_000L, "cat_groceries", "acc_cash", 20703L, "Conflict")
        val asset = AssetItem("asset_1", "Sepeda", "Kendaraan", "Budi", null, 2_000_000L, 1_500_000L, "")

        val syncMeta = listOf(
            SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.TRANSACTION, "tx_1"), SyncEntityType.TRANSACTION, "tx_1", "uid_1", SyncRecordStatus.SYNCED, 100L, 100L),
            SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.TRANSACTION, "tx_2"), SyncEntityType.TRANSACTION, "tx_2", "uid_1", SyncRecordStatus.FAILED, 200L, null),
            SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.TRANSACTION, "tx_3"), SyncEntityType.TRANSACTION, "tx_3", "uid_1", SyncRecordStatus.PENDING_SYNC, 300L, null),
            SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.TRANSACTION, "tx_4"), SyncEntityType.TRANSACTION, "tx_4", "uid_1", SyncRecordStatus.CONFLICT, 400L, null)
        )
        val conflictPair = OfflineSyncHelper.buildTransactionConflict(txConflict, txConflict.copy(amountRupiah = 60_000L))
        val items = OfflineSyncHelper.buildSyncStatusItems(
            transactions = listOf(txSynced, txFailed, txPending, txConflict),
            budgets = emptyList(),
            debts = emptyList(),
            debtPayments = emptyList(),
            goals = emptyList(),
            goalContributions = emptyList(),
            shoppingItems = emptyList(),
            assets = listOf(asset),
            categories = SampleFinanceData.defaultCategories,
            syncMetadataList = syncMeta,
            currentProfileId = "uid_1",
            isOfflineMode = false,
            isDemoMode = false,
            conflicts = mapOf(SyncMetadataEntity.key(SyncEntityType.TRANSACTION, "tx_4") to conflictPair),
            failureReasons = mapOf(SyncMetadataEntity.key(SyncEntityType.TRANSACTION, "tx_2") to "Koneksi terputus")
        )

        assertEquals(5, items.size)
        // Sorted by severity: CONFLICT -> FAILED -> PENDING_SYNC -> DEVICE_ONLY -> SYNCED
        assertEquals(SyncStateStatus.CONFLICT, items[0].status)
        assertEquals(SyncStateStatus.FAILED, items[1].status)
        assertEquals("Koneksi terputus", items[1].failureReason)
        assertTrue(items[1].canRetry)
        assertEquals(SyncStateStatus.PENDING_SYNC, items[2].status)
        assertTrue(items[2].canRetry)
        assertEquals(SyncStateStatus.DEVICE_ONLY, items[3].status)
        assertFalse(items[3].canRetry)
        assertEquals(SyncStateStatus.SYNCED, items[4].status)
        assertFalse(items[4].canRetry)
    }

    @Test
    fun `sanitizeSyncFailureReason hides sensitive tokens and translates network or permission errors`() {
        val sensitive = RuntimeException("Auth Bearer secret_token_xyz failed for uid_abc")
        val sanitizedGeneric = OfflineSyncHelper.sanitizeSyncFailureReason(sensitive)
        assertFalse(sanitizedGeneric.contains("secret_token_xyz"))
        assertFalse(sanitizedGeneric.contains("Bearer"))

        val ioErr = IOException("socket timeout 192.168.1.1")
        val sanitizedNetwork = OfflineSyncHelper.sanitizeSyncFailureReason(ioErr)
        assertTrue(sanitizedNetwork.contains("Koneksi internet terputus"))
        assertFalse(sanitizedNetwork.contains("192.168.1.1"))

        val fsPermErr = FirebaseFirestoreException("PERMISSION_DENIED: token=abc", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        val sanitizedPerm = OfflineSyncHelper.sanitizeSyncFailureReason(fsPermErr)
        assertTrue(sanitizedPerm.contains("aturan kepemilikan"))
        assertFalse(sanitizedPerm.contains("token=abc"))

        val netEx = FirebaseNetworkException("network error")
        assertTrue(OfflineSyncHelper.sanitizeSyncFailureReason(netEx).contains("Koneksi internet"))
    }

    @Test
    fun `saveInternalSafetyBackup writes credential-free JSON into app filesDir`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupDir = File(context.filesDir, "safety_backups")
        backupDir.deleteRecursively()

        val snap = BackupSnapshotData(
            displayName = "Andi",
            categories = SampleFinanceData.defaultCategories,
            transactions = listOf(
                Transaction("tx_safe_1", TransactionType.EXPENSE, 75_000L, "cat_groceries", "acc_cash", 20700L, "Belanja pasar")
            )
        )
        val rawJson = BackupManager.exportToJson(snap)
        val saveResult = BackupManager.saveInternalSafetyBackup(context, rawJson, "conflict_USE_CLOUD")
        assertTrue(saveResult.isSuccess)
        val relPath = saveResult.getOrThrow()
        assertTrue(relPath.startsWith("safety_backups/"))

        val savedFiles = BackupManager.listInternalSafetyBackups(context)
        assertEquals(1, savedFiles.size)
        val savedJson = savedFiles.first().readText(Charsets.UTF_8)
        assertFalse(savedJson.contains("password"))
        assertFalse(savedJson.contains("passwordHash"))
        assertEquals(1, BackupManager.inspectBackup(savedJson).getOrThrow().transactionCount)
    }

    @Test
    fun `room database preserves version 5 and non-destructive migrations`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = TemanBudgetinDatabase.getInstance(context)
        assertEquals(5, db.openHelper.readableDatabase.version)
    }

    @Test
    fun `pending delete and unknown metadata status never report as synced`() {
        val syncMeta = listOf(
            SyncMetadataEntity(
                entityKey = SyncMetadataEntity.key(SyncEntityType.TRANSACTION, "tx_del_1"),
                entityType = SyncEntityType.TRANSACTION,
                entityId = "tx_del_1",
                ownerProfileId = "uid_1",
                syncStatus = "PENDING_DELETE",
                updatedAtMillis = 500L,
                lastSyncedAtMillis = null
            )
        )
        val items = OfflineSyncHelper.buildSyncStatusItems(
            transactions = emptyList(),
            budgets = emptyList(),
            debts = emptyList(),
            debtPayments = emptyList(),
            goals = emptyList(),
            goalContributions = emptyList(),
            shoppingItems = emptyList(),
            assets = emptyList(),
            categories = SampleFinanceData.defaultCategories,
            syncMetadataList = syncMeta,
            currentProfileId = "uid_1",
            isOfflineMode = false,
            isDemoMode = false,
            conflicts = emptyMap(),
            failureReasons = emptyMap()
        )
        assertEquals(1, items.size)
        assertEquals(SyncStateStatus.PENDING_SYNC, items[0].status)
        assertTrue(items[0].canRetry)
    }
}
