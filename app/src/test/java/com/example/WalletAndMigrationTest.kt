package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.calculation.FinanceCalculator
import com.example.calculation.ReportBuilder
import com.example.data.SampleFinanceData
import com.example.data.local.FinanceRepository
import com.example.data.local.TemanBudgetinDatabase
import com.example.data.local.WalletAllocationStatus
import com.example.model.DateRange
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.model.Wallet
import com.example.model.WalletTransfer
import com.example.model.WalletType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WalletAndMigrationTest {

    @Test
    fun `migration 4 to 5 preserves legacy data marks transactions unallocated and seeds 3 built in wallets`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_v4_to_v5_migration_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        // 1. Seed a genuine SQLite v4 database (without wallets, wallet_transfers, or walletAllocationStatus)
        val helper = object : SQLiteOpenHelper(context, dbName, null, 4) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE `transactions` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `type` TEXT NOT NULL,
                        `amountRupiah` INTEGER NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `isRecurring` INTEGER NOT NULL,
                        `recurrenceFrequency` TEXT,
                        `nextDueEpochDay` INTEGER,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `budgets` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `categoryId` TEXT NOT NULL,
                        `limitRupiah` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `debts` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `kind` TEXT NOT NULL,
                        `partyName` TEXT NOT NULL,
                        `initialPrincipalRupiah` INTEGER NOT NULL,
                        `dueDateEpochDay` INTEGER,
                        `scheduleLabel` TEXT NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `debt_payments` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `debtId` TEXT NOT NULL,
                        `amountRupiah` INTEGER NOT NULL,
                        `paidDateEpochDay` INTEGER NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `goals` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `categoryLabel` TEXT NOT NULL,
                        `targetRupiah` INTEGER NOT NULL,
                        `targetDateEpochDay` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `goal_contributions` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `goalId` TEXT NOT NULL,
                        `amountRupiah` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `shopping_items` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `quantityLabel` TEXT NOT NULL,
                        `estimatedPriceRupiah` INTEGER NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `period` TEXT NOT NULL,
                        `isPurchased` INTEGER NOT NULL,
                        `convertedTransactionId` TEXT,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `categories` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `colorHex` INTEGER NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `incomeRole` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `debt_metadata` (
                        `debtId` TEXT NOT NULL PRIMARY KEY,
                        `priority` TEXT NOT NULL,
                        `monthlyInterestPercent` REAL,
                        `latePenaltyRupiah` INTEGER,
                        `minimumPaymentRupiah` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `transaction_metadata` (
                        `txId` TEXT NOT NULL PRIMARY KEY,
                        `nature` TEXT NOT NULL,
                        `linkedDebtId` TEXT,
                        `linkedGoalId` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `assets` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `categoryLabel` TEXT NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `purchaseDateEpochDay` INTEGER,
                        `purchasePriceRupiah` INTEGER NOT NULL,
                        `currentEstimatedValueRupiah` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `reset_logs` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `scope` TEXT NOT NULL,
                        `periodLabel` TEXT NOT NULL,
                        `deletedCount` INTEGER NOT NULL,
                        `totalAmountRupiah` INTEGER NOT NULL,
                        `snapshotJson` TEXT NOT NULL,
                        `wasUndone` INTEGER NOT NULL,
                        `isDemoLog` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `sync_metadata` (
                        `entityKey` TEXT NOT NULL PRIMARY KEY,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `ownerProfileId` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        `lastSyncedAtMillis` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE `local_account_profile` (
                        `profileId` TEXT NOT NULL PRIMARY KEY,
                        `displayName` TEXT NOT NULL,
                        `username` TEXT,
                        `photoUri` TEXT,
                        `currencyCode` TEXT NOT NULL,
                        `notificationsEnabled` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                // Seed legacy v4 records
                db.execSQL(
                    """
                    INSERT INTO `transactions`
                    (`id`, `type`, `amountRupiah`, `categoryId`, `accountId`, `dateEpochDay`, `note`, `isRecurring`, `recurrenceFrequency`, `nextDueEpochDay`, `createdAtMillis`)
                    VALUES
                    ('tx_v4_1', 'INCOME', 5500000, 'cat_salary', 'acc_bank', 20100, 'Gaji lama', 0, NULL, NULL, 1000),
                    ('tx_v4_2', 'EXPENSE', 125000, 'cat_groceries', 'acc_cash', 20102, 'Belanja dapur lama', 0, NULL, NULL, 2000)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `budgets` (`id`, `categoryId`, `limitRupiah`)
                    VALUES ('b_v4_1', 'cat_groceries', 1500000)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `debts` (`id`, `kind`, `partyName`, `initialPrincipalRupiah`, `dueDateEpochDay`, `scheduleLabel`, `note`)
                    VALUES ('d_v4_1', 'DEBT', 'Koperasi', 2000000, 20200, 'Bulanan', 'Cicilan lama')
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `assets` (`id`, `name`, `categoryLabel`, `ownerName`, `purchaseDateEpochDay`, `purchasePriceRupiah`, `currentEstimatedValueRupiah`, `note`, `createdAtMillis`)
                    VALUES ('a_v4_1', 'Laptop Kerja', 'Elektronik', 'Budi', 19800, 9000000, 7000000, 'Inventaris', 1000)
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.close()

        // 2. Open with Room v7 & MIGRATION_2_3..MIGRATION_6_7
        val roomDb = Room.databaseBuilder(context, TemanBudgetinDatabase::class.java, dbName)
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
            assertEquals(7, roomDb.openHelper.readableDatabase.version)

            val txEntities = roomDb.transactionDao().observeAllTransactions().first()
            assertEquals(2, txEntities.size)
            assertEquals(2, roomDb.transactionDao().countTransactions())

            // Verify legacy rows keep exact values and are explicitly marked UNALLOCATED (not auto-assigned!)
            val tx1 = txEntities.first { it.id == "tx_v4_1" }
            assertEquals(5_500_000L, tx1.amountRupiah)
            assertEquals(20100L, tx1.dateEpochDay)
            assertEquals("cat_salary", tx1.categoryId)
            assertEquals("Gaji lama", tx1.note)
            assertEquals("acc_bank", tx1.accountId)
            assertEquals(WalletAllocationStatus.UNALLOCATED, tx1.walletAllocationStatus)
            assertFalse(tx1.toDomain().isWalletAllocated)

            val tx2 = txEntities.first { it.id == "tx_v4_2" }
            assertEquals(125_000L, tx2.amountRupiah)
            assertEquals("acc_cash", tx2.accountId)
            assertEquals(WalletAllocationStatus.UNALLOCATED, tx2.walletAllocationStatus)
            assertFalse(tx2.toDomain().isWalletAllocated)

            // Other tables intact
            assertEquals(1, roomDb.budgetDao().observeAllBudgets().first().size)
            assertEquals(1, roomDb.debtDao().observeAllDebts().first().size)
            assertEquals(1, roomDb.assetDao().observeAllAssets().first().size)

            // 3 built-in wallets seeded
            val wallets = roomDb.walletDao().getAllWalletsOnce()
            assertEquals(3, wallets.size)
            assertTrue(wallets.any { it.id == "acc_cash" && it.name == "Tunai" && it.isBuiltIn })
            assertTrue(wallets.any { it.id == "acc_bank" && it.name == "Rekening Keluarga" && it.isBuiltIn })
            assertTrue(wallets.any { it.id == "acc_ewallet" && it.name == "Dompet Digital" && it.isBuiltIn })

            // Manual allocation updates ONLY walletId + allocation status without altering nominal/date/category/note
            val repo = FinanceRepository(roomDb)
            repo.allocateTransactionToWallet("tx_v4_2", "acc_ewallet")

            val updatedTx2 = roomDb.transactionDao().observeAllTransactions().first().first { it.id == "tx_v4_2" }
            assertEquals("acc_ewallet", updatedTx2.accountId)
            assertEquals(WalletAllocationStatus.ALLOCATED, updatedTx2.walletAllocationStatus)
            assertEquals(125_000L, updatedTx2.amountRupiah)
            assertEquals(20102L, updatedTx2.dateEpochDay)
            assertEquals("cat_groceries", updatedTx2.categoryId)
            assertEquals("Belanja dapur lama", updatedTx2.note)
            assertTrue(updatedTx2.toDomain().isWalletAllocated)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `migration 5 to 6 preserves existing wallets transfers transactions and initializes v6 tables`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_v5_to_v6_migration_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        val helper = object : SQLiteOpenHelper(context, dbName, null, 5) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE `transactions` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `type` TEXT NOT NULL,
                        `amountRupiah` INTEGER NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `isRecurring` INTEGER NOT NULL,
                        `recurrenceFrequency` TEXT,
                        `nextDueEpochDay` INTEGER,
                        `createdAtMillis` INTEGER NOT NULL,
                        `walletAllocationStatus` TEXT NOT NULL DEFAULT 'UNALLOCATED'
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE TABLE `budgets` (`id` TEXT NOT NULL PRIMARY KEY, `categoryId` TEXT NOT NULL, `limitRupiah` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `debts` (`id` TEXT NOT NULL PRIMARY KEY, `kind` TEXT NOT NULL, `partyName` TEXT NOT NULL, `initialPrincipalRupiah` INTEGER NOT NULL, `dueDateEpochDay` INTEGER, `scheduleLabel` TEXT NOT NULL, `note` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `debt_payments` (`id` TEXT NOT NULL PRIMARY KEY, `debtId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `paidDateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `goals` (`id` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL, `categoryLabel` TEXT NOT NULL, `targetRupiah` INTEGER NOT NULL, `targetDateEpochDay` INTEGER)")
                db.execSQL("CREATE TABLE `goal_contributions` (`id` TEXT NOT NULL PRIMARY KEY, `goalId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `shopping_items` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `quantityLabel` TEXT NOT NULL, `estimatedPriceRupiah` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, `period` TEXT NOT NULL, `isPurchased` INTEGER NOT NULL, `convertedTransactionId` TEXT, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `categories` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `colorHex` INTEGER NOT NULL, `iconKey` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `isBuiltIn` INTEGER NOT NULL, `incomeRole` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `debt_metadata` (`debtId` TEXT NOT NULL PRIMARY KEY, `priority` TEXT NOT NULL, `monthlyInterestPercent` REAL, `latePenaltyRupiah` INTEGER, `minimumPaymentRupiah` INTEGER)")
                db.execSQL("CREATE TABLE `transaction_metadata` (`txId` TEXT NOT NULL PRIMARY KEY, `nature` TEXT NOT NULL, `linkedDebtId` TEXT, `linkedGoalId` TEXT)")
                db.execSQL("CREATE TABLE `assets` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `categoryLabel` TEXT NOT NULL, `ownerName` TEXT NOT NULL, `purchaseDateEpochDay` INTEGER, `purchasePriceRupiah` INTEGER NOT NULL, `currentEstimatedValueRupiah` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `reset_logs` (`id` TEXT NOT NULL PRIMARY KEY, `scope` TEXT NOT NULL, `periodLabel` TEXT NOT NULL, `deletedCount` INTEGER NOT NULL, `totalAmountRupiah` INTEGER NOT NULL, `snapshotJson` TEXT NOT NULL, `wasUndone` INTEGER NOT NULL, `isDemoLog` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `sync_metadata` (`entityKey` TEXT NOT NULL PRIMARY KEY, `entityType` TEXT NOT NULL, `entityId` TEXT NOT NULL, `ownerProfileId` TEXT NOT NULL, `syncStatus` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, `lastSyncedAtMillis` INTEGER)")
                db.execSQL("CREATE TABLE `local_account_profile` (`profileId` TEXT NOT NULL PRIMARY KEY, `displayName` TEXT NOT NULL, `username` TEXT, `photoUri` TEXT, `currencyCode` TEXT NOT NULL, `notificationsEnabled` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `wallets` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `walletType` TEXT NOT NULL, `initialBalanceRupiah` INTEGER NOT NULL, `initialBalanceDateEpochDay` INTEGER NOT NULL, `ownerName` TEXT NOT NULL, `note` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `isBuiltIn` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `wallet_transfers` (`id` TEXT NOT NULL PRIMARY KEY, `fromWalletId` TEXT NOT NULL, `toWalletId` TEXT NOT NULL, `amountRupiah` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")

                db.execSQL(
                    """
                    INSERT INTO `wallets`
                    VALUES ('acc_cash', 'Tunai', 'CASH', 350000, 20200, 'Ibu', 'Kas harian', 0, 1, 1000)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `transactions`
                    VALUES ('tx_v5_1', 'EXPENSE', 45000, 'cat_groceries', 'acc_cash', 20201, 'Sayur pagi', 0, NULL, NULL, 1000, 'ALLOCATED')
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `wallet_transfers`
                    VALUES ('trf_v5_1', 'acc_cash', 'acc_ewallet', 100000, 20202, 'Topup v5', 2000)
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.close()

        val roomDb = Room.databaseBuilder(context, TemanBudgetinDatabase::class.java, dbName)
            .addMigrations(
                TemanBudgetinDatabase.MIGRATION_5_6,
                TemanBudgetinDatabase.MIGRATION_6_7
            )
            .allowMainThreadQueries()
            .build()

        try {
            assertEquals(7, roomDb.openHelper.readableDatabase.version)
            val repo = FinanceRepository(roomDb)

            val wallets = repo.localWallets.first()
            val cash = wallets.first { it.id == "acc_cash" }
            assertEquals(350_000L, cash.initialBalanceRupiah)
            assertNull(cash.lastActualBalanceRupiah)
            assertNull(cash.lastReconciledEpochDay)

            val txs = repo.localTransactions.first()
            assertEquals(1, txs.size)
            assertEquals(45_000L, txs.first().amountRupiah)
            assertTrue(txs.first().isWalletAllocated)

            val transfers = repo.localWalletTransfers.first()
            assertEquals(1, transfers.size)
            assertEquals(0L, transfers.first().feeRupiah)
            assertNull(transfers.first().linkedGoalId)

            // Verify new v6 DAOs read & write cleanly on migrated DB
            repo.upsertZakatConfig(com.example.model.ZakatConfig(isEnabled = true, nisabAnnualRupiah = 85_685_972L, isNisabVerified = true))
            val zakat = repo.localZakatConfig.first()
            assertTrue(zakat.isEnabled)
            assertEquals(85_685_972L, zakat.nisabAnnualRupiah)

            repo.upsertGoalAllocation(
                com.example.model.GoalAllocation(
                    id = "ga_mig_1",
                    goalId = "g1",
                    walletId = "acc_cash",
                    amountRupiah = 50_000L,
                    dateEpochDay = 20203L,
                    note = "Alokasi test"
                )
            )
            assertEquals(1, repo.localGoalAllocations.first().size)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `wallet balance calculation honors initial date transfers archiving and excludes unallocated transactions`() {
        val wallets = listOf(
            Wallet(
                id = "w_cash",
                name = "Tunai",
                walletType = WalletType.CASH,
                initialBalanceRupiah = 500_000L,
                initialBalanceDateEpochDay = 20010L,
                isBuiltIn = true
            ),
            Wallet(
                id = "w_digital",
                name = "Dompet Digital",
                walletType = WalletType.DIGITAL_WALLET,
                initialBalanceRupiah = 100_000L,
                initialBalanceDateEpochDay = 20010L,
                isArchived = true,
                isBuiltIn = true
            )
        )

        val transactions = listOf(
            // Pre-initial-date transaction: appears in history as before-initial, excluded from current balance
            Transaction(
                id = "tx_pre",
                type = TransactionType.INCOME,
                amountRupiah = 1_000_000L,
                categoryId = "cat_salary",
                accountId = "w_cash",
                dateEpochDay = 20005L,
                note = "Sebelum saldo awal",
                isWalletAllocated = true
            ),
            // Effective allocated income
            Transaction(
                id = "tx_inc",
                type = TransactionType.INCOME,
                amountRupiah = 300_000L,
                categoryId = "cat_salary",
                accountId = "w_cash",
                dateEpochDay = 20011L,
                note = "Bonus",
                isWalletAllocated = true
            ),
            // Effective allocated expense
            Transaction(
                id = "tx_exp",
                type = TransactionType.EXPENSE,
                amountRupiah = 50_000L,
                categoryId = "cat_groceries",
                accountId = "w_cash",
                dateEpochDay = 20012L,
                note = "Makan siang",
                isWalletAllocated = true
            ),
            // Unallocated legacy transaction pointing to w_cash — MUST NOT affect wallet balance!
            Transaction(
                id = "tx_legacy",
                type = TransactionType.EXPENSE,
                amountRupiah = 999_000L,
                categoryId = "cat_groceries",
                accountId = "w_cash",
                dateEpochDay = 20013L,
                note = "Transaksi lama belum dialokasikan",
                isWalletAllocated = false
            )
        )

        val transfers = listOf(
            WalletTransfer(
                id = "trf_1",
                fromWalletId = "w_cash",
                toWalletId = "w_digital",
                amountRupiah = 150_000L,
                dateEpochDay = 20014L,
                note = "Isi saldo digital"
            )
        )

        val balances = FinanceCalculator.calculateWalletBalances(
            wallets = wallets,
            transactions = transactions,
            transfers = transfers,
            categories = SampleFinanceData.defaultCategories
        )

        val cashItem = balances.first { it.wallet.id == "w_cash" }
        // 500k + 300k - 50k - 150k = 600k
        assertEquals(600_000L, cashItem.currentBalanceRupiah)
        assertEquals(300_000L, cashItem.totalIncomeRupiah)
        assertEquals(50_000L, cashItem.totalExpenseRupiah)
        assertEquals(0L, cashItem.totalTransferInRupiah)
        assertEquals(150_000L, cashItem.totalTransferOutRupiah)
        assertEquals(1, cashItem.preInitialTransactionCount)
        assertEquals(4, cashItem.historyEntries.size) // 3 allocated txs + 1 transfer; legacy unallocated excluded

        val preEntry = cashItem.historyEntries.first { it.sourceTransactionId == "tx_pre" }
        assertTrue(preEntry.isBeforeInitialDate)
        assertNull(preEntry.balanceAfterRupiah)

        // Archived wallet keeps its balance & history intact
        val digitalItem = balances.first { it.wallet.id == "w_digital" }
        assertTrue(digitalItem.wallet.isArchived)
        assertEquals(250_000L, digitalItem.currentBalanceRupiah) // 100k + 150k transfer in
        assertEquals(1, digitalItem.historyEntries.size)
    }

    @Test
    fun `internal transfers never alter income expense cashflow reports while unallocated txs remain counted in summary`() {
        val transactions = listOf(
            Transaction(
                id = "tx_1",
                type = TransactionType.INCOME,
                amountRupiah = 2_000_000L,
                categoryId = "cat_salary",
                accountId = "acc_bank",
                dateEpochDay = 20015L,
                note = "Gaji",
                isWalletAllocated = true
            ),
            Transaction(
                id = "tx_2_unallocated",
                type = TransactionType.EXPENSE,
                amountRupiah = 400_000L,
                categoryId = "cat_groceries",
                accountId = "acc_cash",
                dateEpochDay = 20016L,
                note = "Belanja lama",
                isWalletAllocated = false
            )
        )

        val transfers = listOf(
            WalletTransfer(
                id = "trf_internal",
                fromWalletId = "acc_bank",
                toWalletId = "acc_cash",
                amountRupiah = 1_000_000L,
                dateEpochDay = 20016L,
                note = "Tarik tunai ATM"
            )
        )

        val unallocatedSummary = FinanceCalculator.calculateUnallocatedSummary(transactions)
        assertTrue(unallocatedSummary.hasUnallocated)
        assertEquals(1, unallocatedSummary.count)
        assertEquals(400_000L, unallocatedSummary.totalExpenseRupiah)

        // DashboardSummary & ReportBuilder take only transactions (transfers are separate model and never affect income/expense)
        val summary = FinanceCalculator.calculateDashboardSummary(
            transactions = transactions,
            categories = SampleFinanceData.defaultCategories,
            budgets = emptyList(),
            goals = emptyList(),
            filter = TimeFilter.CUSTOM,
            customRange = DateRange(20000L, 20030L),
            referenceDay = 20020L
        )
        assertEquals(2_000_000L, summary.totalIncome)
        assertEquals(400_000L, summary.totalExpense)
        assertEquals(1_600_000L, summary.netCashFlow)

        val report = ReportBuilder.buildReport(
            transactions = transactions,
            categories = SampleFinanceData.defaultCategories,
            accounts = SampleFinanceData.localAccounts,
            budgets = emptyList(),
            filter = TimeFilter.CUSTOM,
            customRange = DateRange(20000L, 20030L),
            referenceDay = 20020L,
            isDemoMode = false
        )
        assertEquals(2_000_000L, report.totalIncome)
        assertEquals(400_000L, report.totalExpense)
        assertEquals(1_600_000L, report.netCashFlow)

        // Wallet trend series still accurately reflects balance across wallets including transfers
        val wallets = SampleFinanceData.defaultBuiltInWallets(referenceDay = 20010L)
        val enrichedTrend = FinanceCalculator.enrichTrendPointsWithBalance(
            basePoints = summary.trendPoints,
            allTransactions = transactions,
            wallets = wallets,
            transfers = transfers,
            filter = TimeFilter.CUSTOM,
            customRange = DateRange(20000L, 20030L),
            referenceDay = 20020L
        )
        // Allocated income = 2_000_000; tx_2_unallocated excluded from wallet balance; internal transfer cancels to 0 across active wallets
        assertTrue(enrichedTrend.isNotEmpty())
        assertEquals(2_000_000L, enrichedTrend.last().balanceRupiah)
    }
}
