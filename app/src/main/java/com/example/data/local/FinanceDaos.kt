package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(entity: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(entities: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)

    @Query("DELETE FROM transactions WHERE id IN (:ids)")
    suspend fun deleteTransactionsByIds(ids: List<String>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun countTransactions(): Int

    @Query("UPDATE transactions SET accountId = :walletId, walletAllocationStatus = :status WHERE id = :txId")
    suspend fun updateWalletAllocation(txId: String, walletId: String, status: String)

    @Query("UPDATE transactions SET accountId = :walletId, walletAllocationStatus = :status WHERE id IN (:txIds)")
    suspend fun assignTransactionsToWallet(txIds: List<String>, walletId: String, status: String)

    @Query("UPDATE transactions SET categoryId = :categoryId WHERE id = :txId")
    suspend fun updateTransactionCategory(txId: String, categoryId: String)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY id ASC")
    fun observeAllBudgets(): Flow<List<BudgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(entity: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudgetById(id: String)

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY dueDateEpochDay ASC, id ASC")
    fun observeAllDebts(): Flow<List<DebtEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDebt(entity: DebtEntity)

    @Query("DELETE FROM debts WHERE id = :id")
    suspend fun deleteDebtById(id: String)

    @Query("DELETE FROM debts")
    suspend fun deleteAllDebts()

    @Query("SELECT * FROM debt_payments ORDER BY paidDateEpochDay DESC")
    fun observeAllDebtPayments(): Flow<List<DebtPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDebtPayment(entity: DebtPaymentEntity)

    @Query("DELETE FROM debt_payments WHERE debtId = :debtId")
    suspend fun deletePaymentsForDebt(debtId: String)

    @Query("DELETE FROM debt_payments")
    suspend fun deleteAllDebtPayments()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY id ASC")
    fun observeAllGoals(): Flow<List<GoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(entity: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: String)

    @Query("DELETE FROM goals")
    suspend fun deleteAllGoals()

    @Query("SELECT * FROM goal_contributions ORDER BY dateEpochDay DESC")
    fun observeAllContributions(): Flow<List<GoalContributionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContribution(entity: GoalContributionEntity)

    @Query("DELETE FROM goal_contributions WHERE goalId = :goalId")
    suspend fun deleteContributionsForGoal(goalId: String)

    @Query("DELETE FROM goal_contributions")
    suspend fun deleteAllContributions()
}

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_items ORDER BY isPurchased ASC, createdAtMillis DESC")
    fun observeAllShoppingItems(): Flow<List<ShoppingItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShoppingItem(entity: ShoppingItemEntity)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteShoppingItemById(id: String)

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAllShoppingItems()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isBuiltIn DESC, name ASC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryByIdOnce(id: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(entity: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingCategories(entities: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)
}

@Dao
interface MetadataDao {
    @Query("SELECT * FROM debt_metadata")
    fun observeAllDebtMetadata(): Flow<List<DebtMetadataEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDebtMetadata(entity: DebtMetadataEntity)

    @Query("DELETE FROM debt_metadata WHERE debtId = :debtId")
    suspend fun deleteDebtMetadata(debtId: String)

    @Query("SELECT * FROM transaction_metadata")
    fun observeAllTransactionMetadata(): Flow<List<TransactionMetadataEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactionMetadata(entity: TransactionMetadataEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactionMetadataList(entities: List<TransactionMetadataEntity>)

    @Query("DELETE FROM transaction_metadata WHERE txId = :txId")
    suspend fun deleteTransactionMetadata(txId: String)

    @Query("DELETE FROM transaction_metadata WHERE txId IN (:txIds)")
    suspend fun deleteTransactionMetadataByIds(txIds: List<String>)

    @Query("DELETE FROM transaction_metadata")
    suspend fun deleteAllTransactionMetadata()

    @Query("DELETE FROM debt_metadata")
    suspend fun deleteAllDebtMetadata()
}

@Dao
interface AssetDao {
    @Query("SELECT * FROM assets ORDER BY createdAtMillis DESC")
    fun observeAllAssets(): Flow<List<AssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(entity: AssetEntity)

    @Query("DELETE FROM assets WHERE id = :id")
    suspend fun deleteAssetById(id: String)

    @Query("DELETE FROM assets")
    suspend fun deleteAllAssets()
}

@Dao
interface ResetLogDao {
    @Query("SELECT * FROM reset_logs ORDER BY createdAtMillis DESC")
    fun observeAllResetLogs(): Flow<List<ResetLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResetLog(entity: ResetLogEntity)

    @Query("UPDATE reset_logs SET wasUndone = :wasUndone WHERE id = :logId")
    suspend fun updateWasUndone(logId: String, wasUndone: Boolean)

    @Query("DELETE FROM reset_logs")
    suspend fun deleteAllResetLogs()
}

@Dao
interface SyncMetadataDao {
    @Query("SELECT * FROM sync_metadata")
    fun observeAllSyncMetadata(): Flow<List<SyncMetadataEntity>>

    @Query("SELECT * FROM sync_metadata")
    suspend fun getAllSyncMetadataOnce(): List<SyncMetadataEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncMetadata(entity: SyncMetadataEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncMetadataList(entities: List<SyncMetadataEntity>)

    @Query("DELETE FROM sync_metadata WHERE entityKey = :entityKey")
    suspend fun deleteByKey(entityKey: String)

    @Query("DELETE FROM sync_metadata WHERE ownerProfileId = :ownerProfileId")
    suspend fun deleteByOwner(ownerProfileId: String)

    @Query("DELETE FROM sync_metadata")
    suspend fun deleteAll()
}

@Dao
interface LocalProfileDao {
    @Query("SELECT * FROM local_account_profile WHERE profileId = :profileId LIMIT 1")
    fun observeProfile(profileId: String): Flow<LocalAccountProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LocalAccountProfileEntity)

    @Query("DELETE FROM local_account_profile WHERE profileId = :profileId")
    suspend fun deleteProfile(profileId: String)
}

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallets ORDER BY isArchived ASC, isBuiltIn DESC, name ASC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets")
    suspend fun getAllWalletsOnce(): List<WalletEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(entity: WalletEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingWallets(entities: List<WalletEntity>)

    @Query("UPDATE wallets SET isArchived = :archived, updatedAtMillis = :updatedAtMillis WHERE id = :walletId")
    suspend fun updateArchivedState(walletId: String, archived: Boolean, updatedAtMillis: Long)

    @Query(
        "UPDATE wallets SET lastActualBalanceRupiah = :actualBalanceRupiah, lastReconciledEpochDay = :checkedEpochDay, lastReconciledAtMillis = :checkedAtMillis, updatedAtMillis = :checkedAtMillis WHERE id = :walletId"
    )
    suspend fun updateReconciliationStatus(
        walletId: String,
        actualBalanceRupiah: Long,
        checkedEpochDay: Long,
        checkedAtMillis: Long
    )
}

@Dao
interface WalletTransferDao {
    @Query("SELECT * FROM wallet_transfers ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAllTransfers(): Flow<List<WalletTransferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransfer(entity: WalletTransferEntity)

    @Query("DELETE FROM wallet_transfers WHERE id = :id")
    suspend fun deleteTransferById(id: String)

    @Query("DELETE FROM wallet_transfers")
    suspend fun deleteAllTransfers()
}

@Dao
interface GoalAllocationDao {
    @Query("SELECT * FROM goal_allocations ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAllGoalAllocations(): Flow<List<GoalAllocationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoalAllocation(entity: GoalAllocationEntity)

    @Query("DELETE FROM goal_allocations WHERE id = :id")
    suspend fun deleteGoalAllocationById(id: String)

    @Query("DELETE FROM goal_allocations WHERE goalId = :goalId")
    suspend fun deleteAllocationsForGoal(goalId: String)

    @Query("DELETE FROM goal_allocations")
    suspend fun deleteAllGoalAllocations()
}

@Dao
interface GoalUsageDao {
    @Query("SELECT * FROM goal_usages ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAllGoalUsages(): Flow<List<GoalUsageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoalUsage(entity: GoalUsageEntity)

    @Query("DELETE FROM goal_usages WHERE id = :id")
    suspend fun deleteGoalUsageById(id: String)

    @Query("DELETE FROM goal_usages WHERE goalId = :goalId")
    suspend fun deleteUsagesForGoal(goalId: String)

    @Query("DELETE FROM goal_usages")
    suspend fun deleteAllGoalUsages()
}

@Dao
interface WalletReconciliationDao {
    @Query("SELECT * FROM wallet_reconciliations ORDER BY checkedDateEpochDay DESC, createdAtMillis DESC")
    fun observeAllReconciliations(): Flow<List<WalletReconciliationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReconciliation(entity: WalletReconciliationEntity)

    @Query("DELETE FROM wallet_reconciliations WHERE id = :id")
    suspend fun deleteReconciliationById(id: String)

    @Query("DELETE FROM wallet_reconciliations")
    suspend fun deleteAllReconciliations()
}

@Dao
interface ZakatSettingsDao {
    @Query("SELECT * FROM zakat_settings WHERE id = :id LIMIT 1")
    fun observeSettings(id: String = ZakatSettingsEntity.SINGLETON_ID): Flow<ZakatSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(entity: ZakatSettingsEntity)

    @Query("DELETE FROM zakat_settings")
    suspend fun deleteAllSettings()
}

@Dao
interface InvestmentDao {
    @Query("SELECT * FROM investment_accounts ORDER BY isArchived ASC, createdAtMillis DESC")
    fun observeAllAccounts(): Flow<List<InvestmentAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(entity: InvestmentAccountEntity)

    @Query("DELETE FROM investment_accounts WHERE id = :id")
    suspend fun deleteAccountById(id: String)

    @Query("DELETE FROM investment_accounts")
    suspend fun deleteAllAccounts()

    @Query("SELECT * FROM investment_transactions ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAllTransactions(): Flow<List<InvestmentTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(entity: InvestmentTransactionEntity)

    @Query("DELETE FROM investment_transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)

    @Query("DELETE FROM investment_transactions WHERE investmentAccountId = :accountId")
    suspend fun deleteTransactionsForAccount(accountId: String)

    @Query("DELETE FROM investment_transactions")
    suspend fun deleteAllTransactions()

    @Query("SELECT * FROM investment_valuations ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAllValuations(): Flow<List<InvestmentValuationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertValuation(entity: InvestmentValuationEntity)

    @Query("DELETE FROM investment_valuations WHERE id = :id")
    suspend fun deleteValuationById(id: String)

    @Query("DELETE FROM investment_valuations WHERE investmentAccountId = :accountId")
    suspend fun deleteValuationsForAccount(accountId: String)

    @Query("DELETE FROM investment_valuations")
    suspend fun deleteAllValuations()
}


