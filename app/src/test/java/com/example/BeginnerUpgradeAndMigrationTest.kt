package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.backup.BackupManager
import com.example.calculation.DateUtils
import com.example.calculation.FinanceCalculator
import com.example.calculation.RuleAnalysisCalculator
import com.example.data.SampleFinanceData
import com.example.data.local.FinanceRepository
import com.example.data.local.TemanBudgetinDatabase
import com.example.backup.BackupSnapshotData
import com.example.model.BudgetItem
import com.example.model.Category
import com.example.model.CategoryClassification
import com.example.model.DashboardFilterCriteria
import com.example.model.DateRange
import com.example.model.EssentialFilter
import com.example.model.NotificationDigestFrequency
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.model.UserProfileState
import com.example.notifications.SpendingNotificationManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BeginnerUpgradeAndMigrationTest {

    @Test
    fun `migration 6 to 7 preserves user data sets built-in classifications only and leaves custom categories unspecified`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_v6_to_v7_migration_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        val helper = object : SQLiteOpenHelper(context, dbName, null, 6) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL("CREATE TABLE `transactions` (`id` TEXT NOT NULL PRIMARY KEY, `type` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `isRecurring` INTEGER NOT NULL, `recurrenceFrequency` TEXT, `nextDueEpochDay` INTEGER, `createdAtMillis` INTEGER NOT NULL, `walletAllocationStatus` TEXT NOT NULL DEFAULT 'UNALLOCATED')")
                db.execSQL("CREATE TABLE `budgets` (`id` TEXT NOT NULL PRIMARY KEY, `categoryId` TEXT NOT NULL, `limitRupiah` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `debts` (`id` TEXT NOT NULL PRIMARY KEY, `kind` TEXT NOT NULL, `partyName` TEXT NOT NULL, `initialPrincipalRupiah` INTEGER NOT NULL, `dueDateEpochDay` INTEGER, `scheduleLabel` TEXT NOT NULL, `note` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `debt_payments` (`id` TEXT NOT NULL PRIMARY KEY, `debtId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `paidDateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `interestOrFeeRupiah` INTEGER NOT NULL DEFAULT 0, `walletId` TEXT)")
                db.execSQL("CREATE TABLE `goals` (`id` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL, `categoryLabel` TEXT NOT NULL, `targetRupiah` INTEGER NOT NULL, `targetDateEpochDay` INTEGER)")
                db.execSQL("CREATE TABLE `goal_contributions` (`id` TEXT NOT NULL PRIMARY KEY, `goalId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `shopping_items` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `quantityLabel` TEXT NOT NULL, `estimatedPriceRupiah` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, `period` TEXT NOT NULL, `isPurchased` INTEGER NOT NULL, `convertedTransactionId` TEXT, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `categories` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `colorHex` INTEGER NOT NULL, `iconKey` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `isBuiltIn` INTEGER NOT NULL, `incomeRole` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `debt_metadata` (`debtId` TEXT NOT NULL PRIMARY KEY, `priority` TEXT NOT NULL, `monthlyInterestPercent` REAL, `latePenaltyRupiah` INTEGER, `minimumPaymentRupiah` INTEGER, `sourceWalletId` TEXT, `disbursementTxId` TEXT)")
                db.execSQL("CREATE TABLE `transaction_metadata` (`txId` TEXT NOT NULL PRIMARY KEY, `nature` TEXT NOT NULL, `linkedDebtId` TEXT, `linkedGoalId` TEXT, `linkedTransferId` TEXT)")
                db.execSQL("CREATE TABLE `assets` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `categoryLabel` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `purchaseDateEpochDay` INTEGER, `purchasePriceRupiah` INTEGER NOT NULL, `currentEstimatedValueRupiah` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `reset_logs` (`id` TEXT NOT NULL PRIMARY KEY, `scope` TEXT NOT NULL, `periodLabel` TEXT NOT NULL, `deletedCount` INTEGER NOT NULL, `totalAmountRupiah` INTEGER NOT NULL, `snapshotJson` TEXT NOT NULL, `wasUndone` INTEGER NOT NULL, `isDemoLog` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `sync_metadata` (`entityKey` TEXT NOT NULL PRIMARY KEY, `entityType` TEXT NOT NULL, `entityId` TEXT NOT NULL, `ownerProfileId` TEXT NOT NULL, `syncStatus` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, `lastSyncedAtMillis` INTEGER)")
                db.execSQL("CREATE TABLE `local_account_profile` (`profileId` TEXT NOT NULL PRIMARY KEY, `displayName` TEXT NOT NULL, `username` TEXT, `photoUri` TEXT, `currencyCode` TEXT NOT NULL, `notificationsEnabled` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `wallets` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `walletType` TEXT NOT NULL, `initialBalanceRupiah` INTEGER NOT NULL, `initialBalanceDateEpochDay` INTEGER NOT NULL, `ownerName` TEXT NOT NULL, `note` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `isBuiltIn` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL, `lastActualBalanceRupiah` INTEGER, `lastReconciledEpochDay` INTEGER, `lastReconciledAtMillis` INTEGER)")
                db.execSQL("CREATE TABLE `wallet_transfers` (`id` TEXT NOT NULL PRIMARY KEY, `fromWalletId` TEXT NOT NULL, `toWalletId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `feeRupiah` INTEGER NOT NULL DEFAULT 0, `feeTransactionId` TEXT, `linkedGoalId` TEXT)")
                db.execSQL("CREATE TABLE `goal_allocations` (`id` TEXT NOT NULL PRIMARY KEY, `goalId` TEXT NOT NULL, `walletId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `goal_usages` (`id` TEXT NOT NULL PRIMARY KEY, `goalId` TEXT NOT NULL, `walletId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `linkedTransactionId` TEXT, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `wallet_reconciliations` (`id` TEXT NOT NULL PRIMARY KEY, `walletId` TEXT NOT NULL, `ledgerBalanceRupiah` INTEGER NOT NULL, `actualBalanceRupiah` INTEGER NOT NULL, `discrepancyRupiah` INTEGER NOT NULL, `reason` TEXT NOT NULL, `adjustmentTransactionId` TEXT, `checkedDateEpochDay` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `zakat_settings` (`id` TEXT NOT NULL PRIMARY KEY, `isEnabled` INTEGER NOT NULL, `nisabAnnualRupiah` INTEGER NOT NULL, `nisabReferenceYear` INTEGER NOT NULL, `nisabSourceLabel` TEXT NOT NULL, `nisabSourceUrl` TEXT NOT NULL, `nisabUpdatedEpochDay` INTEGER, `isNisabVerified` INTEGER NOT NULL, `salaryCategoryIdsJson` TEXT NOT NULL, `virtualEarmarkedRupiah` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `investment_accounts` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `providerName` TEXT NOT NULL, `instrumentType` TEXT NOT NULL, `note` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `investment_transactions` (`id` TEXT NOT NULL PRIMARY KEY, `investmentAccountId` TEXT NOT NULL, `walletId` TEXT NOT NULL, `kind` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `feeRupiah` INTEGER NOT NULL, `feeTransactionId` TEXT, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `investment_valuations` (`id` TEXT NOT NULL PRIMARY KEY, `investmentAccountId` TEXT NOT NULL, `valuationRupiah` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `sourceNote` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")

                db.execSQL("INSERT INTO `categories` VALUES ('cat_groceries', 'Belanja Harian', 'EXPENSE', 4279070728, 'shopping_cart', 0, 1, 'REGULAR_INCOME')")
                db.execSQL("INSERT INTO `categories` VALUES ('cat_dining', 'Makan di Luar', 'EXPENSE', 4292434438, 'restaurant', 0, 1, 'REGULAR_INCOME')")
                db.execSQL("INSERT INTO `categories` VALUES ('cat_custom_legacy', 'Koleksi Hobi Lama', 'EXPENSE', 4280484331, 'receipt', 0, 0, 'REGULAR_INCOME')")
                db.execSQL("INSERT INTO `transactions` VALUES ('tx_v6_1', 'EXPENSE', 150000, 'cat_custom_legacy', 'acc_cash', 20210, 'Transaksi lama', 0, NULL, NULL, 1000, 'ALLOCATED')")
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.close()

        val roomDb = Room.databaseBuilder(context, TemanBudgetinDatabase::class.java, dbName)
            .addMigrations(TemanBudgetinDatabase.MIGRATION_6_7)
            .allowMainThreadQueries()
            .build()

        try {
            assertEquals(7, roomDb.openHelper.readableDatabase.version)
            val repo = FinanceRepository(roomDb)
            val categories = repo.localCategories.first()
            val groceries = categories.first { it.id == "cat_groceries" }
            val dining = categories.first { it.id == "cat_dining" }
            val customLegacy = categories.first { it.id == "cat_custom_legacy" }

            assertEquals(CategoryClassification.ESSENTIAL, groceries.classification)
            assertTrue(groceries.isDeletionProtected)
            assertEquals(CategoryClassification.NON_ESSENTIAL, dining.classification)
            assertFalse(dining.isDeletionProtected)
            // Crucial guarantee: legacy custom categories are NOT auto-tagged
            assertEquals(CategoryClassification.UNSPECIFIED, customLegacy.classification)

            val txs = repo.localTransactions.first()
            assertEquals(1, txs.size)
            assertEquals(150_000L, txs.first().amountRupiah)
            assertEquals("cat_custom_legacy", txs.first().categoryId)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `built-in essential categories cannot be deleted while custom categories can be deleted and transactions assigned safely`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TemanBudgetinDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = FinanceRepository(db)
            repo.ensureDefaultCategoriesSeeded()

            val customCat = Category(
                id = "cat_custom_del",
                name = "Hobi Fotografi",
                type = TransactionType.EXPENSE,
                colorHex = 0xFF0284C7L,
                iconKey = "receipt",
                isBuiltIn = false,
                classification = CategoryClassification.NON_ESSENTIAL
            )
            repo.upsertCategory(customCat)

            val tx = Transaction(
                id = "tx_legacy_cat",
                type = TransactionType.EXPENSE,
                amountRupiah = 200_000L,
                categoryId = "cat_custom_del",
                accountId = "acc_cash",
                dateEpochDay = 20220L,
                note = "Lensa",
                isWalletAllocated = true
            )
            repo.upsertTransaction(tx)

            // Built-in essential category MUST be protected from deletion
            assertFalse(repo.deleteCategory("cat_groceries"))
            assertTrue(repo.localCategories.first().any { it.id == "cat_groceries" })

            // Custom category CAN be deleted while preserving historical transaction
            assertTrue(repo.deleteCategory("cat_custom_del"))
            val catsAfterDelete = repo.localCategories.first()
            assertFalse(catsAfterDelete.any { it.id == "cat_custom_del" })

            val txsAfterDelete = repo.localTransactions.first()
            assertEquals(1, txsAfterDelete.size)
            assertTrue(
                FinanceCalculator.isUncategorizedTransaction(
                    txsAfterDelete.first(),
                    catsAfterDelete.associateBy { it.id }
                )
            )

            // Quick category assignment updates ONLY categoryId
            repo.assignTransactionCategory("tx_legacy_cat", "cat_dining")
            val reassigned = repo.localTransactions.first().first { it.id == "tx_legacy_cat" }
            assertEquals("cat_dining", reassigned.categoryId)
            assertEquals(200_000L, reassigned.amountRupiah)
            assertEquals("acc_cash", reassigned.accountId)
            assertEquals(20220L, reassigned.dateEpochDay)
        } finally {
            db.close()
        }
    }

    @Test
    fun `dashboard criteria filtering and essential breakdown work consistently across wallets categories and types`() {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 15)
        val categories = SampleFinanceData.defaultCategories + Category(
            id = "cat_custom_unspec",
            name = "Custom Lama",
            type = TransactionType.EXPENSE,
            colorHex = 0xFF0F766EL,
            iconKey = "receipt",
            isBuiltIn = false,
            classification = CategoryClassification.UNSPECIFIED
        )
        val txs = listOf(
            Transaction("tx_inc", TransactionType.INCOME, 5_000_000L, "cat_salary", "acc_bank", today, "Gaji", isWalletAllocated = true),
            Transaction("tx_ess", TransactionType.EXPENSE, 600_000L, "cat_groceries", "acc_cash", today, "Beras", isWalletAllocated = true),
            Transaction("tx_non", TransactionType.EXPENSE, 200_000L, "cat_dining", "acc_ewallet", today, "Kopi", isWalletAllocated = true),
            Transaction("tx_unspec", TransactionType.EXPENSE, 100_000L, "cat_custom_unspec", "acc_cash", today, "Lain", isWalletAllocated = true),
            Transaction("tx_uncat", TransactionType.EXPENSE, 50_000L, "missing_cat_id", "acc_cash", today, "Tanpa kategori", isWalletAllocated = true)
        )

        val fullSummary = FinanceCalculator.calculateDashboardSummary(
            transactions = txs,
            categories = categories,
            budgets = emptyList(),
            goals = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(today, today),
            referenceDay = today
        )
        assertEquals(600_000L, fullSummary.essentialBreakdown.essentialRupiah)
        assertEquals(200_000L, fullSummary.essentialBreakdown.nonEssentialRupiah)
        assertEquals(100_000L, fullSummary.essentialBreakdown.unspecifiedCategoryRupiah)
        assertEquals(50_000L, fullSummary.essentialBreakdown.uncategorizedExpenseRupiah)
        assertEquals(1, fullSummary.essentialBreakdown.unspecifiedCategoryCount)
        assertEquals(1, fullSummary.essentialBreakdown.uncategorizedCount)
        assertTrue(fullSummary.essentialBreakdown.hasNeedsAttention)
        assertTrue(fullSummary.expenseSlices.any { it.categoryName == "Belum dikategorikan" })

        // Filter by wallet + non-essential
        val filtered = FinanceCalculator.calculateDashboardSummary(
            transactions = txs,
            categories = categories,
            budgets = emptyList(),
            goals = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(today, today),
            referenceDay = today,
            filterCriteria = DashboardFilterCriteria(
                timeFilter = TimeFilter.MONTHLY,
                walletId = "acc_ewallet",
                essentialFilter = EssentialFilter.NON_ESSENTIAL
            )
        )
        assertEquals(0L, filtered.totalIncome)
        assertEquals(200_000L, filtered.totalExpense)
        assertEquals(1, filtered.filteredTransactions.size)
        assertEquals(2, filtered.activeFilterCount)

        // Filter by uncategorized filter ID
        val uncatOnly = FinanceCalculator.filterTransactionsWithCriteria(
            transactions = txs,
            categories = categories,
            criteria = DashboardFilterCriteria(
                timeFilter = TimeFilter.MONTHLY,
                categoryIds = setOf(FinanceCalculator.UNCATEGORIZED_CATEGORY_FILTER_ID)
            ),
            referenceDay = today
        )
        assertEquals(1, uncatOnly.size)
        assertEquals("tx_uncat", uncatOnly.first().id)
    }

    @Test
    fun `rule analysis non-essential insights use neutral tone and honor insufficient data guard`() {
        val prevDay = DateUtils.epochDayForYearMonthDay(2026, 10, 10)
        val currDay = DateUtils.epochDayForYearMonthDay(2026, 11, 10)
        val categories = SampleFinanceData.defaultCategories

        // Insufficient data when previous period has no records
        val currentOnlyReport = RuleAnalysisCalculator.analyze(
            transactions = listOf(
                Transaction("tx1", TransactionType.EXPENSE, 100_000L, "cat_dining", "acc_cash", currDay, "Kopi 1"),
                Transaction("tx2", TransactionType.EXPENSE, 120_000L, "cat_dining", "acc_cash", currDay, "Kopi 2")
            ),
            categories = categories,
            budgets = emptyList(),
            debts = emptyList(),
            debtPayments = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(currDay, currDay),
            referenceDay = currDay
        )
        val insufficientInsight = currentOnlyReport.insights.first { it.id == "rule_non_essential_increase" }
        assertTrue(insufficientInsight.isInsufficientData)
        assertTrue(currentOnlyReport.insights.none { it.id == "rule_non_essential_frequency" })

        // Comparable periods with >=3 non-essential tx triggers neutral insights without forbidden wording
        val richReport = RuleAnalysisCalculator.analyze(
            transactions = listOf(
                Transaction("p1", TransactionType.EXPENSE, 100_000L, "cat_dining", "acc_cash", prevDay, "Kopi lalu"),
                Transaction("c1", TransactionType.EXPENSE, 150_000L, "cat_dining", "acc_cash", currDay, "Kopi 1"),
                Transaction("c2", TransactionType.EXPENSE, 150_000L, "cat_snacks_fun", "acc_cash", currDay, "Camilan"),
                Transaction("c3", TransactionType.EXPENSE, 100_000L, "cat_dining", "acc_cash", currDay, "Kopi 2")
            ),
            categories = categories,
            budgets = emptyList(),
            debts = emptyList(),
            debtPayments = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(currDay, currDay),
            referenceDay = currDay
        )
        val surge = richReport.insights.first { it.id == "rule_non_essential_increase" }
        val freq = richReport.insights.first { it.id == "rule_non_essential_frequency" }
        assertFalse(surge.isInsufficientData)
        assertFalse(freq.isInsufficientData)
        assertEquals(3, freq.sourceTransactionIds.size)
        richReport.insights.forEach { insight ->
            assertFalse(insight.title.contains("boros", ignoreCase = true))
            assertFalse(insight.reason.contains("boros", ignoreCase = true))
        }
    }

    @Test
    fun `spending notification alerts and digest frequency respect permission and cooldown`() {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 15)
        val categories = SampleFinanceData.defaultCategories
        val txs = listOf(
            Transaction("tx_b1", TransactionType.EXPENSE, 900_000L, "cat_groceries", "acc_cash", today, "Belanja")
        )
        val budgets = listOf(BudgetItem("bgt_1", "cat_groceries", 1_000_000L))
        val summary = FinanceCalculator.calculateDashboardSummary(
            transactions = txs,
            categories = categories,
            budgets = budgets,
            goals = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(today, today),
            referenceDay = today
        )
        val profile = UserProfileState(
            notificationsEnabled = true,
            notificationDigestFrequency = NotificationDigestFrequency.DAILY,
            spendingAlertThresholdRupiah = 800_000L,
            budgetAlertEnabled = true,
            nonEssentialSurgeAlertEnabled = true
        )

        val alerts = SpendingNotificationManager.evaluateSpendingAlerts(
            summary = summary,
            allTransactions = txs,
            categories = categories,
            debts = emptyList(),
            dueRecurring = emptyList(),
            profile = profile,
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(today, today),
            referenceDay = today
        )
        assertTrue(alerts.any { it.id == "alert_budget_cat_groceries" })
        assertTrue(alerts.any { it.id == "alert_spending_threshold" })

        assertFalse(SpendingNotificationManager.shouldSendDigestNow(profile, alerts, -1L, today, hasOsPermission = false))
        assertTrue(SpendingNotificationManager.shouldSendDigestNow(profile, alerts, -1L, today, hasOsPermission = true))
        assertFalse(SpendingNotificationManager.shouldSendDigestNow(profile, alerts, today, today, hasOsPermission = true))
        assertTrue(SpendingNotificationManager.shouldSendDigestNow(profile, alerts, today - 1L, today, hasOsPermission = true))

        val weeklyProfile = profile.copy(notificationDigestFrequency = NotificationDigestFrequency.WEEKLY)
        assertFalse(SpendingNotificationManager.shouldSendDigestNow(weeklyProfile, alerts, today - 3L, today, hasOsPermission = true))
        assertTrue(SpendingNotificationManager.shouldSendDigestNow(weeklyProfile, alerts, today - 7L, today, hasOsPermission = true))
    }

    @Test
    fun `backup manager preserves category classification and defaults missing classification to unspecified`() {
        val snapshot = BackupSnapshotData(
            categories = listOf(
                Category(
                    id = "cat_test_ess",
                    name = "Pangan",
                    type = TransactionType.EXPENSE,
                    colorHex = 0xFF15803DL,
                    iconKey = "shopping_cart",
                    isBuiltIn = false,
                    classification = CategoryClassification.ESSENTIAL
                )
            )
        )
        val json = BackupManager.exportToJson(snapshot)
        val parsed = BackupManager.parseFromJson(json).getOrThrow()
        assertEquals(CategoryClassification.ESSENTIAL, parsed.categories.first().classification)

        // Legacy backup without classification field
        val legacyJson = """
            {
              "schemaVersion": 1,
              "exportedAtMillis": 1700000000000,
              "categories": [
                {
                  "id": "cat_legacy_no_cls",
                  "name": "Kategori Lama",
                  "type": "EXPENSE",
                  "colorHex": 4279070728,
                  "iconKey": "receipt",
                  "isArchived": false,
                  "isBuiltIn": false
                }
              ]
            }
        """.trimIndent()
        val parsedLegacy = BackupManager.parseFromJson(legacyJson).getOrThrow()
        assertEquals(CategoryClassification.UNSPECIFIED, parsedLegacy.categories.first().classification)
    }
}
