package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.calculation.DateUtils
import com.example.calculation.FinanceCalculator
import com.example.data.SampleFinanceData
import com.example.data.local.FinanceRepository
import com.example.data.local.TemanBudgetinDatabase
import com.example.model.BudgetItem
import com.example.model.DateRange
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.ShoppingItem
import com.example.model.ShoppingPeriod
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalRepositoryTest {

    private lateinit var database: TemanBudgetinDatabase
    private lateinit var repository: FinanceRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, TemanBudgetinDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FinanceRepository(
            database.transactionDao(),
            database.budgetDao(),
            database.debtDao(),
            database.goalDao(),
            database.shoppingDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `room repository insert edit delete updates single source of truth calculations`() = runBlocking {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 7)

        val income = Transaction(
            id = "tx_1",
            type = TransactionType.INCOME,
            amountRupiah = 3_000_000L,
            categoryId = "cat_salary",
            accountId = "acc_bank",
            dateEpochDay = today,
            note = "Gaji lokal"
        )
        val expense = Transaction(
            id = "tx_2",
            type = TransactionType.EXPENSE,
            amountRupiah = 400_000L,
            categoryId = "cat_groceries",
            accountId = "acc_cash",
            dateEpochDay = today,
            note = "Belanja"
        )

        repository.upsertTransaction(income)
        repository.upsertTransaction(expense)
        repository.upsertBudget(BudgetItem("bgt_cat_groceries", "cat_groceries", 1_000_000L))

        val stored = repository.localTransactions.first()
        val budgets = repository.localBudgets.first()
        assertEquals(2, stored.size)

        val summaryBeforeEdit = FinanceCalculator.calculateDashboardSummary(
            transactions = stored,
            categories = SampleFinanceData.defaultCategories,
            budgets = budgets,
            goals = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(today, today),
            referenceDay = today
        )
        assertEquals(3_000_000L, summaryBeforeEdit.totalIncome)
        assertEquals(400_000L, summaryBeforeEdit.totalExpense)
        assertEquals(2_600_000L, summaryBeforeEdit.netCashFlow)
        assertEquals(400_000L, summaryBeforeEdit.budgetSummaries.first().spentRupiah)

        // Edit expense amount
        repository.upsertTransaction(expense.copy(amountRupiah = 750_000L))
        val afterEdit = repository.localTransactions.first()
        val summaryAfterEdit = FinanceCalculator.calculateDashboardSummary(
            transactions = afterEdit,
            categories = SampleFinanceData.defaultCategories,
            budgets = budgets,
            goals = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(today, today),
            referenceDay = today
        )
        assertEquals(750_000L, summaryAfterEdit.totalExpense)
        assertEquals(2_250_000L, summaryAfterEdit.netCashFlow)
        assertEquals(750_000L, summaryAfterEdit.budgetSummaries.first().spentRupiah)

        // Delete expense
        repository.deleteTransaction("tx_2")
        val afterDelete = repository.localTransactions.first()
        assertEquals(1, afterDelete.size)
        assertTrue(afterDelete.none { it.id == "tx_2" })
    }

    @Test
    fun `room repository persists debts, payments, goals, contributions, and shopping items`() = runBlocking {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 7)

        val debt = DebtItem(
            id = "debt_1",
            kind = DebtKind.DEBT,
            partyName = "Koperasi RT",
            initialPrincipalRupiah = 2_000_000L,
            dueDateEpochDay = today + 14L,
            scheduleLabel = "Mingguan",
            note = "Pinjaman usaha"
        )
        val payment = DebtPayment(
            id = "dp_1",
            debtId = "debt_1",
            amountRupiah = 500_000L,
            paidDateEpochDay = today,
            note = "Angsuran 1"
        )
        val goal = GoalItem(
            id = "goal_1",
            title = "Dana Darurat",
            categoryLabel = "Keluarga",
            targetRupiah = 10_000_000L,
            targetDateEpochDay = null
        )
        val contrib = GoalContribution(
            id = "gc_1",
            goalId = "goal_1",
            amountRupiah = 2_500_000L,
            dateEpochDay = today,
            note = "Setoran awal"
        )
        val shopping = ShoppingItem(
            id = "shop_1",
            name = "Beras 5 kg",
            quantityLabel = "1 karung",
            estimatedPriceRupiah = 75_000L,
            categoryId = "cat_groceries",
            period = ShoppingPeriod.WEEKLY,
            isPurchased = true,
            convertedTransactionId = null
        )

        repository.upsertDebt(debt)
        repository.upsertDebtPayment(payment)
        repository.upsertGoal(goal)
        repository.upsertGoalContribution(contrib)
        repository.upsertShoppingItem(shopping)

        val summary = FinanceCalculator.calculateDashboardSummary(
            transactions = repository.localTransactions.first(),
            categories = SampleFinanceData.defaultCategories,
            budgets = repository.localBudgets.first(),
            goals = repository.localGoals.first(),
            goalContributions = repository.localGoalContributions.first(),
            debts = repository.localDebts.first(),
            debtPayments = repository.localDebtPayments.first(),
            shoppingItems = repository.localShoppingItems.first(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(today, today),
            referenceDay = today
        )

        assertEquals(1_500_000L, summary.totalRemainingDebt)
        assertEquals(1, summary.debtSummaries.size)
        assertEquals(500_000L, summary.debtSummaries.first().paidRupiah)

        assertEquals(1, summary.goalSummaries.size)
        assertEquals(2_500_000L, summary.goalSummaries.first().collectedRupiah)
        assertNull(summary.goalSummaries.first().monthlyEstimateRupiah)

        assertEquals(75_000L, summary.totalShoppingEstimated)
        assertEquals(1, summary.pendingConvertShoppingCount)

        // Deleting debt cascades its payments
        repository.deleteDebt("debt_1")
        assertTrue(repository.localDebts.first().isEmpty())
        assertTrue(repository.localDebtPayments.first().isEmpty())
    }

    @Test
    fun `migration 2 to 3 preserves legacy data and enables new tahap 1 tables`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_v2_v3_test.db"
        context.deleteDatabase(dbName)

        val helperConfig = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` TEXT NOT NULL PRIMARY KEY, `type` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `isRecurring` INTEGER NOT NULL, `recurrenceFrequency` TEXT, `nextDueEpochDay` INTEGER, `createdAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `budgets` (`id` TEXT NOT NULL PRIMARY KEY, `categoryId` TEXT NOT NULL, `limitRupiah` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `debts` (`id` TEXT NOT NULL PRIMARY KEY, `kind` TEXT NOT NULL, `partyName` TEXT NOT NULL, `initialPrincipalRupiah` INTEGER NOT NULL, `dueDateEpochDay` INTEGER, `scheduleLabel` TEXT NOT NULL, `note` TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `debt_payments` (`id` TEXT NOT NULL PRIMARY KEY, `debtId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `paidDateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL, `categoryLabel` TEXT NOT NULL, `targetRupiah` INTEGER NOT NULL, `targetDateEpochDay` INTEGER)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `goal_contributions` (`id` TEXT NOT NULL PRIMARY KEY, `goalId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `shopping_items` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `quantityLabel` TEXT NOT NULL, `estimatedPriceRupiah` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, `period` TEXT NOT NULL, `isPurchased` INTEGER NOT NULL, `convertedTransactionId` TEXT, `createdAtMillis` INTEGER NOT NULL)")

                    db.execSQL("INSERT INTO `transactions` VALUES ('legacy_tx_1', 'INCOME', 4500000, 'cat_salary', 'acc_bank', 20700, 'Gaji lama', 0, NULL, NULL, 1700000000000)")
                    db.execSQL("INSERT INTO `budgets` VALUES ('legacy_bgt_1', 'cat_groceries', 1200000)")
                    db.execSQL("INSERT INTO `debts` VALUES ('legacy_debt_1', 'DEBT', 'Bank Lama', 3000000, 20750, 'Bulanan', 'Cicilan lama')")
                    db.execSQL("INSERT INTO `debt_payments` VALUES ('legacy_dp_1', 'legacy_debt_1', 500000, 20705, 'Bayar 1')")
                    db.execSQL("INSERT INTO `goals` VALUES ('legacy_goal_1', 'Dana Sekolah', 'Pendidikan', 8000000, 20900)")
                    db.execSQL("INSERT INTO `goal_contributions` VALUES ('legacy_gc_1', 'legacy_goal_1', 1000000, 20706, 'Setor 1')")
                    db.execSQL("INSERT INTO `shopping_items` VALUES ('legacy_shop_1', 'Susu', '2 kotak', 40000, 'cat_groceries', 'WEEKLY', 0, NULL, 1700000000000)")
                }

                override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val legacyHelper = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        legacyHelper.writableDatabase.close()
        legacyHelper.close()

        val migratedDb = Room.databaseBuilder(context, TemanBudgetinDatabase::class.java, dbName)
            .addMigrations(
                TemanBudgetinDatabase.MIGRATION_2_3,
                TemanBudgetinDatabase.MIGRATION_3_4,
                TemanBudgetinDatabase.MIGRATION_4_5,
                TemanBudgetinDatabase.MIGRATION_5_6,
                TemanBudgetinDatabase.MIGRATION_6_7
            )
            .allowMainThreadQueries()
            .build()
        try {
            val migratedRepo = FinanceRepository(migratedDb)

            val txs = migratedRepo.localTransactions.first()
            assertEquals(1, txs.size)
            assertEquals("legacy_tx_1", txs.first().id)
            assertEquals(4_500_000L, txs.first().amountRupiah)

            val budgets = migratedRepo.localBudgets.first()
            assertEquals(1, budgets.size)
            assertEquals("legacy_bgt_1", budgets.first().id)

            val debts = migratedRepo.localDebts.first()
            assertEquals(1, debts.size)
            assertEquals("Bank Lama", debts.first().partyName)

            val payments = migratedRepo.localDebtPayments.first()
            assertEquals(1, payments.size)
            assertEquals(500_000L, payments.first().amountRupiah)

            val goals = migratedRepo.localGoals.first()
            assertEquals(1, goals.size)
            assertEquals("Dana Sekolah", goals.first().title)

            val contribs = migratedRepo.localGoalContributions.first()
            assertEquals(1, contribs.size)

            val shopItems = migratedRepo.localShoppingItems.first()
            assertEquals(1, shopItems.size)

            migratedRepo.ensureDefaultCategoriesSeeded()
            val categories = migratedRepo.localCategories.first()
            assertTrue(categories.any { it.id == "cat_loan_receipt" })
            assertTrue(categories.any { it.id == "cat_gift_income" })

            val asset = com.example.model.AssetItem(
                id = "asset_mig_1",
                name = "Laptop Keluarga",
                categoryLabel = "Elektronik",
                ownerName = "Ayah",
                purchaseDateEpochDay = 20700L,
                purchasePriceRupiah = 6_000_000L,
                currentEstimatedValueRupiah = 4_800_000L,
                note = "Dipakai kerja"
            )
            migratedRepo.upsertAsset(asset)
            assertEquals(1, migratedRepo.localAssets.first().size)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `migration 3 to 4 preserves categories, assets, reset_logs and enables sync_metadata & local_account_profile`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_v3_v4_test.db"
        context.deleteDatabase(dbName)

        val helperConfig = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` TEXT NOT NULL PRIMARY KEY, `type` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `isRecurring` INTEGER NOT NULL, `recurrenceFrequency` TEXT, `nextDueEpochDay` INTEGER, `createdAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `budgets` (`id` TEXT NOT NULL PRIMARY KEY, `categoryId` TEXT NOT NULL, `limitRupiah` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `debts` (`id` TEXT NOT NULL PRIMARY KEY, `kind` TEXT NOT NULL, `partyName` TEXT NOT NULL, `initialPrincipalRupiah` INTEGER NOT NULL, `dueDateEpochDay` INTEGER, `scheduleLabel` TEXT NOT NULL, `note` TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `debt_payments` (`id` TEXT NOT NULL PRIMARY KEY, `debtId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `paidDateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL, `categoryLabel` TEXT NOT NULL, `targetRupiah` INTEGER NOT NULL, `targetDateEpochDay` INTEGER)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `goal_contributions` (`id` TEXT NOT NULL PRIMARY KEY, `goalId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `shopping_items` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `quantityLabel` TEXT NOT NULL, `estimatedPriceRupiah` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, `period` TEXT NOT NULL, `isPurchased` INTEGER NOT NULL, `convertedTransactionId` TEXT, `createdAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `categories` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `colorHex` INTEGER NOT NULL, `iconKey` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `isBuiltIn` INTEGER NOT NULL, `incomeRole` TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `transaction_metadata` (`txId` TEXT NOT NULL PRIMARY KEY, `nature` TEXT NOT NULL, `linkedDebtId` TEXT, `linkedGoalId` TEXT)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `debt_metadata` (`debtId` TEXT NOT NULL PRIMARY KEY, `priority` TEXT NOT NULL, `monthlyInterestPercent` REAL, `latePenaltyRupiah` INTEGER, `minimumPaymentRupiah` INTEGER)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `assets` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `categoryLabel` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `purchaseDateEpochDay` INTEGER, `purchasePriceRupiah` INTEGER NOT NULL, `currentEstimatedValueRupiah` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `reset_logs` (`id` TEXT NOT NULL PRIMARY KEY, `scope` TEXT NOT NULL, `periodLabel` TEXT NOT NULL, `deletedCount` INTEGER NOT NULL, `totalAmountRupiah` INTEGER NOT NULL, `snapshotJson` TEXT NOT NULL, `wasUndone` INTEGER NOT NULL, `isDemoLog` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")

                    db.execSQL("INSERT INTO `transactions` VALUES ('v3_tx_1', 'EXPENSE', 250000, 'cat_custom_1', 'acc_cash', 20701, 'Belanja v3', 0, NULL, NULL, 1700000000000)")
                    db.execSQL("INSERT INTO `categories` VALUES ('cat_custom_1', 'Jajan Anak', 'EXPENSE', 4294924066, 'receipt', 0, 0, 'REGULAR_INCOME')")
                    db.execSQL("INSERT INTO `assets` VALUES ('v3_asset_1', 'Sepeda', 'Kendaraan', 'Anak', 20600, 1800000, 1500000, 'Bekas baik', 1700000000000)")
                    db.execSQL("INSERT INTO `reset_logs` VALUES ('v3_rst_1', 'DAY', 'Hari Ini', 1, 50000, '[]', 0, 0, 1700000000000)")
                }

                override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val v3Helper = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        v3Helper.writableDatabase.close()
        v3Helper.close()

        val migratedDb = Room.databaseBuilder(context, TemanBudgetinDatabase::class.java, dbName)
            .addMigrations(
                TemanBudgetinDatabase.MIGRATION_3_4,
                TemanBudgetinDatabase.MIGRATION_4_5,
                TemanBudgetinDatabase.MIGRATION_5_6,
                TemanBudgetinDatabase.MIGRATION_6_7
            )
            .allowMainThreadQueries()
            .build()
        try {
            val migratedRepo = FinanceRepository(migratedDb)
            assertEquals(1, migratedRepo.localTransactions.first().size)
            assertTrue(migratedRepo.localCategories.first().any { it.id == "cat_custom_1" && it.name == "Jajan Anak" })
            assertTrue(migratedRepo.localAssets.first().any { it.id == "v3_asset_1" && it.name == "Sepeda" })
            assertTrue(migratedRepo.localResetLogs.first().any { it.id == "v3_rst_1" })

            migratedRepo.markSyncStatus(
                entityType = com.example.data.local.SyncEntityType.TRANSACTION,
                entityId = "v3_tx_1",
                ownerProfileId = "local",
                syncStatus = com.example.data.local.SyncRecordStatus.LOCAL_ONLY
            )
            val syncRows = migratedRepo.getAllSyncMetadataOnce()
            assertEquals(1, syncRows.size)
            assertEquals("local", syncRows.first().ownerProfileId)

            migratedRepo.upsertLocalProfile(
                com.example.data.local.LocalAccountProfileEntity(
                    profileId = "local",
                    displayName = "Keluarga Budi",
                    currencyCode = "IDR"
                )
            )
            val prof = migratedRepo.observeLocalProfile("local").first()
            assertEquals("Keluarga Budi", prof?.displayName)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
