package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransactionEntity::class,
        BudgetEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class,
        GoalEntity::class,
        GoalContributionEntity::class,
        ShoppingItemEntity::class,
        CategoryEntity::class,
        DebtMetadataEntity::class,
        TransactionMetadataEntity::class,
        AssetEntity::class,
        ResetLogEntity::class,
        SyncMetadataEntity::class,
        LocalAccountProfileEntity::class,
        WalletEntity::class,
        WalletTransferEntity::class,
        GoalAllocationEntity::class,
        GoalUsageEntity::class,
        WalletReconciliationEntity::class,
        ZakatSettingsEntity::class,
        InvestmentAccountEntity::class,
        InvestmentTransactionEntity::class,
        InvestmentValuationEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class TemanBudgetinDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun debtDao(): DebtDao
    abstract fun goalDao(): GoalDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun categoryDao(): CategoryDao
    abstract fun metadataDao(): MetadataDao
    abstract fun assetDao(): AssetDao
    abstract fun resetLogDao(): ResetLogDao
    abstract fun syncMetadataDao(): SyncMetadataDao
    abstract fun localProfileDao(): LocalProfileDao
    abstract fun walletDao(): WalletDao
    abstract fun walletTransferDao(): WalletTransferDao
    abstract fun goalAllocationDao(): GoalAllocationDao
    abstract fun goalUsageDao(): GoalUsageDao
    abstract fun walletReconciliationDao(): WalletReconciliationDao
    abstract fun zakatSettingsDao(): ZakatSettingsDao
    abstract fun investmentDao(): InvestmentDao

    companion object {
        @Volatile
        private var INSTANCE: TemanBudgetinDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `categories` (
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
                    CREATE TABLE IF NOT EXISTS `debt_metadata` (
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
                    CREATE TABLE IF NOT EXISTS `transaction_metadata` (
                        `txId` TEXT NOT NULL PRIMARY KEY,
                        `nature` TEXT NOT NULL,
                        `linkedDebtId` TEXT,
                        `linkedGoalId` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `assets` (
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
                    CREATE TABLE IF NOT EXISTS `reset_logs` (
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
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_metadata` (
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
                    CREATE TABLE IF NOT EXISTS `local_account_profile` (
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
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val todayEpochDay = java.lang.System.currentTimeMillis() / 86_400_000L
                val nowMillis = java.lang.System.currentTimeMillis()
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wallets` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `walletType` TEXT NOT NULL,
                        `initialBalanceRupiah` INTEGER NOT NULL,
                        `initialBalanceDateEpochDay` INTEGER NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wallet_transfers` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `fromWalletId` TEXT NOT NULL,
                        `toWalletId` TEXT NOT NULL,
                        `amountRupiah` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `wallets`
                    (`id`, `name`, `walletType`, `initialBalanceRupiah`, `initialBalanceDateEpochDay`, `ownerName`, `note`, `isArchived`, `isBuiltIn`, `updatedAtMillis`)
                    VALUES
                    ('acc_cash', 'Tunai', 'CASH', 0, $todayEpochDay, '', 'Dompet kas tunai harian', 0, 1, $nowMillis),
                    ('acc_bank', 'Rekening Keluarga', 'FAMILY_ACCOUNT', 0, $todayEpochDay, 'Keluarga', 'Rekening bersama keluarga (catatan manual)', 0, 1, $nowMillis),
                    ('acc_ewallet', 'Dompet Digital', 'DIGITAL_WALLET', 0, $todayEpochDay, '', 'Saldo dompet digital (catatan manual)', 0, 1, $nowMillis)
                    """.trimIndent()
                )
                db.execSQL(
                    "ALTER TABLE `transactions` ADD COLUMN `walletAllocationStatus` TEXT NOT NULL DEFAULT 'UNALLOCATED'"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `wallets` ADD COLUMN `lastActualBalanceRupiah` INTEGER")
                db.execSQL("ALTER TABLE `wallets` ADD COLUMN `lastReconciledEpochDay` INTEGER")
                db.execSQL("ALTER TABLE `wallets` ADD COLUMN `lastReconciledAtMillis` INTEGER")

                db.execSQL("ALTER TABLE `wallet_transfers` ADD COLUMN `feeRupiah` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `wallet_transfers` ADD COLUMN `feeTransactionId` TEXT")
                db.execSQL("ALTER TABLE `wallet_transfers` ADD COLUMN `linkedGoalId` TEXT")

                db.execSQL("ALTER TABLE `debt_payments` ADD COLUMN `interestOrFeeRupiah` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `debt_payments` ADD COLUMN `walletId` TEXT")

                db.execSQL("ALTER TABLE `debt_metadata` ADD COLUMN `sourceWalletId` TEXT")
                db.execSQL("ALTER TABLE `debt_metadata` ADD COLUMN `disbursementTxId` TEXT")

                db.execSQL("ALTER TABLE `transaction_metadata` ADD COLUMN `linkedTransferId` TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goal_allocations` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `goalId` TEXT NOT NULL,
                        `walletId` TEXT NOT NULL,
                        `amountRupiah` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goal_usages` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `goalId` TEXT NOT NULL,
                        `walletId` TEXT NOT NULL,
                        `amountRupiah` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `linkedTransactionId` TEXT,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wallet_reconciliations` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `walletId` TEXT NOT NULL,
                        `ledgerBalanceRupiah` INTEGER NOT NULL,
                        `actualBalanceRupiah` INTEGER NOT NULL,
                        `discrepancyRupiah` INTEGER NOT NULL,
                        `reason` TEXT NOT NULL,
                        `adjustmentTransactionId` TEXT,
                        `checkedDateEpochDay` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `zakat_settings` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `isEnabled` INTEGER NOT NULL,
                        `nisabAnnualRupiah` INTEGER NOT NULL,
                        `nisabReferenceYear` INTEGER NOT NULL,
                        `nisabSourceLabel` TEXT NOT NULL,
                        `nisabSourceUrl` TEXT NOT NULL,
                        `nisabUpdatedEpochDay` INTEGER,
                        `isNisabVerified` INTEGER NOT NULL,
                        `salaryCategoryIdsJson` TEXT NOT NULL,
                        `virtualEarmarkedRupiah` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `investment_accounts` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `providerName` TEXT NOT NULL,
                        `instrumentType` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `investment_transactions` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `investmentAccountId` TEXT NOT NULL,
                        `walletId` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `amountRupiah` INTEGER NOT NULL,
                        `feeRupiah` INTEGER NOT NULL,
                        `feeTransactionId` TEXT,
                        `dateEpochDay` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `investment_valuations` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `investmentAccountId` TEXT NOT NULL,
                        `valuationRupiah` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `sourceNote` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `categories` ADD COLUMN `classification` TEXT NOT NULL DEFAULT 'UNSPECIFIED'"
                )
                db.execSQL(
                    """
                    UPDATE `categories`
                    SET `classification` = 'ESSENTIAL'
                    WHERE `isBuiltIn` = 1
                      AND `classification` = 'UNSPECIFIED'
                      AND `id` IN ('cat_groceries', 'cat_rice_staples', 'cat_protein_food', 'cat_bills', 'cat_water_pdam', 'cat_transport', 'cat_education', 'cat_health')
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE `categories`
                    SET `classification` = 'NON_ESSENTIAL'
                    WHERE `isBuiltIn` = 1
                      AND `classification` = 'UNSPECIFIED'
                      AND `id` IN ('cat_dining', 'cat_snacks_fun')
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): TemanBudgetinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TemanBudgetinDatabase::class.java,
                    "teman_budgetin_local.db"
                )
                    .addMigrations(
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
