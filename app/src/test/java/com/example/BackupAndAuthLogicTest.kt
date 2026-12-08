package com.example

import com.example.backup.BackupManager
import com.example.backup.BackupSnapshotData
import com.example.data.SampleFinanceData
import com.example.data.local.SyncEntityType
import com.example.data.local.SyncMetadataEntity
import com.example.data.local.SyncRecordStatus
import com.example.data.remote.UsernameAuthPolicy
import com.example.model.AssetItem
import com.example.model.BudgetItem
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.GoalItem
import com.example.model.ShoppingItem
import com.example.model.ShoppingPeriod
import com.example.model.ThemePreference
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.viewmodel.OfflineSyncHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupAndAuthLogicTest {

    @Test
    fun `username policy normalizes case-insensitively and validates securely`() {
        assertEquals("budi.santoso_1", UsernameAuthPolicy.normalizeUsername("  Budi.Santoso_1 "))
        assertNull(UsernameAuthPolicy.validateUsername("Budi.Santoso_1"))
        assertNotNull(UsernameAuthPolicy.validateUsername("ab"))
        assertNotNull(UsernameAuthPolicy.validateUsername("user name!"))

        assertNull(UsernameAuthPolicy.validatePassword("Aman1234"))
        assertNotNull(UsernameAuthPolicy.validatePassword("pendek"))
        assertNotNull(UsernameAuthPolicy.validatePassword("12345678"))

        assertFalse(UsernameAuthPolicy.IS_USERNAME_BACKEND_CONFIGURED)
    }

    @Test
    fun `backup export excludes credentials and deduplicates on merge`() {
        val tx1 = Transaction(
            id = "tx_1",
            type = TransactionType.EXPENSE,
            amountRupiah = 50_000L,
            categoryId = "cat_groceries",
            accountId = "acc_cash",
            dateEpochDay = 20700L,
            note = "Sayur"
        )
        val tx2 = Transaction(
            id = "tx_2_new",
            type = TransactionType.INCOME,
            amountRupiah = 2_000_000L,
            categoryId = "cat_salary",
            accountId = "acc_bank",
            dateEpochDay = 20701L,
            note = "Bonus"
        )
        val snap = BackupSnapshotData(
            displayName = "Sari",
            currencyCode = "IDR",
            themePreference = ThemePreference.DARK,
            notificationsEnabled = true,
            categories = SampleFinanceData.defaultCategories,
            transactions = listOf(tx1, tx2),
            budgets = listOf(BudgetItem("bgt_1", "cat_groceries", 1_000_000L)),
            debts = listOf(DebtItem("d_1", DebtKind.DEBT, "Koperasi", 500_000L, null, "Bulanan", "")),
            debtPayments = emptyList(),
            goals = listOf(GoalItem("g_1", "Darurat", "Tabungan", 5_000_000L, null)),
            goalContributions = emptyList(),
            shoppingItems = listOf(ShoppingItem("s_1", "Minyak", "1L", 20_000L, "cat_groceries", ShoppingPeriod.WEEKLY, isPurchased = false)),
            assets = listOf(AssetItem("a_1", "Motor", "Kendaraan", "Sari", null, 12_000_000L, 9_000_000L, "")),
            resetLogs = emptyList()
        )

        val json = BackupManager.exportToJson(snap)
        assertFalse(json.contains("password"))
        assertFalse(json.contains("passwordHash"))
        assertFalse(json.contains("token"))

        val summary = BackupManager.inspectBackup(json).getOrThrow()
        assertEquals(2, summary.transactionCount)
        assertEquals(1, summary.assetCount)

        val parsed = BackupManager.parseFromJson(json).getOrThrow()
        // Same fingerprint under a different ID should still count as duplicate
        val duplicateWithDiffId = tx1.copy(id = "tx_diff_id")
        val (toInsert, skipped) = BackupManager.deduplicateTransactionsForMerge(
            existing = listOf(duplicateWithDiffId),
            incoming = parsed.transactions
        )
        assertEquals(1, skipped)
        assertEquals(1, toInsert.size)
        assertEquals("tx_2_new", toInsert.first().id)
    }

    @Test
    fun `offline sync helper computes merge summary and detects non-destructive conflicts`() {
        val txLocal = Transaction(
            id = "tx_same_id",
            type = TransactionType.EXPENSE,
            amountRupiah = 120_000L,
            categoryId = "cat_groceries",
            accountId = "acc_cash",
            dateEpochDay = 20700L,
            note = "Versi lokal"
        )
        val txCloudModified = txLocal.copy(amountRupiah = 150_000L, note = "Versi cloud")

        assertFalse(OfflineSyncHelper.areTransactionsContentEqual(txLocal, txCloudModified))
        assertTrue(OfflineSyncHelper.areTransactionsContentEqual(txLocal, txLocal.copy()))

        val conflict = OfflineSyncHelper.buildTransactionConflict(txLocal, txCloudModified)
        assertEquals("TRANSACTION", conflict.conflictItem.entityType)
        assertEquals("tx_same_id", conflict.conflictItem.entityId)
        assertTrue(conflict.conflictItem.localSummary.contains("Versi lokal"))
        assertTrue(conflict.conflictItem.cloudSummary.contains("Versi cloud"))

        val syncList = listOf(
            SyncMetadataEntity(
                entityKey = SyncMetadataEntity.key(SyncEntityType.TRANSACTION, "tx_same_id"),
                entityType = SyncEntityType.TRANSACTION,
                entityId = "tx_same_id",
                ownerProfileId = "local",
                syncStatus = SyncRecordStatus.LOCAL_ONLY,
                updatedAtMillis = 1700000000000L
            )
        )
        val summary = OfflineSyncHelper.computePendingLocalMergeSummary(
            localData = com.example.viewmodel.LocalDataSnapshot(
                transactions = listOf(txLocal),
                budgets = emptyList(),
                debts = emptyList(),
                debtPayments = emptyList(),
                goals = emptyList(),
                goalContributions = emptyList(),
                shoppingItems = emptyList()
            ),
            syncMetadataList = syncList
        )
        assertEquals(1, summary.transactionCount)
        assertEquals(1, summary.totalCount)
    }
}
