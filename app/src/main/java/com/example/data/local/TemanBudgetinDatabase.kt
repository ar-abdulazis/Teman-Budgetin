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
        LocalAccountProfileEntity::class
    ],
    version = 4,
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

        fun getInstance(context: Context): TemanBudgetinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TemanBudgetinDatabase::class.java,
                    "teman_budgetin_local.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
